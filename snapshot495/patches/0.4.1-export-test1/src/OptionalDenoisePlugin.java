package dev.thatredox.chunkynative.opencl.denoise;
import dev.thatredox.chunkynative.opencl.ChunkyCl;
import se.llbit.chunky.main.Chunky;
import se.llbit.chunky.renderer.export.PictureExportFormats;
import se.llbit.log.Log;
import java.util.ArrayList;
public final class OptionalDenoisePlugin extends ChunkyCl {
    @Override public void attach(Chunky chunky){
        super.attach(chunky);
        PictureExportFormats.registerFormat(new DenoiseExport(chunky::getRenderController));
        var previous=chunky.getRenderControlsTabTransformer();
        chunky.setRenderControlsTabTransformer(tabs->{var list=new ArrayList<>(previous.apply(tabs));list.add(new DenoiseTab());return list;});
        Log.info("ChunkyCL: OIDN PNG export registered; configure in Denoising tab");
    }
}
