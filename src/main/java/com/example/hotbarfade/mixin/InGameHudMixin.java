package com.example.hotbarfade.mixin;

import com.example.hotbarfade.HotbarFadeClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {

    @Inject(method = "renderHotbar", at = @At("HEAD"))
    private void hotbarfade$start(float tickDelta, DrawContext context, CallbackInfo ci) {
        context.getMatrices().push();
        context.getMatrices().translate(0f, HotbarFadeClient.getOffset(tickDelta), 0f);
    }

    @Inject(method = "renderHotbar", at = @At("RETURN"))
    private void hotbarfade$end(float tickDelta, DrawContext context, CallbackInfo ci) {
        context.getMatrices().pop();
    }

    // Der Item-Name über der Hotbar wird beim Ausblenden ebenfalls versteckt
    @Inject(method = "renderHeldItemTooltip", at = @At("HEAD"), cancellable = true)
    private void hotbarfade$hideTooltip(DrawContext context, CallbackInfo ci) {
        if (HotbarFadeClient.isHiding()) {
            ci.cancel();
        }
    }
}
