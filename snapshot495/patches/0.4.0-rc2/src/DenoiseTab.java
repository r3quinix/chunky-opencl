package dev.thatredox.chunkynative.opencl.denoise;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.geometry.Insets;
import se.llbit.chunky.ui.render.RenderControlsTab;
import se.llbit.chunky.ui.controller.RenderControlsFxController;
import se.llbit.chunky.renderer.RenderMode;
import se.llbit.chunky.renderer.scene.Scene;
import se.llbit.util.TaskTracker;
import se.llbit.log.Log;
import java.io.*;
import java.nio.file.*;
import java.util.Locale;

public final class DenoiseTab implements RenderControlsTab {
    private final VBox panel=new VBox(8);
    private final ScrollPane content=new ScrollPane(panel);
    private final TextField path=new TextField("");
    private final ComboBox<String> device=new ComboBox<>();
    private final Slider blend=new Slider(0,100,80);
    private final Label strength=new Label("80%");
    private final Label status=new Label("");
    private final Button browse=new Button("Browse…"), detect=new Button("Auto-detect"), save=new Button("Save settings"), test=new Button("Test installation"), export=new Button("Export denoised PNG…");
    private RenderControlsFxController controller;
    private boolean busy;
    public DenoiseTab(){
        panel.setPadding(new Insets(10));content.setFitToWidth(true);
        device.getItems().add("cpu");device.getItems().add("cuda");device.getItems().add("default");
        blend.setShowTickLabels(true);blend.setShowTickMarks(true);blend.setMajorTickUnit(25);
        blend.valueProperty().addListener((o,a,b)->strength.setText(Math.round(b.doubleValue())+"%"));
        status.setWrapText(true);Label hint=new Label("Optional HDR export. CPU, CUDA or default (automatic). Save settings to apply them to the right-click export format too. Pause or finish rendering before using the export button; keep ordinary PNG for transparent sky.");hint.setWrapText(true);
        Label blendHint=new Label("0% = original; 100% = full denoising. Normal render samples are never changed.");blendHint.setWrapText(true);
        HBox files=new HBox(6);files.getChildren().add(browse);files.getChildren().add(detect);
        HBox actions=new HBox(6);actions.getChildren().add(save);actions.getChildren().add(test);
        for(Node n:new Node[]{new Label("OIDN executable"),path,files,new Label("Denoising device"),device,new Label("Strength"),blend,strength,blendHint,actions,export,hint,status})panel.getChildren().add(n);
        var c=DenoiseSettings.get();path.setText(c.path());device.setValue(c.device());blend.setValue(c.blend()*100);strength.setText(Math.round(blend.getValue())+"%");
        status.setText(c.path().isBlank()?"OIDN not detected. Browse to oidnDenoise or use Auto-detect.":"Configuration loaded. Test installation to verify the selected device.");
        browse.setOnAction(e->browse());detect.setOnAction(e->{String p=DenoiseSettings.detect(DenoiseSettings.settingsFile().toAbsolutePath().getParent(),System.getenv(),Path.of(System.getProperty("user.home")));if(p.isBlank())status.setText("No executable found. Use Browse.");else{path.setText(p);persistMessage();}});
        save.setOnAction(e->persistMessage());test.setOnAction(e->test());export.setOnAction(e->export());
    }
    @Override public String getTabTitle(){return "Denoising";}
    @Override public Node getTabContent(){return content;}
    @Override public void update(Scene scene){} // settings are global, not per scene
    @Override public void setController(RenderControlsFxController c){controller=c;}
    private Window owner(){return content.getScene()==null?null:content.getScene().getWindow();}
    private void browse(){FileChooser f=new FileChooser();f.setTitle("Select oidnDenoise executable");try{Path p=Path.of(path.getText()).toAbsolutePath();if(p.getParent()!=null&&Files.isDirectory(p.getParent()))f.setInitialDirectory(p.getParent().toFile());}catch(RuntimeException ignored){}File chosen=f.showOpenDialog(owner());if(chosen!=null){path.setText(chosen.getAbsolutePath());persistMessage();}}
    private DenoiseSettings.Config persist()throws IOException {var c=new DenoiseSettings.Config(path.getText().trim(),device.getValue(),blend.getValue()/100);c.binary();DenoiseSettings.save(c);return c;}
    private void persistMessage(){try{persist();status.setText("Saved. Use Test installation to verify OIDN.");}catch(Exception e){status.setText(message(e));}}
    private static String message(Throwable t){return t.getMessage()==null?t.toString():t.getMessage();}
    private void setBusy(boolean value){busy=value;for(Node n:new Node[]{path,device,blend,browse,detect,save,test,export})n.setDisable(value);}
    @FunctionalInterface private interface Job{String run()throws Exception;}
    private void run(String start,Job job){if(busy)return;setBusy(true);status.setText(start);Thread thread=new Thread(()->{String result;try{result=job.run();}catch(Exception|LinkageError e){Log.warn("ChunkyCL OIDN operation failed",e);result="Failed: "+message(e);}catch(OutOfMemoryError e){result="Insufficient Java heap. Increase Chunky memory or use a smaller canvas.";}String finalResult=result;Platform.runLater(()->{setBusy(false);status.setText(finalResult);});},"ChunkyCL-OIDN");thread.setDaemon(true);thread.start();}
    private void test(){try{var c=persist();run("Testing OIDN on "+c.device()+"…",()->DenoiseExport.test(c));}catch(Exception e){status.setText(message(e));}}
    private void export(){
        try{
            if(controller==null)throw new IOException("Render controls are not ready");
            var rc=controller.getRenderController();var scene=rc.getSceneManager().getScene();var manager=rc.getRenderManager();
            if(scene.getMode()!=RenderMode.PAUSED||manager.getRenderStatus().getSpp()<=0)throw new IOException("Pause or finish a render with samples first");
            if(scene.transparentSky())throw new IOException("Opaque sky required; disable transparent sky or use normal PNG");
            var c=persist();FileChooser f=new FileChooser();f.setTitle("Export denoised PNG");f.getExtensionFilters().add(new FileChooser.ExtensionFilter("Denoised PNG","*.png"));f.setInitialFileName(scene.name()+"-"+manager.getRenderStatus().getSpp()+".oidn.png");File chosen=f.showSaveDialog(owner());if(chosen==null)return;
            Path requested=chosen.toPath().toAbsolutePath();Path target=requested.toString().toLowerCase(Locale.ROOT).endsWith(".png")?requested:Path.of(requested+".oidn.png");
            if(!target.equals(requested)&&Files.exists(target))throw new IOException("The appended PNG filename already exists. Select it explicitly to overwrite.");
            if(scene.getMode()!=RenderMode.PAUSED)throw new IOException("Pause rendering first");
            int expectedW=scene.canvasConfig.getWidth(),expectedH=scene.canvasConfig.getHeight();int expectedSpp=manager.getRenderStatus().getSpp();var filter=scene.getPostProcessingFilter();double exposure=scene.getExposure();
            run("Copying paused HDR samples and denoising…",()->{
                final double[][] snapshot={null};
                manager.withSampleBufferProtected((raw,w,h)->{if(scene.getMode()!=RenderMode.PAUSED||manager.getRenderStatus().getSpp()!=expectedSpp||w!=expectedW||h!=expectedH)throw new IllegalStateException("Render changed; pause and try again");snapshot[0]=raw.clone();});
                if(snapshot[0]==null)throw new IOException("No render buffer available");
                Path tmp=Files.createTempFile(target.getParent(),".chunkycl-oidn-",".png");
                try{String report;try(OutputStream out=Files.newOutputStream(tmp)){report=DenoiseExport.writeImage(out,c,expectedW,expectedH,snapshot[0],filter,exposure,TaskTracker.NONE);}try{Files.move(tmp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,target,StandardCopyOption.REPLACE_EXISTING);}return "Saved "+target.getFileName()+". "+report;}finally{Files.deleteIfExists(tmp);}
            });
        }catch(Exception e){status.setText(message(e));}
    }
}
