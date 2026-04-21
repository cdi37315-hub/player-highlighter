package com.playerhighlighter.mixin.client;

import com.playerhighlighter.config.HighlightConfig;
import com.playerhighlighter.config.HighlightConfig.PlayerEntry;
import com.playerhighlighter.config.HighlightConfig.HighlightType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.Entity;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderTail(RenderTickCounter counter, boolean renderBlockOutline,
                               Camera camera, GameRenderer gameRenderer,
                               LightmapTextureManager lightmap, Matrix4f matrix4f2,
                               Matrix4f projectionMatrix, CallbackInfo ci) {
        if (!HighlightConfig.isShowThroughWalls()) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof PlayerEntity player)) continue;
            if (player == mc.player) continue;

            String name = player.getGameProfile().getName();
            PlayerEntry entry = HighlightConfig.getEntry(name);
            if (entry == null || entry.type == HighlightType.NONE) continue;

            // Glow is handled via the outline shader already injected in PlayerEntityRendererMixin
            // This mixin is a hook point for future extension (e.g. distance labels)
        }
    }
}
