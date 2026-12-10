package dev.thatredox.chunkynative.opencl.denoise;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import se.llbit.chunky.PersistentSettings;

final class DenoiseSettings {
    record Config(String path, String device, double blend) {
        Config {
            if(path==null) path="";
            if(device==null||!List.of("cpu","cuda","default").contains(device)) throw new IllegalArgumentException("Select CPU, CUDA or Automatic");
            if(!Double.isFinite(blend)||blend<0||blend>1) throw new IllegalArgumentException("Strength must be 0–100%");
        }
        Path binary() throws IOException {
            if(path.isBlank()) throw new IOException("Choose the oidnDenoise executable first");
            Path p=Path.of(path).toAbsolutePath().normalize();
            if(!usable(p)) throw new IOException("Not an executable file: "+p);
            return p;
        }
    }
    private static volatile Config current;
    static Path settingsFile(){return PersistentSettings.settingsDirectory().toPath().resolve("chunkycl-oidn.properties");}
    static synchronized Config get(){if(current==null) current=load(settingsFile(),System.getenv(),Path.of(System.getProperty("user.home")));return current;}
    static synchronized void save(Config config)throws IOException {write(settingsFile(),config);current=config;}
    static boolean usable(Path p){return Files.isRegularFile(p)&&Files.isExecutable(p);}
    static String detect(Path settingsDir,Map<String,String> env,Path home){
        List<Path> paths=new ArrayList<>();
        add(paths,env.get("CHUNKY_OIDN"));
        for(Path base:List.of(settingsDir.resolve("oidn"),home.resolve(".chunky/oidn"),home.resolve("Applications/Chunky/oidn"),home.resolve("Applications/oidn"),Path.of("oidn"),Path.of("/opt/oidn"),Path.of("/usr/local"),Path.of("/usr")))
            paths.add(base.resolve("bin/oidnDenoise"));
        for(String dir:env.getOrDefault("PATH","").split(java.util.regex.Pattern.quote(File.pathSeparator)))if(!dir.isBlank())add(paths,dir+File.separator+"oidnDenoise");
        for(Path p:paths)if(usable(p))return p.toAbsolutePath().normalize().toString();
        return "";
    }
    private static void add(List<Path> paths,String s){if(s!=null&&!s.isBlank())try{paths.add(Path.of(s));}catch(InvalidPathException ignored){}}
    static String device(String s){return s!=null&&List.of("cpu","cuda","default").contains(s)?s:"cpu";}
    static double blend(String s){try{double v=Double.parseDouble(s);if(Double.isFinite(v)&&v>=0&&v<=1)return v;}catch(RuntimeException ignored){}return .8;}
    static Config load(Path file,Map<String,String> env,Path home){
        Properties p=new Properties();
        try(InputStream in=Files.newInputStream(file)){p.load(in);}catch(IOException|IllegalArgumentException ignored){}
        String path=p.getProperty("executable","");
        if(path.isBlank())path=detect(file.toAbsolutePath().getParent(),env,home);
        return new Config(path,device(p.getProperty("device",env.getOrDefault("CHUNKY_OIDN_DEVICE","cpu"))),blend(p.getProperty("blend",env.getOrDefault("CHUNKY_OIDN_BLEND","0.8"))));
    }
    static void write(Path file,Config c)throws IOException {
        Path parent=file.toAbsolutePath().getParent();Files.createDirectories(parent);
        Path tmp=Files.createTempFile(parent,".oidn-settings-",".tmp");
        try{Properties p=new Properties();p.setProperty("executable",c.path());p.setProperty("device",c.device());p.setProperty("blend",Double.toString(c.blend()));
            try(OutputStream out=Files.newOutputStream(tmp)){p.store(out,"ChunkyCL optional denoising");}
            try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(tmp);}
    }
}
