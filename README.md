# Gon Compressor

A Java desktop application that compresses and restores individual files using two algorithms. It writes custom `.huffz` and `.LmZWp` formats, not ZIP archives:

1. Huffman coding
2. Lempel-Ziv-Welch algorithm

# About Huffman coding

The Huffmans algo creates a 1-1 mapping for each byte of the input file 
and replaces each byte with the mapped bit sequence. For this you need 
to store a dictionary that describes each 1-1 mapping of input byte and
binary sequence.(which needs extraspace)

# About Lempel-Ziv-Welch

Unlike Huffmans code LZW dont need an extra dictionary to be saved. Also
LZW does not create a mapping to byte to bin sequence. It creates mapping
of multiple byte to binary sequence.

## Installation

### Prerequisites
- Java 21 or higher
- Maven (for building)

<details>
<summary> Installing Maven (click to expand)</summary>

On macOS:
```bash
brew install maven
```

Verify installation:
```bash
mvn -version
```
</details>

## Building and Running

### Build and Run the project Using Maven
```bash
mvn clean package
mvn test
mvn exec:java
```

### Using JAR directly
After building with Maven, you can run the JAR:
```bash
java -jar target/file-compression-2.0-SNAPSHOT-jar-with-dependencies.jar
```

## Reliability and project status

Compression and decompression close their input/output streams on both success and failure. Decompression preserves an existing destination by choosing a numbered filename and reports that actual output path.

The suite covers algorithm round trips, archive headers, output-name collisions, and stream lifetime. Descriptor regression tests run on Linux; Swing UI tests need a graphical environment. Run `mvn test` for the repository suite; a successful algorithm test run alone does not validate desktop behavior or packaging.

This remains a portfolio project. Archive header validation, corrupt/truncated data handling, output-size limits, desktop acceptance tests, and a repeatable packaged release need further work before production use. No prebuilt JAR is included in the source tree; build the executable JAR using Maven.
