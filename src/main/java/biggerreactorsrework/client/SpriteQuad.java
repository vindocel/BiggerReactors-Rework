package biggerreactorsrework.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/** One face of a box in model pixels; texture coordinates are fractions of the sprite. */
public record SpriteQuad(TextureAtlasSprite sprite, Direction face, float x0, float y0, float z0, float x1, float y1, float z1,
                         float u0, float v0, float u1, float v1) {
    private static final int FULL_BRIGHT = 0xF000F0;
    /** World-space direction of the level's first diffuse light: full shading in the overworld and in the nether. */
    private static final float LIT_X = 0.2f / 1.2369317f, LIT_Y = 1 / 1.2369317f, LIT_Z = -0.7f / 1.2369317f;

    public void draw(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay) {
        corners(pose, vertices, light, overlay, false);
    }

    /** A lit screen: same brightness in every direction, day or night; sides darker than the front so a box keeps its volume. */
    public void drawLit(PoseStack.Pose pose, VertexConsumer vertices, int overlay) {
        corners(pose, vertices, FULL_BRIGHT, overlay, true);
    }

    private void corners(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay, boolean lit) {
        switch (face) {
            case NORTH -> corners(pose, vertices, light, overlay, lit, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
            case SOUTH -> corners(pose, vertices, light, overlay, lit, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
            case EAST -> corners(pose, vertices, light, overlay, lit, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
            case WEST -> corners(pose, vertices, light, overlay, lit, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
            case UP -> corners(pose, vertices, light, overlay, lit, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
            case DOWN -> corners(pose, vertices, light, overlay, lit, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
        }
    }

    private int litShade() {
        return switch (face) {
            case NORTH -> 255;
            case UP -> 217;
            case EAST, WEST -> 166;
            case DOWN, SOUTH -> 128;
        };
    }

    private void corners(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay, boolean lit, float... points) {
        int shade = lit ? litShade() : 255;
        for (int i = 0; i < 4; i++) {
            var vertex = vertices.addVertex(pose, points[i * 3] / 16, points[i * 3 + 1] / 16, points[i * 3 + 2] / 16)
                    .setColor(shade, shade, shade, 255)
                    .setUv(sprite.getU(i < 2 ? u0 : u1), sprite.getV(i == 0 || i == 3 ? v0 : v1))
                    .setOverlay(overlay).setLight(light);
            if (lit) vertex.setNormal(LIT_X, LIT_Y, LIT_Z);
            else vertex.setNormal(pose, face.getStepX(), face.getStepY(), face.getStepZ());
        }
    }
}
