package dev.mayo.essentiafixes.compat;

import com.google.gson.JsonObject;

public record CompatConfig(
        boolean enableDrippyRedFrameFix,
        boolean enableValhelsiaFurnitureCurtainsOnlyFix,
        boolean enableSaltboundTabletBossFix,
        boolean enableWroughtAxeSpecialAttackFix,
        boolean enableTwigsPebbleDamageFix,
        boolean enableLootReplacementFix,
        boolean debugLootReplacementFix,
        boolean replaceIronPickaxe,
        boolean replaceIronArmor,
        boolean replaceDiamondArmor,
        boolean replaceDiamondPickaxe,
        boolean enableFurUnificationFix,
        boolean hideBearAndBisonFurInUi,
        boolean enableBossChecklistProgressionFix,
        boolean enableEternalSpiritNonEdibleFix,
        boolean enableCarryOnAggroFix,
        boolean enableRefurbishedSlicingFix,
        boolean enableRefurbishedFoodCleanupFix,
        boolean disableRefurbishedSlicingRecipes,
        boolean hideRefurbishedSlicingInRecipeViewers,
        boolean enableBbsNaturesSpiritGrassCompat,
        boolean debugCompatFixes
) {
    public static CompatConfig defaults() {
        return new CompatConfig(
                true, true, true, true, true, true, false, true, true, true, true,
                true, true, true, true, true, true, true, true, true, true, false
        );
    }

    public static CompatConfig fromJson(JsonObject json) {
        CompatConfig defaults = defaults();
        if (json == null) {
            return defaults;
        }

        return new CompatConfig(
                getBoolean(json, "enableDrippyRedFrameFix", defaults.enableDrippyRedFrameFix()),
                getBoolean(json, "enableValhelsiaFurnitureCurtainsOnlyFix", defaults.enableValhelsiaFurnitureCurtainsOnlyFix()),
                getBoolean(json, "enableSaltboundTabletBossFix", defaults.enableSaltboundTabletBossFix()),
                getBoolean(json, "enableWroughtAxeSpecialAttackFix", defaults.enableWroughtAxeSpecialAttackFix()),
                getBoolean(json, "enableTwigsPebbleDamageFix", defaults.enableTwigsPebbleDamageFix()),
                getBoolean(json, "enableLootReplacementFix", defaults.enableLootReplacementFix()),
                getBoolean(json, "debugLootReplacementFix", defaults.debugLootReplacementFix()),
                getBoolean(json, "replaceIronPickaxe", defaults.replaceIronPickaxe()),
                getBoolean(json, "replaceIronArmor", defaults.replaceIronArmor()),
                getBoolean(json, "replaceDiamondArmor", defaults.replaceDiamondArmor()),
                getBoolean(json, "replaceDiamondPickaxe", defaults.replaceDiamondPickaxe()),
                getBoolean(json, "enableFurUnificationFix", defaults.enableFurUnificationFix()),
                getBoolean(json, "hideBearAndBisonFurInUi", defaults.hideBearAndBisonFurInUi()),
                getBoolean(json, "enableBossChecklistProgressionFix", defaults.enableBossChecklistProgressionFix()),
                getBoolean(json, "enableEternalSpiritNonEdibleFix", defaults.enableEternalSpiritNonEdibleFix()),
                getBoolean(json, "enableCarryOnAggroFix", defaults.enableCarryOnAggroFix()),
                getBoolean(json, "enableRefurbishedSlicingFix", defaults.enableRefurbishedSlicingFix()),
                getBoolean(json, "enableRefurbishedFoodCleanupFix", defaults.enableRefurbishedFoodCleanupFix()),
                getBoolean(json, "disableRefurbishedSlicingRecipes", defaults.disableRefurbishedSlicingRecipes()),
                getBoolean(json, "hideRefurbishedSlicingInRecipeViewers", defaults.hideRefurbishedSlicingInRecipeViewers()),
                getBoolean(json, "enableBbsNaturesSpiritGrassCompat", defaults.enableBbsNaturesSpiritGrassCompat()),
                getBoolean(json, "debugCompatFixes", getBoolean(json, "debugWorldgenCompat", defaults.debugCompatFixes()))
        );
    }

    private static boolean getBoolean(JsonObject json, String key, boolean fallback) {
        return json.has(key) ? json.get(key).getAsBoolean() : fallback;
    }
}
