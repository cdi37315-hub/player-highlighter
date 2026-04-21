package com.playerhighlighter.mixin.client;

import com.playerhighlighter.config.HighlightConfig;
import com.playerhighlighter.config.HighlightConfig.PlayerEntry;
import com.playerhighlighter.config.HighlightConfig.HighlightType;
import net.minecraft.client.render.OutlineVertexConsumerProvider;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public class PlayerEntityRendererMixin {

    /**
     * Force the glow outline for highlighted players (works through walls when
     * Glowing effect would normally be filtered).
     */
    @Inject(method = "hasLabel", at = @At("RETURN"), cancellable = true)
    private <T extends Entity> void onHasLabel(T entity, CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof PlayerEntity player)) return;
        if (!HighlightConfig.isShowNameTags()) return;
        PlayerEntry e = HighlightConfig.getEntry(player.getGameProfile().getName());
        if (e != null && e.type != HighlightType.NONE) {
            cir.setReturnValue(true);
        }
    }

    /**
     * Inject custom outline colour before rendering each entity.
     */
    @Inject(method = "render", at = @At("HEAD"))
    private <T extends Entity> void onRenderHead(T entity, float yaw, float tickDelta,
                                                  MatrixStack matrices,
                                                  VertexConsumerProvider vertexConsumers,
                                                  int light, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity player)) return;
        PlayerEntry entry = HighlightConfig.getEntry(player.getGameProfile().getName());
        if (entry == null || entry.type == HighlightType.NONE) return;

        if (vertexConsumers instanceof OutlineVertexConsumerProvider outline) {
            int col = entry.color;
            int r = (col >> 16) & 0xFF;
            int g = (col >> 8)  & 0xFF;
            int b =  col        & 0xFF;
            outline.setColor(r, g, b, (int)(HighlightConfig.getGlowOpacity() * 255));
        }
    }
}
