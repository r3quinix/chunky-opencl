package dev.thatredox.chunkynative.opencl.denoise;
import dev.thatredox.chunkynative.opencl.ChunkyCl;
import se.llbit.chunky.main.Chunky;
import se.llbit.chunky.renderer.export.PictureExportFormats;
import se.llbit.log.Log;
import java.nio.file.*;
public final class OptionalDenoisePlugin extends ChunkyCl {
    @Override public void attach(Chunky chunky) {
        super.attach(chunky);
        Path binary = DenoiseExport.executable();
        if (Files.isRegularFile(binary) && Files.isExecutable(binary)) {
            PictureExportFormats.registerFormat(new DenoiseExport(binary));
            Log.info("ChunkyCL: optional OIDN PNG export enabled: " + binary);
        } else {
            Log.info("ChunkyCL: optional OIDN export disabled; install oidnDenoise at " + binary);
        }
    }
}
