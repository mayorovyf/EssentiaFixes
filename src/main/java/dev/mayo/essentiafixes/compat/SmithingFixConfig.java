package dev.mayo.essentiafixes.compat;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static dev.mayo.essentiafixes.compat.CompatIds.id;

public final class SmithingFixConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> TEXTURE_CHANGE_TEMPLATES = BUILDER
            .comment("Templates that should trigger smithing addition replacement when matched.")
            .defineListAllowEmpty(List.of("texture_change_templates"), List::of, SmithingFixConfig::isStringValue);
    private static final ForgeConfigSpec.ConfigValue<String> DEFAULT_REPLACEMENT_ADDITION = BUILDER
            .comment("Fallback vanilla item used when a template-specific replacement is not configured.")
            .define("default_replacement_addition", "minecraft:netherite_ingot");
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> TEMPLATE_REPLACEMENTS = BUILDER
            .comment("Template-specific replacements in the form modid:template=minecraft:diamond.")
            .defineListAllowEmpty(List.of("template_replacements"), List::of, SmithingFixConfig::isStringValue);
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> RECIPE_BLACKLIST = BUILDER
            .comment("Recipe ids that should never be changed.")
            .defineListAllowEmpty(List.of("recipe_blacklist"), List::of, SmithingFixConfig::isStringValue);
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> RECIPE_WHITELIST = BUILDER
            .comment("If not empty, only these recipe ids may be changed.")
            .defineListAllowEmpty(List.of("recipe_whitelist"), List::of, SmithingFixConfig::isStringValue);
    private static final ForgeConfigSpec.BooleanValue DEBUG_LOGGING = BUILDER
            .comment("Enable detailed smithing fixer logs.")
            .define("debug_logging", false);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private SmithingFixConfig() {
    }

    public static Settings snapshot(Logger logger) {
        Set<ResourceLocation> templates = parseResourceLocations(TEXTURE_CHANGE_TEMPLATES.get(), "texture_change_templates", logger);
        Map<ResourceLocation, ResourceLocation> replacements = parseTemplateReplacements(TEMPLATE_REPLACEMENTS.get(), logger);
        Set<ResourceLocation> blacklist = parseResourceLocations(RECIPE_BLACKLIST.get(), "recipe_blacklist", logger);
        Set<ResourceLocation> whitelist = parseResourceLocations(RECIPE_WHITELIST.get(), "recipe_whitelist", logger);

        ResourceLocation defaultReplacement = parseResourceLocation(DEFAULT_REPLACEMENT_ADDITION.get(), "default_replacement_addition", logger);
        if (defaultReplacement == null) {
            defaultReplacement = id("minecraft", "netherite_ingot");
            logger.warn("Invalid smithing default replacement '{}'; falling back to {}.", DEFAULT_REPLACEMENT_ADDITION.get(), defaultReplacement);
        }

        return new Settings(templates, defaultReplacement, replacements, blacklist, whitelist, DEBUG_LOGGING.get());
    }

    private static boolean isStringValue(Object value) {
        return value instanceof String;
    }

    private static Set<ResourceLocation> parseResourceLocations(List<? extends String> values, String fieldName, Logger logger) {
        Set<ResourceLocation> parsed = new LinkedHashSet<>();
        for (String value : values) {
            ResourceLocation id = parseResourceLocation(value, fieldName, logger);
            if (id != null) {
                parsed.add(id);
            }
        }
        return parsed;
    }

    private static Map<ResourceLocation, ResourceLocation> parseTemplateReplacements(List<? extends String> values, Logger logger) {
        Map<ResourceLocation, ResourceLocation> parsed = new LinkedHashMap<>();
        for (String value : values) {
            int separator = value.indexOf('=');
            if (separator <= 0 || separator == value.length() - 1) {
                logger.warn("Ignoring invalid template replacement '{}'. Expected modid:template=minecraft:item.", value);
                continue;
            }

            ResourceLocation template = parseResourceLocation(value.substring(0, separator), "template_replacements", logger);
            ResourceLocation replacement = parseResourceLocation(value.substring(separator + 1), "template_replacements", logger);
            if (template != null && replacement != null) {
                parsed.put(template, replacement);
            }
        }
        return parsed;
    }

    private static ResourceLocation parseResourceLocation(String raw, String fieldName, Logger logger) {
        ResourceLocation id = ResourceLocation.tryParse(raw);
        if (id == null) {
            logger.warn("Ignoring invalid resource location '{}' in {}.", raw, fieldName);
        }
        return id;
    }

    public record Settings(
            Set<ResourceLocation> textureChangeTemplates,
            ResourceLocation defaultReplacementAddition,
            Map<ResourceLocation, ResourceLocation> templateReplacements,
            Set<ResourceLocation> recipeBlacklist,
            Set<ResourceLocation> recipeWhitelist,
            boolean debugLogging
    ) {
        public boolean isEmpty() {
            return textureChangeTemplates.isEmpty();
        }

        public boolean allowsRecipe(ResourceLocation recipeId) {
            return !recipeBlacklist.contains(recipeId) && (recipeWhitelist.isEmpty() || recipeWhitelist.contains(recipeId));
        }

        public ResourceLocation replacementFor(ResourceLocation templateId) {
            return templateReplacements.getOrDefault(templateId, defaultReplacementAddition);
        }
    }
}
