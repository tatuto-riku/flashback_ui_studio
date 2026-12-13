package dev.tatutoriku.flashbackuistudio.mixin;

import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import dev.tatutoriku.flashbackuistudio.FlashbackUiStudioClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Path;
import java.util.List;

/** Repairs scene indices written by older broken builds before Flashback can render them. */
@Mixin(value = EditorState.class, remap = false)
public abstract class EditorStateSceneGuardMixin {
    @Inject(method = "load", at = @At("RETURN"))
    private static void flashbackUiStudio$repairSceneIndex(Path path,
                                                           CallbackInfoReturnable<EditorState> cir) {
        EditorState state = cir.getReturnValue();
        if (state == null) {
            return;
        }
        long stamp = state.acquireWrite();
        try {
            List<EditorScene> scenes = state.getScenes(stamp);
            if (scenes.isEmpty()) {
                scenes.add(new EditorScene("Scene 1"));
            }
            int current = state.getSceneIndex();
            int repaired = Math.max(0, Math.min(current, scenes.size() - 1));
            if (current != repaired) {
                state.setSceneIndex(repaired, stamp);
                state.markDirty();
                FlashbackUiStudioClient.LOGGER.warn(
                        "Repaired invalid Flashback scene index {} to {} while loading {}",
                        current, repaired, path);
            }
        } finally {
            state.release(stamp);
        }
    }
}
