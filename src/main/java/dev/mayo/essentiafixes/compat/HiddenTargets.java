package dev.mayo.essentiafixes.compat;

import net.minecraft.resources.ResourceLocation;

import java.util.Set;

import static dev.mayo.essentiafixes.compat.CompatIds.id;

public final class HiddenTargets {
    public static final Set<ResourceLocation> SPELUNKERY_ITEMS = Set.of(
            id("spelunkery", "portal_fluid_bottle"),
            id("spelunkery", "rope_ladder"),
            id("spelunkery", "mineomite"),
            id("spelunkery", "parachute")
    );

    public static final Set<ResourceLocation> SPELUNKERY_RECIPES = Set.of(
            id("spelunkery", "mineomite"),
            id("spelunkery", "parachute"),
            id("spelunkery", "rope_ladder"),
            id("spelunkery", "emptying/portal_fluid"),
            id("spelunkery", "filling/portal_fluid"),
            id("spelunkery", "mixing/portal_fluid")
    );

    public static final Set<ResourceLocation> RESONARIUM_ITEMS = Set.of(
            id("deeperdarker", "resonarium_plate"),
            id("deeperdarker", "resonarium_sword"),
            id("deeperdarker", "resonarium_pickaxe"),
            id("deeperdarker", "resonarium_axe"),
            id("deeperdarker", "resonarium_shovel"),
            id("deeperdarker", "resonarium_hoe"),
            id("deeperdarker", "resonarium_helmet"),
            id("deeperdarker", "resonarium_chestplate"),
            id("deeperdarker", "resonarium_leggings"),
            id("deeperdarker", "resonarium_boots"),
            id("spelunkery", "sulfur"),
            id("spelunkery", "sulfur_block"),
            id("spelunkery", "sulfur_geyser"),
            id("illagerinvasion", "platinum_chunk"),
            id("illagerinvasion", "platinum_sheet")
    );

    public static final Set<ResourceLocation> FUR_ITEMS = Set.of(
            id("alexsmobs", "bear_fur"),
            id("alexsmobs", "bison_fur")
    );

    public static final Set<ResourceLocation> REFURBISHED_FOOD_ITEMS = Set.of(
            id("refurbished_furniture", "sea_salt"),
            id("refurbished_furniture", "cheese"),
            id("refurbished_furniture", "cheese_sandwich"),
            id("refurbished_furniture", "cheese_toastie")
    );

    private HiddenTargets() {
    }
}
