package com.example.realwalk;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import java.util.Locale;

final class Guns {
    enum Type { NONE, RIFLE, PISTOL, SHOTGUN, SNIPER }

    private static final String[] SHOTGUNS = {"shotgun", "remington870", "remington_870", "mossberg", "spas",
            "saiga", "aa12", "benelli", "ksg", "m1014", "m870"};
    private static final String[] SNIPERS = {"sniper", "awp", "awm", "barrett", "m82", "m107", "kar98", "mosin",
            "svd", "dragunov", "l115", "intervention", "cheytac", "m40a", "m24"};

    static Type typeOf(ItemStack stack) {
        if (stack.isEmpty()) return Type.NONE;
        ResourceLocation id = stack.getItem().getRegistryName();
        if (id == null) return Type.NONE;

        boolean gun = false;
        // Vic's Modern Warfare и форки: класс ...weaponlib.Weapon. Патроны и обвесы сюда не попадают.
        for (Class<?> c = stack.getItem().getClass(); c != Item.class && c != null; c = c.getSuperclass()) {
            if (c.getName().endsWith(".weaponlib.Weapon")) { gun = true; break; }
        }
        for (String extra : RealWalkConfig.extraGuns) {
            if (extra.equals(id.toString())) gun = true;
        }
        if (!gun) return Type.NONE;

        String path = id.getResourcePath().toLowerCase(Locale.ROOT);
        if (contains(path, RealWalkConfig.pistolNames)) return Type.PISTOL;
        if (contains(path, SHOTGUNS)) return Type.SHOTGUN;
        if (contains(path, SNIPERS)) return Type.SNIPER;
        return Type.RIFLE;
    }

    private static boolean contains(String path, String[] parts) {
        for (String part : parts) {
            if (path.contains(part)) return true;
        }
        return false;
    }
}
