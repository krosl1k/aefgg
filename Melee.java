package com.example.realwalk;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;

/** Удары битой и сковородой (NZ's Mod) и ножом. */
final class Melee {
    enum Type {
        NONE(0F), BAT(13F), PAN(10F), KNIFE(7F);

        final float ticks;

        Type(float ticks) { this.ticks = ticks; }
    }

    static Type of(ItemStack stack) {
        ResourceLocation id = stack.getItem().getRegistryName();
        if (stack.isEmpty() || id == null) return Type.NONE;
        if (id.toString().equals("nzsmod:bate")) return Type.BAT;
        if (id.toString().equals("nzsmod:fryingpan")) return Type.PAN;
        String path = id.getResourcePath().toLowerCase(Locale.ROOT);
        return path.contains("knife") || path.contains("machete") ? Type.KNIFE : Type.NONE;
    }

    /** t идёт от 0 до 1 за один удар, count чередует удары ножом. */
    static void apply(ModelBiped m, Joints j, EntityPlayer p, Type type, float t, int count, float pitchDeg) {
        boolean mainRight = p.getPrimaryHand() == EnumHandSide.RIGHT;
        boolean right = (p.swingingHand == EnumHand.OFF_HAND) != mainRight;
        float side = right ? 1F : -1F;
        ModelRenderer arm = right ? m.bipedRightArm : m.bipedLeftArm;
        ModelRenderer other = right ? m.bipedLeftArm : m.bipedRightArm;
        ModelRenderer elbow = right ? j.rightElbow : j.leftElbow;
        ModelRenderer otherElbow = right ? j.leftElbow : j.rightElbow;

        float w = MathHelper.clamp(Math.min(t / 0.18F, (1F - t) / 0.3F), 0F, 1F);
        float hit = MathHelper.clamp((t - 0.3F) / 0.32F, 0F, 1F);
        hit = hit * hit * (3F - 2F * hit);
        float pitch = pitchDeg * 0.017453292F;
        j.wristRight = right;

        if (type == Type.BAT) { // замах из-за плеча и мах двумя руками поперёк тела
            set(arm, mix(-1.7F, -1.35F, hit), side * mix(0.9F, -0.9F, hit), w);
            bend(elbow, mix(-1.6F, -0.15F, hit), w);
            set(other, mix(-1.55F, -1.45F, hit), side * mix(1.15F, -0.15F, hit), w);
            bend(otherElbow, mix(-1.2F, -0.25F, hit), w);
            j.wristX = mix(-0.9F, 0.9F, hit) * w;
            j.wristZ = side * 0.5F * w;
            torso(m, side * mix(0.8F, -0.85F, hit), 0.15F * hit, w);
        } else if (type == Type.PAN) { // хлёсткий удар плашмя сверху и сбоку
            set(arm, mix(-2.6F, -0.95F, hit) + pitch * hit, side * mix(0.7F, -0.35F, hit), w);
            bend(elbow, mix(-1.35F, -0.15F, hit), w);
            set(other, -0.3F, 0F, w);
            bend(otherElbow, -0.8F, w);
            j.wristX = mix(-0.6F, 1.0F, hit) * w;
            j.wristZ = side * 1.2F * w;
            torso(m, side * mix(0.45F, -0.5F, hit), 0.22F * hit, w);
        } else { // нож: по очереди укол и короткий режущий взмах
            if (count % 2 == 0) {
                set(arm, mix(-0.4F, -1.55F + pitch, hit), -side * mix(0F, 0.2F, hit), w);
                bend(elbow, mix(-1.9F, -0.05F, hit), w);
                j.wristX = 1.4F * w;
                torso(m, side * mix(0.3F, -0.4F, hit), 0.15F * hit, w);
            } else {
                set(arm, -1.4F + pitch, side * mix(0.8F, -0.8F, hit), w);
                bend(elbow, mix(-0.8F, -0.3F, hit), w);
                j.wristX = 1.0F * w;
                j.wristZ = -side * 1.3F * w;
                torso(m, side * mix(0.3F, -0.35F, hit), 0.08F, w);
            }
            set(other, -0.7F, side * 0.4F, w);
            bend(otherElbow, -1.7F, w);
        }
    }

    /** Поворот и наклон корпуса; плечи, голова и бёдра идут следом. */
    private static void torso(ModelBiped m, float twist, float addLean, float w) {
        float y = mix(m.bipedBody.rotateAngleY, twist, w);
        float oldLean = m.bipedBody.rotateAngleX;
        float lean = oldLean + addLean * w;
        float dy = 12F * (MathHelper.cos(oldLean) - MathHelper.cos(lean));
        float dz = 12F * (MathHelper.sin(lean) - MathHelper.sin(oldLean));
        m.bipedBody.rotateAngleX = lean;
        m.bipedBody.rotateAngleY = y;
        m.bipedBody.rotationPointY += dy;
        m.bipedHead.rotationPointY += dy;
        m.bipedRightArm.rotationPointY += dy;
        m.bipedLeftArm.rotationPointY += dy;
        m.bipedRightLeg.rotationPointZ += dz;
        m.bipedLeftLeg.rotationPointZ += dz;
        m.bipedRightArm.rotationPointX = -MathHelper.cos(y) * 5F;
        m.bipedRightArm.rotationPointZ = MathHelper.sin(y) * 5F;
        m.bipedLeftArm.rotationPointX = MathHelper.cos(y) * 5F;
        m.bipedLeftArm.rotationPointZ = -MathHelper.sin(y) * 5F;
    }

    private static void set(ModelRenderer arm, float x, float y, float w) {
        arm.rotateAngleX = mix(arm.rotateAngleX, x, w);
        arm.rotateAngleY = mix(arm.rotateAngleY, y, w);
        arm.rotateAngleZ = mix(arm.rotateAngleZ, 0F, w);
    }

    private static void bend(ModelRenderer elbow, float x, float w) {
        elbow.rotateAngleX = mix(elbow.rotateAngleX, x, w);
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
