package dev.mayo.essentiafixes.compat;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;

@EmiEntrypoint
public final class EssentiaFixesEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        CompatConfig config = CompatService.get().config();

        if (ModList.get().isLoaded("spelunkery")) {
            HiddenTargets.SPELUNKERY_RECIPES.forEach(registry::removeRecipes);
            removeStacks(registry, HiddenTargets.SPELUNKERY_ITEMS);
        }

        removeStacks(registry, HiddenTargets.RESONARIUM_ITEMS);
        registry.removeRecipes(recipe -> containsHiddenStack(recipe, HiddenTargets.RESONARIUM_ITEMS));

        if (config.enableFurUnificationFix() && config.hideBearAndBisonFurInUi() && ModList.get().isLoaded("alexsmobs")) {
            removeStacks(registry, HiddenTargets.FUR_ITEMS);
        }

        if (config.enableRefurbishedFoodCleanupFix() && ModList.get().isLoaded("refurbished_furniture")) {
            removeStacks(registry, HiddenTargets.REFURBISHED_FOOD_ITEMS);
        }

        if (config.enableRefurbishedSlicingFix() && config.hideRefurbishedSlicingInRecipeViewers() && ModList.get().isLoaded("refurbished_furniture")) {
            registry.removeRecipes(recipe -> recipe.getId() != null && RefurbishedSlicingCompat.shouldRemove(recipe.getId()));
            registry.removeEmiStacks(stack -> RefurbishedSlicingCompat.isHiddenItemId(stack.getId()));
        }

        if (config.enableValhelsiaFurnitureCurtainsOnlyFix() && ModList.get().isLoaded("valhelsia_furniture")) {
            registry.removeEmiStacks(stack -> ValhelsiaFurnitureCompat.shouldHide(stack.getId()));
            ValhelsiaFurnitureCompat.preservedItems().forEach(registry::removeRecipes);
        }
    }

    private static void removeStacks(EmiRegistry registry, Set<ResourceLocation> ids) {
        for (ResourceLocation itemId : ids) {
            Item item = ForgeRegistries.ITEMS.getValue(itemId);
            if (item != null) {
                registry.removeEmiStacks(EmiStack.of(item));
            }
        }
    }

    private static boolean containsHiddenStack(EmiRecipe recipe, Set<ResourceLocation> hiddenIds) {
        return containsHiddenStack(recipe.getInputs(), hiddenIds)
                || containsHiddenStack(recipe.getCatalysts(), hiddenIds)
                || containsHiddenStack(recipe.getOutputs(), hiddenIds);
    }

    private static boolean containsHiddenStack(Iterable<? extends EmiIngredient> ingredients, Set<ResourceLocation> hiddenIds) {
        for (EmiIngredient ingredient : ingredients) {
            for (EmiStack stack : ingredient.getEmiStacks()) {
                ResourceLocation id = stack.getId();
                if (id != null && hiddenIds.contains(id)) {
                    return true;
                }
            }
        }
        return false;
    }
}
