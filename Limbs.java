package com.example.realwalk;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.MathHelper;

/**
 * Конечность это цельная гибкая трубка из тонких срезов. Около сустава срезы поворачиваются
 * постепенно, поэтому рука и нога гнутся эластично: без щелей, наложений и косых стыков.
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

        Bendy bendy = new Bendy(model, joint, u, v, x, y, width, delta, mirror);
        bendy.textureWidth = upper.textureWidth;
        bendy.textureHeight = upper.textureHeight;
        model.boxList.remove(bendy);
        upper.addChild(bendy);
        return joint;
    }

    private static final class Bendy extends ModelRenderer {
        private static final int SLICES = 24;
        private static final float SOFT = 3F; // половина длины гибкого участка, в пикселях

        private final ModelRenderer joint;
        private final int u, v, width;
        private final float x, y, delta;
        private final boolean mirrored;
        private float angle, scale;
        private BufferBuilder buffer;

        Bendy(ModelBase model, ModelRenderer joint, int u, int v, float x, float y,
              int width, float delta, boolean mirrored) {
            super(model);
            this.joint = joint;
            this.u = u;
            this.v = v;
            this.x = x;
            this.y = y;
            this.width = width;
            this.delta = delta;
            this.mirrored = mirrored;
        }

        @Override
        public void render(float renderScale) {
            scale = renderScale;
            angle = MathHelper.clamp(joint.rotateAngleX, -2.2F, 2.2F);
            Tessellator tessellator = Tessellator.getInstance();
            buffer = tessellator.getBuffer();
            buffer.begin(7, DefaultVertexFormats.OLDMODEL_POSITION_TEX_NORMAL);

            float xc = x + width / 2F;
            float x1 = x - delta, x2 = x + width + delta;
            if (mirrored) { float t = x1; x1 = x2; x2 = t; }
            float z1 = -2F - delta, z2 = 2F + delta;
            float top = y - delta, bottom = y + 12F + delta;

            float[] cx = {x1, x1, x2, x2, x1};
            float[] cz = {z2, z1, z1, z2, z2};
            float[] cu = {u, u + 4, u + 4 + width, u + 8 + width, u + 8 + 2 * width};

            for (int n = 0; n < SLICES; n++) {
                float ya = top + (bottom - top) * n / SLICES;
                float yb = top + (bottom - top) * (n + 1) / SLICES;
                float va = v + 4 + 12F * n / SLICES;
                float vb = v + 4 + 12F * (n + 1) / SLICES;
                float a = bendAt((ya + yb) / 2F);
                for (int k = 0; k < 4; k++) {
                    float mx = (cx[k] + cx[k + 1]) / 2F - xc;
                    float mz = (cz[k] + cz[k + 1]) / 2F;
                    quad(mx, -mz * MathHelper.sin(a), mz * MathHelper.cos(a),
                            point(cx[k], ya, cz[k], cu[k], va), point(cx[k + 1], ya, cz[k + 1], cu[k + 1], va),
                            point(cx[k + 1], yb, cz[k + 1], cu[k + 1], vb), point(cx[k], yb, cz[k], cu[k], vb));
                }
            }
            // торец у плеча или бедра
            quad(0F, -1F, 0F,
                    point(x2, top, z2, u + 4 + width, v), point(x1, top, z2, u + 4, v),
                    point(x1, top, z1, u + 4, v + 4), point(x2, top, z1, u + 4 + width, v + 4));
            // кисть или стопа
            float end = bendAt(bottom);
            quad(0F, MathHelper.cos(end), MathHelper.sin(end),
                    point(x2, bottom, z1, u + 4 + 2 * width, v + 4), point(x1, bottom, z1, u + 4 + width, v + 4),
                    point(x1, bottom, z2, u + 4 + width, v), point(x2, bottom, z2, u + 4 + 2 * width, v));
            tessellator.draw();
        }

        /** Угол изгиба среза: выше сустава 0, ниже полный, между ними плавно. */
        private float bendAt(float yl) {
            float t = MathHelper.clamp((yl - (y + 6F) + SOFT) / (2F * SOFT), 0F, 1F);
            return angle * t * t * (3F - 2F * t);
        }

        /** Возвращает {x, y, z, u, v} уже изогнутой точки. */
        private float[] point(float px, float py, float pz, float pu, float pv) {
            float a = bendAt(py);
            float dy = py - (y + 6F);
            float cos = MathHelper.cos(a), sin = MathHelper.sin(a);
            return new float[] {px, y + 6F + dy * cos - pz * sin, dy * sin + pz * cos,
                    pu / textureWidth, pv / textureHeight};
        }

        private void quad(float ox, float oy, float oz, float[] a, float[] b, float[] c, float[] d) {
            float ax = c[0] - b[0], ay = c[1] - b[1], az = c[2] - b[2];
            float bx = a[0] - b[0], by = a[1] - b[1], bz = a[2] - b[2];
            float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
            float[][] order = {a, b, c, d};
            if (nx * ox + ny * oy + nz * oz < 0F) {
                order = new float[][] {d, c, b, a};
                nx = -nx;
                ny = -ny;
                nz = -nz;
            }
            float len = MathHelper.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 0F) { nx /= len; ny /= len; nz /= len; }
            for (float[] p : order) {
                buffer.pos(p[0] * scale, p[1] * scale, p[2] * scale).tex(p[3], p[4]).normal(nx, ny, nz).endVertex();
            }
        }
    }
}
