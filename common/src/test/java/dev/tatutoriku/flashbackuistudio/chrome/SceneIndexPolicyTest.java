package dev.tatutoriku.flashbackuistudio.chrome;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneIndexPolicyTest {
    @Test
    void pendingMinusOneIsNotASelection() {
        assertFalse(SceneIndexPolicy.isValidSelection(-1, 2));
        assertTrue(SceneIndexPolicy.isValidSelection(0, 2));
        assertTrue(SceneIndexPolicy.isValidSelection(1, 2));
        assertFalse(SceneIndexPolicy.isValidSelection(2, 2));
    }

    @Test
    void deletingCurrentFirstSceneKeepsFirstSceneSelected() {
        assertEquals(0, SceneIndexPolicy.afterDelete(0, 0, 1));
    }

    @Test
    void deletingCurrentLastSceneSelectsPreviousScene() {
        assertEquals(0, SceneIndexPolicy.afterDelete(1, 1, 1));
    }

    @Test
    void deletingSceneBeforeCurrentShiftsSelectionLeft() {
        assertEquals(1, SceneIndexPolicy.afterDelete(2, 0, 2));
    }

    @Test
    void deletionRepairsAnAlreadyInvalidSelection() {
        assertEquals(0, SceneIndexPolicy.afterDelete(-1, 1, 1));
        assertEquals(1, SceneIndexPolicy.afterDelete(99, 0, 2));
    }

    @Test
    void neverAllowsDeletingTheLastScene() {
        assertThrows(IllegalArgumentException.class, () -> SceneIndexPolicy.afterDelete(0, 0, 0));
    }
}
