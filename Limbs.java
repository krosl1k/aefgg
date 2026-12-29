package com.example.realwalk;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.PositionTextureVertex;
import net.minecraft.client.model.TexturedQuad;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.math.MathHelper;

/**
 * Конечность из двух прямых половин. Снаружи сгиба промежуток закрыт дугой вокруг оси
 * сустава, поэтому локоть и колено выглядят скруглёнными.
 */
final class Limbs {
    static ModelRenderer split(ModelBase model, ModelRenderer upper, int u, int v, float x, float y,
                               int width, float delta, boolean mirror) {
        // невидимый куб: игре (например, стрелам в теле) нужен непустой список
        upper.cubeList.clear();
        upper.cubeList.add(new ModelBox(upper, u, v, x, y, -2F, width, 12, 4, delta) {
            @Override
            public void render(BufferBuilder buffer, float scale) { }
        });

        ModelRenderer joint = new ModelRenderer(model);
        joint.setRotationPoint(0F, y + 6F, 0F);
        model.boxList.remove(joint);

        Drawer drawer = new Drawer(model, joint, u, v, x, y, width, delta, mirror);
        drawer.textureWidth = upper.textureWidth;
        drawer.textureHeight = upper.textureHeight;
        model.boxList.remove(drawer);
        upper.addChild(drawer);
        return joint;
    }

    static ModelBase modelOf(ModelRenderer part) {
        return drawerOf(part).model;
    }

    /** Заменяет встроенные половины кубами из файла; скругление сустава берёт размеры первого куба. */
    static void custom(ModelRenderer upper, ModelRenderer lower, float x, int width, int depth,
                       float delta, int u, int v) {
        Drawer d = drawerOf(upper);
        d.shin = lower;
        d.x = x;
        d.width = width;
        d.depth = depth;
        d.delta = delta;
        d.u = u;
        d.v = v;
    }

    private static Drawer drawerOf(ModelRenderer part) {
        for (ModelRenderer child : part.childModels) {
            if (child instanceof Drawer) return (Drawer) child;
        }
        throw new IllegalStateException("limb is not split");
    }

    private static final class Drawer extends ModelRenderer {
        private final ModelRenderer joint;
        private final ModelBase model;
        private ModelRenderer shin; // нижняя половина своей модели, иначе null
        private int u, v, width, depth = 4;
        private float x, delta;
        private final float y;
        private final boolean mirror;

        Drawer(ModelBase model, ModelRenderer joint, int u, int v, float x, float y,
               int width, float delta, boolean mirror) {
            super(model);
            this.model = model;
            this.joint = joint;
            this.u = u;
            this.v = v;
            this.x = x;
            this.y = y;
            this.width = width;
            this.delta = delta;
            this.mirror = mirror;
        }

        @Override
        public void render(float scale) {
            float angle = MathHelper.clamp(joint.rotateAngleX, -2.2F, 2.2F);
            BufferBuilder buffer = Tessellator.getInstance().getBuffer();

            if (shin == null) half(buffer, scale, true);
            if (Math.abs(angle) > 0.02F) elbowCap(buffer, scale, angle);
            float jy = joint.rotationPointY * scale;
            GlStateManager.pushMatrix();
            GlStateManager.translate(0F, jy, 0F);
            GlStateManager.rotate((float) Math.toDegrees(angle), 1F, 0F, 0F);
            if (shin == null) half(buffer, scale, false);
            else shin.render(scale);
            GlStateManager.popMatrix();
        }

        private void half(BufferBuilder buffer, float scale, boolean upper) {
            // нижняя половина чуть уже, чтобы внутри сгиба грани не мерцали
            float shrink = upper ? 0F : 0.01F;
            float x1 = x - delta + shrink, x2 = x + width + delta - shrink;
            float z1 = -2F - delta + shrink, z2 = 2F + delta - shrink;
            if (mirror) { float t = x1; x1 = x2; x2 = t; }
            float top1 = upper ? y - delta : 0F, top2 = top1;
            float bot1 = upper ? y + 6F : 6F + delta, bot2 = bot1;

            PositionTextureVertex a = vert(x1, top1, z1), b = vert(x2, top1, z1);
            PositionTextureVertex c = vert(x2, bot1, z1), e = vert(x1, bot1, z1);
            PositionTextureVertex f = vert(x1, top2, z2), g = vert(x2, top2, z2);
            PositionTextureVertex h = vert(x2, bot2, z2), i = vert(x1, bot2, z2);

            int dz = 4, s = v + dz + (upper ? 0 : 6), t = s + 6;
            draw(buffer, scale, u + dz + width, s, u + dz + width + dz, t, g, b, c, h);
            draw(buffer, scale, u, s, u + dz, t, a, f, i, e);
            draw(buffer, scale, u + dz, s, u + dz + width, t, b, a, e, c);
            draw(buffer, scale, u + dz + width + dz, s, u + dz + width + dz + width, t, f, g, h, i);
            // торцы только снаружи: плечо/бедро сверху, кисть/стопа снизу
            if (upper) {
                draw(buffer, scale, u + dz, v, u + dz + width, v + dz, g, f, a, b);
            } else {
                draw(buffer, scale, u + dz + width, v + dz, u + dz + width + width, v, c, e, i, h);
            }
        }

        /** Дуга от края верхней половины до края нижней на внешней стороне сгиба. */
        private void elbowCap(BufferBuilder buffer, float scale, float angle) {
            float side = angle < 0F ? 1F : -1F;
            float r = side * (depth / 2F + delta);
            float x1 = x - delta, x2 = x + width + delta;
            float jy = y + 6F;
            int rowV = v + depth + 5;
            int backU = u + depth + width + depth, frontU = u + depth;
            int faceU = side > 0F ? backU : frontU;
            int steps = 6;
            for (int n = 0; n < steps; n++) {
                float p0 = angle * n / steps, p1 = angle * (n + 1) / steps;
                float y0 = jy - r * MathHelper.sin(p0), z0 = r * MathHelper.cos(p0);
                float y1 = jy - r * MathHelper.sin(p1), z1 = r * MathHelper.cos(p1);
                float mid = (p0 + p1) / 2F;
                // наружная поверхность дуги
                oriented(buffer, scale, faceU, rowV, faceU + width, rowV + 2,
                        0F, -side * MathHelper.sin(mid), side * MathHelper.cos(mid),
                        vert(x2, y0, z0), vert(x1, y0, z0), vert(x1, y1, z1), vert(x2, y1, z1));
                // боковые стороны сустава
                oriented(buffer, scale, u, rowV, u + depth, rowV + 2, -1F, 0F, 0F,
                        vert(x1, jy, 0F), vert(x1, y0, z0), vert(x1, y1, z1), vert(x1, jy, 0F));
                oriented(buffer, scale, u + depth + width, rowV, u + depth + width + depth, rowV + 2, 1F, 0F, 0F,
                        vert(x2, jy, 0F), vert(x2, y0, z0), vert(x2, y1, z1), vert(x2, jy, 0F));
            }
        }

        /** Расставляет вершины так, чтобы освещение считалось по наружной нормали. */
        private void oriented(BufferBuilder buffer, float scale, int u1, int v1, int u2, int v2,
                              float nx, float ny, float nz, PositionTextureVertex p0, PositionTextureVertex p1,
                              PositionTextureVertex p2, PositionTextureVertex p3) {
            // нормаль, как её посчитает TexturedQuad: (p2 - p1) x (p0 - p1)
            double ax = p2.vector3D.x - p1.vector3D.x, ay = p2.vector3D.y - p1.vector3D.y, az = p2.vector3D.z - p1.vector3D.z;
            double bx = p0.vector3D.x - p1.vector3D.x, by = p0.vector3D.y - p1.vector3D.y, bz = p0.vector3D.z - p1.vector3D.z;
            double dot = (ay * bz - az * by) * nx + (az * bx - ax * bz) * ny + (ax * by - ay * bx) * nz;
            TexturedQuad quad = new TexturedQuad(new PositionTextureVertex[] {p0, p1, p2, p3},
                    u1, v1, u2, v2, textureWidth, textureHeight);
            if (dot < 0) quad.flipFace();
            quad.draw(buffer, scale);
        }

        private static PositionTextureVertex vert(float x, float y, float z) {
            return new PositionTextureVertex(x, y, z, 0F, 0F);
        }

        private void draw(BufferBuilder buffer, float scale, int u1, int v1, int u2, int v2,
                          PositionTextureVertex... points) {
            TexturedQuad quad = new TexturedQuad(points, u1, v1, u2, v2, textureWidth, textureHeight);
            if (mirror) quad.flipFace();
            quad.draw(buffer, scale);
        }
    }
}
