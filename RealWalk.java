package com.example.realwalk;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.util.List;
import java.util.Map;

@Mod(modid = RealWalk.MODID, name = "Real Walk", version = "2.0",
     clientSideOnly = true, acceptableRemoteVersions = "*",
     acceptedMinecraftVersions = "[1.12.2]", dependencies = "after:mw")
public class RealWalk {
    public static final String MODID = "realwalk";

    @Mod.EventHandler
    @SuppressWarnings({"unchecked", "rawtypes", "deprecation"})
    public void postInit(FMLPostInitializationEvent event) {
        Map<String, RenderPlayer> skins = Minecraft.getMinecraft().getRenderManager().getSkinMap();
        for (Map.Entry<String, RenderPlayer> entry : skins.entrySet()) {
            RenderPlayer render = entry.getValue();
            ReflectionHelper.setPrivateValue((Class) RenderLivingBase.class, (Object) render,
                    new PosedPlayerModel("slim".equals(entry.getKey())), "field_77045_g", "mainModel");

            List layers = (List) ReflectionHelper.getPrivateValue((Class) RenderLivingBase.class, (Object) render,
                    "field_177097_h", "layerRenderers");
            for (int i = 0; i < layers.size(); i++) {
                if (layers.get(i).getClass() == LayerBipedArmor.class) {
                    layers.set(i, new PosedArmorLayer(render));
                }
            }
        }
        MinecraftForge.EVENT_BUS.register(this);
    }

    /** Покачивание корпуса по высоте: двигаем всю модель вместе с бронёй. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void before(RenderPlayerEvent.Pre event) {
        EntityPlayer p = event.getEntityPlayer();
        GlStateManager.pushMatrix();
        if (p.onGround && !p.isRiding() && !p.isElytraFlying()) {
            float t = event.getPartialRenderTick();
            float amount = Math.min(1F, p.prevLimbSwingAmount + (p.limbSwingAmount - p.prevLimbSwingAmount) * t);
            float swing = p.limbSwing - p.limbSwingAmount * (1F - t);
            double bob = Math.abs(Math.sin(swing * 0.6662F)) * amount * RealWalkConfig.bobHeight;
            GlStateManager.translate(0, bob, 0);
        }
    }

    @SubscribeEvent
    public void after(RenderPlayerEvent.Post event) {
        GlStateManager.popMatrix();
    }
}
