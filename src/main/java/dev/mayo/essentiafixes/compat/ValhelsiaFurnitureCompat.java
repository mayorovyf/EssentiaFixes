package dev.mayo.essentiafixes.compat;

import net.minecraft.resources.ResourceLocation;

import java.util.Set;

import static dev.mayo.essentiafixes.compat.CompatIds.id;

public final class ValhelsiaFurnitureCompat {
    public static final String MOD_ID = "valhelsia_furniture";

    private static final Set<ResourceLocation> PRESERVED_ITEMS = Set.of(
            id(MOD_ID, "black_curtain"),
            id(MOD_ID, "blue_curtain"),
            id(MOD_ID, "brown_curtain"),
            id(MOD_ID, "cyan_curtain"),
            id(MOD_ID, "gray_curtain"),
            id(MOD_ID, "green_curtain"),
            id(MOD_ID, "light_blue_curtain"),
            id(MOD_ID, "light_gray_curtain"),
            id(MOD_ID, "lime_curtain"),
            id(MOD_ID, "magenta_curtain"),
            id(MOD_ID, "orange_curtain"),
            id(MOD_ID, "pink_curtain"),
            id(MOD_ID, "purple_curtain"),
            id(MOD_ID, "red_curtain"),
            id(MOD_ID, "white_curtain"),
            id(MOD_ID, "yellow_curtain")
    );

    private ValhelsiaFurnitureCompat() {
    }

    public static boolean shouldHide(ResourceLocation id) {
        return id != null && MOD_ID.equals(id.getNamespace()) && !PRESERVED_ITEMS.contains(id);
    }

    public static boolean shouldRemoveCurtainRecipe(ResourceLocation id) {
        return id != null && PRESERVED_ITEMS.contains(id);
    }

    public static Set<ResourceLocation> preservedItems() {
        return PRESERVED_ITEMS;
    }
}
