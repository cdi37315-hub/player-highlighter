package com.playerhighlighter.client;

import com.playerhighlighter.config.HighlightConfig;
import com.playerhighlighter.config.HighlightConfig.PlayerEntry;
import com.playerhighlighter.config.HighlightConfig.HighlightType;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public class GlowRenderer {

    public static void register() {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(GlowRenderer::renderGlows);
    }

    private static void renderGlows(WorldRenderContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider.Immediate immediate =
                mc.getBufferBuilders().getEntityVertexConsumers();

        Camera camera = context.camera();
        Vec3d camPos  = camera.getPos();

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof PlayerEntity player)) continue;
            if (player == mc.player) continue;

            String name = player.getGameProfile().getName();
            PlayerEntry entry = HighlightConfig.getEntry(name);
            if (entry == null || entry.type == HighlightType.NONE) continue;

            int col = entry.color;
            float r = ((col >> 16) & 0xFF) / 255f;
            float g = ((col >> 8)  & 0xFF) / 255f;
            float b = ( col        & 0xFF) / 255f;
            float a = HighlightConfig.getGlowOpacity() * 0.45f;

            float partialTick = context.tickCounter().getTickDelta(true);
            double ex = player.prevX + (player.getX() - player.prevX) * partialTick - camPos.x;
            double ey = player.prevY + (player.getY() - player.prevY) * partialTick - camPos.y;
            double ez = player.prevZ + (player.getZ() - player.prevZ) * partialTick - camPos.z;

            Box box   = player.getBoundingBox().offset(-player.getX(), -player.getY(), -player.getZ());
            float expand = 0.07f;

            matrices.push();
            matrices.translate(ex, ey, ez);

            drawFilledBox(matrices, immediate,
                    (float)(box.minX - expand), (float)(box.minY - expand), (float)(box.minZ - expand),
                    (float)(box.maxX + expand), (float)(box.maxY + expand), (float)(box.maxZ + expand),
                    r, g, b, a);

            matrices.pop();
        }
    }

    private static void drawFilledBox(MatrixStack matrices, VertexConsumerProvider vcp,
                                       float x1, float y1, float z1,
                                       float x2, float y2, float z2,
                                       float r, float g, float b, float a) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer buf = vcp.getBuffer(RenderLayer.getDebugFilledBox());

        // All 6 faces
        face(buf, mat, x1,y1,z1, x2,y1,z1, x2,y1,z2, x1,y1,z2, r,g,b,a); // bottom
        face(buf, mat, x1,y2,z1, x1,y2,z2, x2,y2,z2, x2,y2,z1, r,g,b,a); // top
        face(buf, mat, x1,y1,z1, x1,y2,z1, x1,y2,z2, x1,y1,z2, r,g,b,a); // west
        face(buf, mat, x2,y1,z1, x2,y1,z2, x2,y2,z2, x2,y2,z1, r,g,b,a); // east
        face(buf, mat, x1,y1,z1, x2,y1,z1, x2,y2,z1, x1,y2,z1, r,g,b,a); // north
        face(buf, mat, x1,y1,z2, x1,y2,z2, x2,y2,z2, x2,y1,z2, r,g,b,a); // south
    }

    private static void face(VertexConsumer buf, Matrix4f mat,
                              float x1,float y1,float z1,
                              float x2,float y2,float z2,
                              float x3,float y3,float z3,
                              float x4,float y4,float z4,
                              float r,float g,float b,float a) {
        buf.vertex(mat, x1, y1, z1).color(r, g, b, a);
        buf.vertex(mat, x2, y2, z2).color(r, g, b, a);
        buf.vertex(mat, x3, y3, z3).color(r, g, b, a);
        buf.vertex(mat, x4, y4, z4).color(r, g, b, a);
    }
}
