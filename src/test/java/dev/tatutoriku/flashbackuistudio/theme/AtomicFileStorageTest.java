package dev.tatutoriku.flashbackuistudio.theme;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AtomicFileStorageTest {
    @TempDir
    Path directory;

    @Test
    void createsAndReplacesUtf8FileWithoutLeavingTemporaryFiles() throws Exception {
        Path target = directory.resolve("theme.fuis");

        AtomicFileStorage.writeUtf8(target, "first 日本語");
        AtomicFileStorage.writeUtf8(target, "second");

        assertEquals("second", Files.readString(target, StandardCharsets.UTF_8));
        try (var files = Files.list(directory)) {
            assertFalse(files.anyMatch(path -> path.getFileName().toString().endsWith(".tmp")));
        }
    }
}
