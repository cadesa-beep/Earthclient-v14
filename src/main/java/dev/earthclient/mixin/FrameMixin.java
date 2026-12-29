package dev.earthclient.mixin;

import dev.earthclient.world.Optimizer;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class FrameMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"), require = 0)
    private void earthclient$newFrame(CallbackInfo ci) {
        Optimizer.newFrame();
    }
}
