package prog.compression;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import prog.huffman.HuffmanCompressor;
import prog.huffman.HuffmanDecompressor;
import prog.lzw.LzwCompressor;
import prog.lzw.LzwDecompressor;

import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Checks real descriptor ownership rather than implementation fields. */
@EnabledOnOs(OS.LINUX)
class DecompressionResourceTest {
    @TempDir Path directory;

    private long openDescriptors() throws IOException {
        try (var descriptors = Files.list(Path.of("/proc/self/fd"))) {
            return descriptors.filter(path -> {
                try { return Files.readSymbolicLink(path).startsWith(directory); }
                catch (IOException e) { return false; } // Descriptor may close during enumeration.
            }).count();
        }
    }

    @Test void huffmanClosesResourcesAndDoesNotOpenStreamsAtConstruction() throws Exception {
        verifySuccessfulDecode(true);
    }

    @Test void lzwClosesResourcesAndDoesNotOpenStreamsAtConstruction() throws Exception {
        verifySuccessfulDecode(false);
    }

    private void verifySuccessfulDecode(boolean huffman) throws Exception {
        Path original = directory.resolve("sample.txt");
        Files.writeString(original, "Repeated content, repeated content, repeated content.");
        if (huffman) {
            HuffmanCompressor compressor = new HuffmanCompressor(original.toString());
            try { compressor.compress(); } finally { compressor.cleanup(); }
        } else {
            new LzwCompressor(original.toString()).compress();
        }
        for (int attempt = 0; attempt < 20; attempt++) {
            Decompressor decompressor = huffman
                ? new HuffmanDecompressor(original + ".huffz")
                : new LzwDecompressor(original + ".LmZWp");
            assertEquals(0, openDescriptors(), "Construction must not keep streams open");
            decompressor.decompress();
            assertEquals(0, openDescriptors(), "Decode must close all file descriptors");
        }
    }

    @Test void failedHuffmanDecodeClosesResources() throws Exception {
        Path archive = directory.resolve("truncated.huffz");
        try (var output = new DataOutputStream(Files.newOutputStream(archive))) {
            output.writeInt(1);
            output.writeByte('A');
            output.writeInt(3); // Complete frequency table, missing padding field.
        }
        HuffmanDecompressor decoder = new HuffmanDecompressor(archive.toString());
        assertThrows(RuntimeException.class, decoder::decompress);
        assertEquals(0, openDescriptors());
    }

    @Test void failedLzwDecodeClosesResources() throws Exception {
        Path archive = directory.resolve("truncated.LmZWp");
        Files.write(archive, new byte[] { 0, 0 }); // Truncated bit-width field.
        LzwDecompressor decoder = new LzwDecompressor(archive.toString());
        assertThrows(RuntimeException.class, decoder::decompress);
        assertEquals(0, openDescriptors());
    }

    @Test void failedHuffmanOutputCreationClosesTheInput() throws Exception {
        Path original = directory.resolve("source.txt");
        Files.writeString(original, "Source to compress");
        Files.createDirectory(directory.resolve("source.txt.huffz"));
        HuffmanCompressor compressor = new HuffmanCompressor(original.toString());
        assertEquals(0, openDescriptors());
        try { assertThrows(RuntimeException.class, compressor::compress); }
        finally { compressor.cleanup(); }
        assertEquals(0, openDescriptors());
    }

    @Test void failedLzwOutputCreationClosesTheInput() throws Exception {
        Path original = directory.resolve("source.txt");
        Files.writeString(original, "Source to compress");
        Files.createDirectory(directory.resolve("source.txt.LmZWp"));
        LzwCompressor compressor = new LzwCompressor(original.toString());
        assertEquals(0, openDescriptors());
        assertThrows(RuntimeException.class, compressor::compress);
        assertEquals(0, openDescriptors());
    }
}
