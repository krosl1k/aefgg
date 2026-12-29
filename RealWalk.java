package com.example.realwalk;

import net.minecraft.block.BlockLadder;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.client.renderer.entity.layers.LayerCustomHead;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;

@Mod(modid = RealWalk.MODID, name = "Real Walk", version = "3.3", clientSideOnly = true,
        acceptableRemoteVersions = "*", acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "after:mw;after:obfuscate")
public class RealWalk {
    public static final String MODID = "realwalk";
    private boolean pushed;

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
    }

    // Ставим модель во время отрисовки: Obfuscate успевает заменить её раньше
    private static void ensureModel(RenderPlayer render) {
        try {
            Field modelField = field(ModelBase.class);
            if (modelField.get(render) instanceof PosedPlayerModel) return;

            Object slimRender = Minecraft.getMinecraft().getRenderManager().getSkinMap().get("slim");
            PosedPlayerModel model = new PosedPlayerModel(render == slimRender);
            modelField.set(render, model);

            @SuppressWarnings("unchecked")
            List<Object> layers = (List<Object>) field(List.class).get(render);
            for (int i = 0; i < layers.size(); i++) {
                Class<?> type = layers.get(i).getClass();
                if (type == LayerBipedArmor.class || type == PosedArmorLayer.class) {
                    layers.set(i, new PosedArmorLayer(render));
                } else if (type == LayerCustomHead.class) {
                    layers.set(i, new LayerCustomHead(model.bipedHead));
                }
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Field field(Class<?> type) {
        for (Field f : RenderLivingBase.class.getDeclaredFields()) {
            if (f.getType() == type && !Modifier.isStatic(f.getModifiers())) {
                f.setAccessible(true);
                return f;
            }
        }
        throw new IllegalStateException("RenderLivingBase: no field of type " + type.getName());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void before(RenderPlayerEvent.Pre event) {
        ensureModel(event.getRenderer());
        GlStateManager.pushMatrix();
        pushed = true;
        faceLadder(event.getEntityPlayer());
    }

    private static void faceLadder(EntityPlayer p) {
        if (!Poser.isClimbing(p)) return;
        BlockPos pos = new BlockPos(p.posX, p.getEntityBoundingBox().minY, p.posZ);
        IBlockState state = p.world.getBlockState(pos);
        if (state.getBlock() instanceof BlockLadder) {
            float yaw = state.getValue(BlockLadder.FACING).getOpposite().getHorizontalAngle();
            p.renderYawOffset = yaw;
            p.prevRenderYawOffset = yaw;
        }
    }

    @SubscribeEvent
    public void after(RenderPlayerEvent.Post event) {
        if (pushed) GlStateManager.popMatrix();
        pushed = false;
    }
}
