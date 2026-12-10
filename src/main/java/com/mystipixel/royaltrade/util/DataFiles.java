package com.mystipixel.royaltrade.util;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public final class DataFiles {

    private DataFiles() {
    }

    // Windows refuses to replace a file while anything else has it open: a virus scanner, a backup, an
    // editor. Those let go within moments, so the move is tried again before the write is given up.
    private static final long[] RETRY_AFTER_MILLIS = {10, 25, 50, 100, 200, 400};

    /** One attempt at putting a finished sibling file in place. */
    interface Move {
        void run() throws IOException;
    }

    /** Writes a synced sibling and moves it over {@code target}, so a crash never leaves half a file. */
    public static void write(Path target, String data) throws IOException {
        Path temp = writeSibling(target, data);
        try {
            patiently(() -> Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE));
        } catch (AtomicMoveNotSupportedException notAtomic) {
            patiently(() -> Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING));
        }
    }

    /** Like {@link #write}, but fails instead of falling back to a move that is not atomic. */
    public static void writeAtomically(Path target, String data) throws IOException {
        Path temp = writeSibling(target, data);
        patiently(() -> Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE));
    }

    /** Moves a file without replacing anything, waiting out a file that is briefly held open. */
    public static void moveAtomically(Path from, Path to) throws IOException {
        patiently(() -> Files.move(from, to, StandardCopyOption.ATOMIC_MOVE));
    }

    /**
     * Runs the move, trying again for a little under a second while the target is held open by something
     * else. Any other failure, and a target still held after that, is thrown as it came.
     */
    static void patiently(Move move) throws IOException {
        patiently(move, RETRY_AFTER_MILLIS);
    }

    static void patiently(Move move, long[] retryAfterMillis) throws IOException {
        for (int attempt = 0; ; attempt++) {
            try {
                move.run();
                return;
            } catch (AccessDeniedException held) {
                if (attempt >= retryAfterMillis.length) {
                    throw held;
                }
                try {
                    Thread.sleep(retryAfterMillis[attempt]);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw held;
                }
            }
        }
    }

    private static Path writeSibling(Path target, String data) throws IOException {
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        Path parent = target.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            ByteBuffer bytes = ByteBuffer.wrap(data.getBytes(StandardCharsets.UTF_8));
            while (bytes.hasRemaining()) {
                channel.write(bytes);
            }
            channel.force(true);
        }
        return temp;
    }
}
