package edu.ttu.parkin.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Local bookmark storage. The caller owns the file location and presents I/O errors. */
public final class FavoritesStore {
    private final Path file;

    public FavoritesStore(Path file) {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
    }

    public Set<String> load() throws IOException {
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (NoSuchFileException missing) {
            return Set.of();
        }
        Set<String> result = new TreeSet<>();
        for (String line : lines) {
            String id = line.strip();
            if (!id.isEmpty()) {
                validateId(id);
                result.add(id);
            }
        }
        return Set.copyOf(result);
    }

    public void save(Set<String> favorites) throws IOException {
        Objects.requireNonNull(favorites, "favorites");
        TreeSet<String> sorted = new TreeSet<>();
        for (String id : favorites) {
            validateId(id);
            sorted.add(id);
        }
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "parkin-favorites-", ".tmp");
        try {
            Files.write(temporary, sorted, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void validateId(String id) throws IOException {
        if (id == null || !id.matches("[A-Za-z0-9_-]{1,32}")) {
            throw new IOException("A saved lot ID has an invalid format.");
        }
    }
}
