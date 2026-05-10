package dev.mayo.essentiafixes.compat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class RefurbishedSlicingCompat {
    private static final String MOD_ID = "refurbished_furniture";

    private final Logger logger;

    public RefurbishedSlicingCompat(Logger logger) {
        this.logger = logger;
    }

    public void onServerStarted(CompatConfig config, MinecraftServer server) {
        if (server == null || !config.enableRefurbishedSlicingFix() || !ModList.get().isLoaded(MOD_ID)) {
            return;
        }
        if (!config.disableRefurbishedSlicingRecipes() && !config.hideRefurbishedSlicingInRecipeViewers()) {
            return;
        }

        RecipeManager recipeManager = server.getRecipeManager();
        List<Recipe<?>> keptRecipes = new ArrayList<>();
        int removed = 0;

        for (Recipe<?> recipe : recipeManager.getRecipes()) {
            if (shouldRemove(recipe.getId())) {
                removed++;
            } else {
                keptRecipes.add(recipe);
            }
        }

        if (removed > 0) {
            recipeManager.replaceRecipes(keptRecipes);
        }
        if (config.debugCompatFixes()) {
            logger.info("[compat] refurbished slicing recipes removed: {}", removed);
        }
    }

    public void onBuildCreativeTabContents(CompatConfig config, BuildCreativeModeTabContentsEvent event) {
        if (!config.enableRefurbishedSlicingFix() || !ModList.get().isLoaded(MOD_ID)) {
            return;
        }

        List<ItemStack> toRemove = new ArrayList<>();
        for (Map.Entry<ItemStack, ?> entry : event.getEntries()) {
            if (isHiddenCreativeStack(entry.getKey())) {
                toRemove.add(entry.getKey());
            }
        }
        toRemove.forEach(stack -> event.getEntries().remove(stack));
    }

    public static boolean shouldRemove(ResourceLocation id) {
        if (id == null || !MOD_ID.equals(id.getNamespace())) {
            return false;
        }

        String path = id.getPath();
        return "knife".equals(path)
                || path.startsWith("slicing/")
                || path.startsWith("combining/")
                || (path.startsWith("constructing/") && path.endsWith("_cutting_board"));
    }

    public static boolean isHiddenCreativeStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }

        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return isHiddenItemId(id);
    }

    public static boolean isHiddenItemId(ResourceLocation id) {
        if (id == null || !MOD_ID.equals(id.getNamespace())) {
            return false;
        }

        String path = id.getPath();
        return "knife".equals(path) || path.endsWith("_cutting_board");
    }
}
