package dev.mayo.essentiafixes.compat;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.ModList;

public final class FixesCommand {
    private FixesCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("fixes")
                .requires(source -> source.hasPermission(0))
                .executes(context -> {
                    sendStatus(context.getSource());
                    return 1;
                }));
    }

    private static void sendStatus(CommandSourceStack source) {
        CompatConfig config = CompatService.get().config();
        source.sendSuccess(() -> Component.literal("========== Essentia Fixes ==========").withStyle(ChatFormatting.DARK_GREEN), false);
        source.sendSuccess(() -> Component.literal("Active fixes for this world").withStyle(ChatFormatting.GREEN), false);
        sendFixLine(source, "Refurbished slicing fix",
                config.enableRefurbishedSlicingFix() && isLoaded("refurbished_furniture"),
                "config=" + config.enableRefurbishedSlicingFix()
                        + ", refurbished_furniture=" + isLoaded("refurbished_furniture")
                        + ", recipes_disabled=" + config.disableRefurbishedSlicingRecipes()
                        + ", viewer_hide=" + config.hideRefurbishedSlicingInRecipeViewers());
        sendFixLine(source, "Refurbished food cleanup fix",
                config.enableRefurbishedFoodCleanupFix() && isLoaded("refurbished_furniture"),
                "config=" + config.enableRefurbishedFoodCleanupFix() + ", refurbished_furniture=" + isLoaded("refurbished_furniture"));
        sendFixLine(source, "Saltbound tablet boss damage fix",
                config.enableSaltboundTabletBossFix() && isLoaded("galosphere"),
                "config=" + config.enableSaltboundTabletBossFix() + ", galosphere=" + isLoaded("galosphere") + ", boss_checklist=" + isLoaded("boss_checklist"));
        sendFixLine(source, "Wrought Axe special damage fix",
                config.enableWroughtAxeSpecialAttackFix() && isLoaded("mowziesmobs"),
                "config=" + config.enableWroughtAxeSpecialAttackFix() + ", mowziesmobs=" + isLoaded("mowziesmobs"));
        sendFixLine(source, "Twigs pebble damage fix",
                config.enableTwigsPebbleDamageFix() && isLoaded("twigs"),
                "config=" + config.enableTwigsPebbleDamageFix() + ", twigs=" + isLoaded("twigs") + ", target_damage=3");
        sendFixLine(source, "Fur unification fix",
                config.enableFurUnificationFix() && isLoaded("alexsmobs") && isLoaded("naturalist"),
                "config=" + config.enableFurUnificationFix() + ", ui_hide=" + config.hideBearAndBisonFurInUi()
                        + ", alexsmobs=" + isLoaded("alexsmobs") + ", naturalist=" + isLoaded("naturalist"));
        sendFixLine(source, "Valhelsia Furniture curtains-only fix",
                config.enableValhelsiaFurnitureCurtainsOnlyFix() && isLoaded("valhelsia_furniture"),
                "config=" + config.enableValhelsiaFurnitureCurtainsOnlyFix()
                        + ", valhelsia_furniture=" + isLoaded("valhelsia_furniture")
                        + ", valhelsia_structures=" + isLoaded("valhelsia_structures"));
        sendFixLine(source, "Boss Checklist progression fix",
                config.enableBossChecklistProgressionFix() && isLoaded("boss_checklist"),
                "config=" + config.enableBossChecklistProgressionFix() + ", boss_checklist=" + isLoaded("boss_checklist"));
        sendFixLine(source, "Eternal Spirit non-edible fix",
                config.enableEternalSpiritNonEdibleFix() && isLoaded("born_in_chaos_v1"),
                "config=" + config.enableEternalSpiritNonEdibleFix() + ", born_in_chaos_v1=" + isLoaded("born_in_chaos_v1"));
        sendFixLine(source, "Carry On aggro/enderman carry fix",
                config.enableCarryOnAggroFix() && isLoaded("carryon"),
                "config=" + config.enableCarryOnAggroFix() + ", carryon=" + isLoaded("carryon"));
        sendFixLine(source, "Better Block Sounds + Nature's Spirit sound compat",
                config.enableBbsNaturesSpiritGrassCompat() && isLoaded("bbs") && isLoaded("natures_spirit"),
                "config=" + config.enableBbsNaturesSpiritGrassCompat() + ", bbs=" + isLoaded("bbs") + ", natures_spirit=" + isLoaded("natures_spirit"));
    }

    private static void sendFixLine(CommandSourceStack source, String name, boolean active, String details) {
        Component line = Component.literal(active ? "  [ON]  " : "  [OFF] ")
                .withStyle(active ? ChatFormatting.GREEN : ChatFormatting.DARK_RED)
                .append(Component.literal(name).withStyle(active ? ChatFormatting.GREEN : ChatFormatting.RED));
        source.sendSuccess(() -> line, false);
        source.sendSuccess(() -> Component.literal("        " + details).withStyle(ChatFormatting.DARK_GREEN), false);
    }

    private static boolean isLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }
}
