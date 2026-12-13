package dev.tatutoriku.flashbackuistudio.chrome;

/** Keeps scene indices valid while queued scene operations are applied. */
final class SceneIndexPolicy {
    private SceneIndexPolicy() {
    }

    static boolean isValidSelection(int index, int sceneCount) {
        return index >= 0 && index < sceneCount;
    }

    static int afterDelete(int currentIndex, int deletedIndex, int remainingSceneCount) {
        if (remainingSceneCount <= 0) {
            throw new IllegalArgumentException("At least one scene must remain");
        }
        int shiftedIndex = currentIndex > deletedIndex ? currentIndex - 1 : currentIndex;
        return clamp(shiftedIndex, remainingSceneCount);
    }

    static int clamp(int index, int sceneCount) {
        if (sceneCount <= 0) {
            throw new IllegalArgumentException("At least one scene is required");
        }
        return Math.max(0, Math.min(index, sceneCount - 1));
    }
}
