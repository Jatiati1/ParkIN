package edu.ttu.parkin.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FavoritesStoreTest {
    @TempDir Path directory;

    @Test
    void bookmarksSurviveReloadAndRemovalWithoutAffectingAnotherStore() throws IOException {
        Path file = directory.resolve("session-a/favorites.txt");
        FavoritesStore store = new FavoritesStore(file);
        FavoritesStore separate = new FavoritesStore(directory.resolve("session-b/favorites.txt"));
        assertTrue(store.load().isEmpty());
        store.save(Set.of("C1", "C4"));
        assertEquals(Set.of("C1", "C4"), new FavoritesStore(file).load());
        assertTrue(separate.load().isEmpty());
        store.save(Set.of("C1"));
        assertEquals(Set.of("C1"), store.load());
        store.save(Set.of());
        assertTrue(store.load().isEmpty());
    }

    @Test
    void rejectsMalformedIdsWithoutOverwritingExistingBookmarks() throws IOException {
        FavoritesStore store = new FavoritesStore(directory.resolve("favorites.txt"));
        store.save(Set.of("C1"));
        assertThrows(IOException.class, () -> store.save(Set.of("C3\nC4")));
        assertEquals(Set.of("C1"), store.load());
    }

    @Test
    void reportsUnreadableStorageInsteadOfPretendingBookmarksWereLoaded() throws IOException {
        Path file = directory.resolve("favorites.txt");
        Files.createDirectory(file);
        assertThrows(IOException.class, () -> new FavoritesStore(file).load());
    }
}
