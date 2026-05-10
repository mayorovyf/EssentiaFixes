package dev.mayo.essentiafixes.compat;

import dev.mayo.essentiafixes.EssentiaFixes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;

public final class BbsNatureSpiritSoundHooks {
    private static volatile Method originalAssignSounds;

    private BbsNatureSpiritSoundHooks() {
    }

    public static SoundType assignSounds(Block block, Object callbackInfoReturnable) {
        SoundType current = invokeOriginal(block, callbackInfoReturnable);
        if (!CompatService.get().config().enableBbsNaturesSpiritGrassCompat() || !ModList.get().isLoaded("bbs")) {
            return current;
        }

        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (id == null) {
            return current;
        }

        Block vanillaEquivalent = classifyVanillaEquivalent(id);
        return vanillaEquivalent == null ? current : invokeOriginal(vanillaEquivalent, callbackInfoReturnable);
    }

    private static SoundType invokeOriginal(Block block, Object callbackInfoReturnable) {
        try {
            Method method = originalAssignSounds;
            if (method == null) {
                method = Class.forName("com.ordana.bbs.ModSoundTypes").getMethod("assignSounds", Block.class, callbackInfoReturnable.getClass());
                originalAssignSounds = method;
            }
            return (SoundType) method.invoke(null, block, callbackInfoReturnable);
        } catch (ReflectiveOperationException exception) {
            if (CompatService.get().config().debugCompatFixes()) {
                EssentiaFixes.LOGGER.warn("[compat] failed to route Better Block Sounds compat hook.", exception);
            }
            return block.defaultBlockState().getSoundType();
        }
    }

    private static Block classifyVanillaEquivalent(ResourceLocation id) {
        String namespace = id.getNamespace();
        String path = id.getPath();
        if (!isSupportedNamespace(namespace) || path.startsWith("potted_") || path.contains("bamboo")) {
            return null;
        }
        if (path.equals("azolla") || path.startsWith("lotus_")) {
            return Blocks.LILY_PAD;
        }
        if (path.endsWith("_leaf_pile") || path.endsWith("_leaf_pile_block") || path.endsWith("_leaves") || path.contains("_leaves") || path.endsWith("_frond")) {
            return Blocks.OAK_LEAVES;
        }
        if (path.endsWith("_sapling") || path.endsWith("_propagule")) {
            return Blocks.OAK_SAPLING;
        }
        if (path.endsWith("_vines")
                || path.endsWith("_vines_plant")
                || path.equals("willow_vines")
                || path.equals("willow_vines_plant")
                || path.endsWith("_vine")
                || path.endsWith("_vine_bundle")
                || path.endsWith("_vine_coil")) {
            return Blocks.VINE;
        }
        if (isPlantLike(path)) {
            return Blocks.GRASS;
        }
        return null;
    }

    private static boolean isSupportedNamespace(String namespace) {
        return "natures_spirit".equals(namespace)
                || "atmospheric".equals(namespace)
                || "neapolitan".equals(namespace)
                || "upgrade_aquatic".equals(namespace);
    }

    private static boolean isPlantLike(String path) {
        return path.endsWith("_grass")
                || path.contains("_grass")
                || path.endsWith("_fern")
                || path.contains("_fern")
                || path.endsWith("bush")
                || path.endsWith("_flower")
                || path.contains("flower")
                || path.endsWith("blossoms")
                || path.endsWith("blossom")
                || path.endsWith("heather")
                || path.endsWith("iris")
                || path.endsWith("bluebell")
                || path.endsWith("foxglove")
                || path.endsWith("lavender")
                || path.endsWith("marigold")
                || path.endsWith("begonia")
                || path.endsWith("carnation")
                || path.endsWith("anemone")
                || path.endsWith("snapdragon")
                || path.endsWith("hibiscus")
                || path.endsWith("gardenia")
                || path.endsWith("tiger_lily")
                || path.endsWith("wildflower")
                || path.endsWith("bitter_sprouts")
                || path.endsWith("bearberries")
                || path.endsWith("succulent")
                || path.endsWith("polypore")
                || path.endsWith("mushroom")
                || path.endsWith("cattail")
                || path.endsWith("_stem")
                || path.endsWith("_sprout")
                || path.endsWith("_branch")
                || path.endsWith("_roots")
                || path.endsWith("_stalk")
                || path.endsWith("_pods")
                || path.endsWith("_pod")
                || path.endsWith("beanstalk")
                || path.endsWith("beanstalk_thorns")
                || path.endsWith("sprouts")
                || path.endsWith("hyacinth")
                || path.endsWith("rush")
                || path.endsWith("searocket")
                || path.endsWith("pickerelweed")
                || path.endsWith("agave")
                || path.endsWith("cactus")
                || path.endsWith("thorns");
    }
}
