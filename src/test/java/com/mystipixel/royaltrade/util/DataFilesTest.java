package com.mystipixel.royaltrade.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DataFilesTest {

    private static final long[] QUICK = {1, 1, 1};

    @TempDir
    Path folder;

    @Test
    void aFileHeldOpenForAMomentIsWrittenOnALaterTry() throws IOException {
        AtomicInteger tries = new AtomicInteger();
        DataFiles.patiently(() -> {
            if (tries.incrementAndGet() < 3) {
                throw new AccessDeniedException("held");
            }
        }, QUICK);
        assertEquals(3, tries.get());
    }

    @Test
    void aFileThatStaysHeldFailsAfterTheLastTry() {
        AtomicInteger tries = new AtomicInteger();
        assertThrows(AccessDeniedException.class, () -> DataFiles.patiently(() -> {
            tries.incrementAndGet();
            throw new AccessDeniedException("held");
        }, QUICK));
        assertEquals(QUICK.length + 1, tries.get());
    }

    @Test
    void anyOtherFailureIsNotTriedAgain() {
        AtomicInteger tries = new AtomicInteger();
        assertThrows(NoSuchFileException.class, () -> DataFiles.patiently(() -> {
            tries.incrementAndGet();
            throw new NoSuchFileException("gone");
        }, QUICK));
        assertEquals(1, tries.get());
    }

    @Test
    void writingReplacesTheFileAndLeavesNoSiblingBehind() throws IOException {
        Path file = folder.resolve("data.yml");
        DataFiles.write(file, "one");
        DataFiles.writeAtomically(file, "two");
        assertEquals("two", Files.readString(file));
        try (var files = Files.list(folder)) {
            assertEquals(1, files.count());
        }
        Path moved = folder.resolve("moved.yml");
        DataFiles.moveAtomically(file, moved);
        assertEquals("two", Files.readString(moved));
    }
}
