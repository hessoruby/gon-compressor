package prog.handler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import prog.huffman.HuffmanCompressor;
import prog.lzw.LzwCompressor;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DecompressionHandlerTest {
    @TempDir Path directory;

    private static class SilentHandler extends DecompressionHandler {
        String success;
        @Override protected void showSuccessDialog(String message) { success = message; }
        @Override protected void showErrorDialog(String message) { fail(message); }
    }

    @Test void huffmanReportsTheUniqueOutputWithoutOverwritingExistingFiles() throws Exception {
        verifyUniqueOutput(true);
    }

    @Test void lzwReportsTheUniqueOutputWithoutOverwritingExistingFiles() throws Exception {
        verifyUniqueOutput(false);
    }

    private void verifyUniqueOutput(boolean huffman) throws Exception {
        Path original = directory.resolve("document.txt");
        byte[] content = "A compression round trip, with the original still present.".getBytes();
        Files.write(original, content);
        if (huffman) {
            HuffmanCompressor compressor = new HuffmanCompressor(original.toString());
            try { compressor.compress(); } finally { compressor.cleanup(); }
        } else {
            new LzwCompressor(original.toString()).compress();
        }
        Files.writeString(directory.resolve("document (1).txt"), "existing copy");
        File archive = new File(original + (huffman ? ".huffz" : ".LmZWp"));
        SilentHandler handler = new SilentHandler();
        File output = huffman ? handler.decompressHuffman(archive) : handler.decompressLZW(archive);
        assertEquals(directory.resolve("document (2).txt"), output.toPath());
        assertArrayEquals(content, Files.readAllBytes(output.toPath()));
        assertArrayEquals(content, Files.readAllBytes(original));
        assertEquals("existing copy", Files.readString(directory.resolve("document (1).txt")));
        assertTrue(handler.success.contains("document (2).txt"));
    }
}
