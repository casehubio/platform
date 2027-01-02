package io.casehub.platform.api.content;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ContentResourceTest {

    private static final byte[] SAMPLE_DATA = "hello world".getBytes(StandardCharsets.UTF_8);

    @Test
    void byteArrayResource_openStream() throws IOException {
        try (ContentResource resource = ContentResource.of(SAMPLE_DATA, "text/plain")) {
            try (InputStream is = resource.openStream()) {
                assertArrayEquals(SAMPLE_DATA, is.readAllBytes());
            }
        }
    }

    @Test
    void byteArrayResource_toBytes_returnsCopy() throws IOException {
        try (ContentResource resource = ContentResource.of(SAMPLE_DATA, "text/plain")) {
            byte[] bytes = resource.toBytes();
            assertArrayEquals(SAMPLE_DATA, bytes);
            bytes[0] = 'X';
            assertArrayEquals(SAMPLE_DATA, resource.toBytes());
        }
    }

    @Test
    void byteArrayResource_materialize_createsTempFile() throws IOException {
        try (ContentResource resource = ContentResource.of(SAMPLE_DATA, "audio/wav")) {
            Path path = resource.materialize();
            assertTrue(Files.exists(path));
            assertArrayEquals(SAMPLE_DATA, Files.readAllBytes(path));
            assertTrue(path.getFileName().toString().endsWith(".wav"));

            assertSame(path, resource.materialize());
        }
    }

    @Test
    void byteArrayResource_close_deletesTemp() throws IOException {
        Path tempPath;
        try (ContentResource resource = ContentResource.of(SAMPLE_DATA, "text/plain")) {
            tempPath = resource.materialize();
            assertTrue(Files.exists(tempPath));
        }
        assertFalse(Files.exists(tempPath));
    }

    @Test
    void byteArrayResource_sizeAndMimeType() throws IOException {
        try (ContentResource resource = ContentResource.of(SAMPLE_DATA, "application/json")) {
            assertEquals(SAMPLE_DATA.length, resource.size());
            assertEquals("application/json", resource.mimeType());
        }
    }

    @Test
    void pathResource_openStream(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("test.txt");
        Files.write(file, SAMPLE_DATA);

        try (ContentResource resource = ContentResource.of(file, "text/plain")) {
            try (InputStream is = resource.openStream()) {
                assertArrayEquals(SAMPLE_DATA, is.readAllBytes());
            }
        }
    }

    @Test
    void pathResource_toBytes(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("test.txt");
        Files.write(file, SAMPLE_DATA);

        try (ContentResource resource = ContentResource.of(file, "text/plain")) {
            assertArrayEquals(SAMPLE_DATA, resource.toBytes());
        }
    }

    @Test
    void pathResource_materialize_returnsOriginalPath(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("test.txt");
        Files.write(file, SAMPLE_DATA);

        try (ContentResource resource = ContentResource.of(file, "text/plain")) {
            assertSame(file, resource.materialize());
        }
    }

    @Test
    void pathResource_sizeAndMimeType(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("test.txt");
        Files.write(file, SAMPLE_DATA);

        try (ContentResource resource = ContentResource.of(file, "video/mp4")) {
            assertEquals(SAMPLE_DATA.length, resource.size());
            assertEquals("video/mp4", resource.mimeType());
        }
    }

    @Test
    void pathResource_close_doesNotDeleteByDefault(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("test.txt");
        Files.write(file, SAMPLE_DATA);

        ContentResource resource = ContentResource.of(file, "text/plain");
        resource.close();
        assertTrue(Files.exists(file));
    }

    @Test
    void pathResource_deleteOnClose(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("test.txt");
        Files.write(file, SAMPLE_DATA);

        ContentResource resource = ContentResource.of(file, "text/plain", true);
        assertTrue(Files.exists(file));
        resource.close();
        assertFalse(Files.exists(file));
    }

    @Test
    void byteArrayResource_nullMimeType() throws IOException {
        try (ContentResource resource = ContentResource.of(SAMPLE_DATA, null)) {
            assertNull(resource.mimeType());
            Path path = resource.materialize();
            assertTrue(path.getFileName().toString().endsWith(".bin"));
        }
    }
}
