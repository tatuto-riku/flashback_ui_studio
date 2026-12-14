package dev.tatutoriku.flashbackuistudio.mixin;

import com.moulberry.flashback.keyframe.Keyframe;
import dev.tatutoriku.flashbackuistudio.theme.TimelineSkin;
import imgui.moulberry90.ImDrawList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;
import java.util.TreeMap;

/** Draws keyframes in the shapes chosen by {@code timeline.keyframe_shape[_<interpolation>]}. */
@Mixin(value = Keyframe.class, remap = false)
public abstract class KeyframeSkinMixin {
    @Inject(method = "drawOnTimeline", at = @At("HEAD"), cancellable = true)
    private void flashbackUiStudio$shape(ImDrawList drawList, int keyframeSize, float x, float y, int colour,
                                         float timelineScale, float minTimelineX, float maxTimelineX, int tick,
                                         TreeMap<Integer, Keyframe> keyframeTimes, CallbackInfo ci) {
        String interpolation = ((Keyframe) (Object) this).interpolationType().name().toLowerCase(Locale.ROOT);
        if (TimelineSkin.drawKeyframe(TimelineSkin.active(), drawList, interpolation, x, y, keyframeSize, colour)) {
            ci.cancel();
        }
    }
}
