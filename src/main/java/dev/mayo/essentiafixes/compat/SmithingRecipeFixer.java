package dev.mayo.essentiafixes.compat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Optional;

public final class SmithingRecipeFixer {
    private static final Field TEMPLATE_FIELD = findField("f_265949_");
    private static final Field BASE_FIELD = findField("f_265888_");
    private static final Field ADDITION_FIELD = findField("f_265907_");

    private SmithingRecipeFixer() {
    }

    public static int rewrite(RecipeManager recipeManager, Logger logger) {
        SmithingFixConfig.Settings settings = SmithingFixConfig.snapshot(logger);
        if (settings.isEmpty()) {
            return 0;
        }

        Collection<Recipe<?>> originalRecipes = recipeManager.getRecipes();
        Collection<Recipe<?>> updatedRecipes = new ArrayList<>(originalRecipes.size());
        int replacements = 0;

        for (Recipe<?> recipe : originalRecipes) {
            if (!(recipe instanceof SmithingTransformRecipe smithingRecipe)) {
                updatedRecipes.add(recipe);
                continue;
            }

            ResourceLocation recipeId = recipe.getId();
            if (!settings.allowsRecipe(recipeId) || isArmorRecipe(smithingRecipe)) {
                updatedRecipes.add(recipe);
                continue;
            }

            Optional<SmithingParts> parts = SmithingParts.from(smithingRecipe, logger, recipeId);
            if (parts.isEmpty()) {
                updatedRecipes.add(recipe);
                continue;
            }

            Optional<ResourceLocation> templateId = extractSingleResourceLocation(parts.get().template(), recipeId, "template", logger);
            if (templateId.isEmpty() || !settings.textureChangeTemplates().contains(templateId.get())) {
                updatedRecipes.add(recipe);
                continue;
            }

            IngredientState additionState = inspectAddition(parts.get().addition(), recipeId, logger);
            if (additionState == IngredientState.VANILLA || additionState == IngredientState.SKIP) {
                updatedRecipes.add(recipe);
                continue;
            }

            ResourceLocation replacementId = settings.replacementFor(templateId.get());
            Item replacementItem = ForgeRegistries.ITEMS.getValue(replacementId);
            if (replacementItem == null) {
                logger.warn("Skipping smithing recipe {} because replacement item {} does not exist.", recipeId, replacementId);
                updatedRecipes.add(recipe);
                continue;
            }

            ItemStack result = smithingRecipe.getResultItem(RegistryAccess.EMPTY).copy();
            updatedRecipes.add(new SmithingTransformRecipe(
                    recipeId,
                    parts.get().template(),
                    parts.get().base(),
                    Ingredient.of(new ItemLike[]{replacementItem}),
                    result
            ));
            replacements++;

            if (settings.debugLogging()) {
                logger.info("Replaced smithing addition for recipe {} using template {} -> {}.", recipeId, templateId.get(), replacementId);
            }
        }

        if (replacements > 0) {
            recipeManager.replaceRecipes(updatedRecipes);
            logger.info("Applied {} smithing recipe fix(es).", replacements);
        }
        return replacements;
    }

    private static boolean isArmorRecipe(SmithingTransformRecipe recipe) {
        return recipe.getResultItem(RegistryAccess.EMPTY).getItem() instanceof ArmorItem;
    }

    private static Optional<ResourceLocation> extractSingleResourceLocation(Ingredient ingredient, ResourceLocation recipeId, String role, Logger logger) {
        JsonElement json = ingredient.toJson();
        if (!json.isJsonObject()) {
            logger.warn("Skipping smithing recipe {} because {} ingredient is too complex to inspect safely.", recipeId, role);
            return Optional.empty();
        }

        JsonObject object = json.getAsJsonObject();
        if (object.has("item")) {
            return Optional.ofNullable(ResourceLocation.tryParse(object.get("item").getAsString()));
        }
        if (object.has("tag")) {
            logger.warn("Skipping smithing recipe {} because {} ingredient uses a tag and cannot be matched safely.", recipeId, role);
            return Optional.empty();
        }

        logger.warn("Skipping smithing recipe {} because {} ingredient uses a custom or unsupported format.", recipeId, role);
        return Optional.empty();
    }

    private static IngredientState inspectAddition(Ingredient ingredient, ResourceLocation recipeId, Logger logger) {
        JsonElement json = ingredient.toJson();
        if (!json.isJsonObject()) {
            logger.warn("Skipping smithing recipe {} because addition ingredient is too complex to inspect safely.", recipeId);
            return IngredientState.SKIP;
        }

        JsonObject object = json.getAsJsonObject();
        if (object.has("item")) {
            ResourceLocation itemId = ResourceLocation.tryParse(object.get("item").getAsString());
            if (itemId == null) {
                logger.warn("Skipping smithing recipe {} because addition item id is invalid.", recipeId);
                return IngredientState.SKIP;
            }
            return "minecraft".equals(itemId.getNamespace()) ? IngredientState.VANILLA : IngredientState.MODDED;
        }
        if (object.has("tag")) {
            ResourceLocation tagId = ResourceLocation.tryParse(object.get("tag").getAsString());
            if (tagId == null) {
                logger.warn("Skipping smithing recipe {} because addition tag id is invalid.", recipeId);
                return IngredientState.SKIP;
            }
            return "minecraft".equals(tagId.getNamespace()) ? IngredientState.VANILLA : IngredientState.MODDED;
        }

        logger.warn("Skipping smithing recipe {} because addition ingredient uses a custom or unsupported format.", recipeId);
        return IngredientState.SKIP;
    }

    private static Field findField(String name) {
        Field field = ObfuscationReflectionHelper.findField(SmithingTransformRecipe.class, name);
        field.setAccessible(true);
        return field;
    }

    private enum IngredientState {
        VANILLA,
        MODDED,
        SKIP
    }

    private record SmithingParts(Ingredient template, Ingredient base, Ingredient addition) {
        static Optional<SmithingParts> from(SmithingTransformRecipe recipe, Logger logger, ResourceLocation recipeId) {
            try {
                return Optional.of(new SmithingParts(
                        (Ingredient) TEMPLATE_FIELD.get(recipe),
                        (Ingredient) BASE_FIELD.get(recipe),
                        (Ingredient) ADDITION_FIELD.get(recipe)
                ));
            } catch (IllegalAccessException | RuntimeException exception) {
                logger.warn("Skipping smithing recipe {} because its ingredients could not be inspected.", recipeId, exception);
                return Optional.empty();
            }
        }
    }
}
