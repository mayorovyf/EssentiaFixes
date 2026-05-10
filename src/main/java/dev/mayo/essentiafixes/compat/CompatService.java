package dev.mayo.essentiafixes.compat;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.mayo.essentiafixes.EssentiaFixes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.brewing.IBrewingRecipe;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static dev.mayo.essentiafixes.compat.CompatIds.id;

public final class CompatService {
    private static final CompatService INSTANCE = new CompatService(EssentiaFixes.LOGGER);

    private static final ResourceLocation ETHEREAL_SPIRIT_ID = id("born_in_chaos_v1", "ethereal_spirit");
    private static final ResourceLocation BISON_FUR_BLOCK_ID = id("alexsmobs", "bison_fur_block");
    private static final ResourceLocation BISON_CARPET_ID = id("alexsmobs", "bison_carpet");
    private static final ResourceLocation NATURALIST_FUR_ID = id("naturalist", "fur");
    private static final ResourceLocation KNOCKBACK_RESISTANCE_ID = id("alexsmobs", "knockback_resistance");
    private static final ResourceLocation LONG_KNOCKBACK_RESISTANCE_ID = id("alexsmobs", "long_knockback_resistance");
    private static final ResourceLocation STRONG_KNOCKBACK_RESISTANCE_ID = id("alexsmobs", "strong_knockback_resistance");
    private static final ResourceLocation PINK_SALT_PILLAR_ID = id("galosphere", "pink_salt_pillar");
    private static final ResourceLocation TWIGS_PEBBLE_ID = id("twigs", "pebble");
    private static final String BOSS_CHECKLIST_BOSSES_PATH = "assets/boss_checklist/bosses.json";
    private static final float TWIGS_PEBBLE_DAMAGE = 3.0F;

    private final Logger logger;
    private final CompatConfigManager configManager;
    private final RefurbishedSlicingCompat refurbishedSlicingCompat;
    private CompatConfig config = CompatConfig.defaults();
    private Set<ResourceLocation> bossChecklistBossIds;
    private boolean bossChecklistBossIdsLoaded;

    private CompatService(Logger logger) {
        this.logger = logger;
        this.configManager = new CompatConfigManager(logger);
        this.refurbishedSlicingCompat = new RefurbishedSlicingCompat(logger);
    }

    public static CompatService get() {
        return INSTANCE;
    }

    public void bootstrap() {
        config = configManager.loadOrCreate();
        registerCarryOnPickupHook();
        if (config.debugCompatFixes()) {
            logger.info(
                    "[compat] loaded; natures_spirit={}, refurbished_furniture={}, bbs={}, boss_checklist={}, born_in_chaos_v1={}, carryon={}, alexsmobs={}, naturalist={}",
                    ModList.get().isLoaded("natures_spirit"),
                    ModList.get().isLoaded("refurbished_furniture"),
                    ModList.get().isLoaded("bbs"),
                    ModList.get().isLoaded("boss_checklist"),
                    ModList.get().isLoaded("born_in_chaos_v1"),
                    ModList.get().isLoaded("carryon"),
                    ModList.get().isLoaded("alexsmobs"),
                    ModList.get().isLoaded("naturalist")
            );
        }
    }

    public CompatConfig config() {
        return config;
    }

    public void applyCommonSetup() {
        CataclysmArmorAdjuster.applyOverrides(logger);
    }

    public void onLoadComplete() {
        if (config.enableFurUnificationFix() && ModList.get().isLoaded("alexsmobs") && ModList.get().isLoaded("naturalist")) {
            patchAlexsMobsBrewingRecipes();
        }
    }

    public void onServerStarted() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        removeValhelsiaCurtainCraftingRecipes(server);
        refurbishedSlicingCompat.onServerStarted(config, server);
    }

    public void onBuildCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        hideStacks(event, HiddenTargets.SPELUNKERY_ITEMS, ModList.get().isLoaded("spelunkery"));
        hideStacks(event, HiddenTargets.RESONARIUM_ITEMS, true);
        hideStacks(event, HiddenTargets.FUR_ITEMS, config.enableFurUnificationFix() && config.hideBearAndBisonFurInUi() && ModList.get().isLoaded("alexsmobs"));
        hideStacks(event, HiddenTargets.REFURBISHED_FOOD_ITEMS, config.enableRefurbishedFoodCleanupFix() && ModList.get().isLoaded("refurbished_furniture"));
        hideMatching(event, ValhelsiaFurnitureCompat::shouldHide, config.enableValhelsiaFurnitureCurtainsOnlyFix() && ModList.get().isLoaded("valhelsia_furniture"));
        refurbishedSlicingCompat.onBuildCreativeTabContents(config, event);
    }

    @SubscribeEvent
    public void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new SmithingRecipeReloadListener(event.getServerResources(), logger));
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        FixesCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onItemAttributeModifiers(ItemAttributeModifierEvent event) {
        CataclysmArmorAdjuster.normalizeHelmetModifiers(event, logger);
    }

    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        if (!config.enableSaltboundTabletBossFix() || !ModList.get().isLoaded("galosphere")) {
            return;
        }

        LivingEntity target = event.getEntity();
        if (!isBossTarget(target)) {
            return;
        }

        DamageSource source = event.getSource();
        Entity direct = source.getDirectEntity();
        Entity attacker = source.getEntity();
        if (matchesEntityType(direct, PINK_SALT_PILLAR_ID) && attacker instanceof Player) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onLivingHurt(LivingHurtEvent event) {
        if (!config.enableTwigsPebbleDamageFix() || !ModList.get().isLoaded("twigs")) {
            return;
        }

        Entity direct = event.getSource().getDirectEntity();
        if (matchesEntityType(direct, TWIGS_PEBBLE_ID) && Math.abs(event.getAmount() - 1.0F) < 0.001F) {
            event.setAmount(TWIGS_PEBBLE_DAMAGE);
        }
    }

    @SubscribeEvent
    public void onItemTooltip(ItemTooltipEvent event) {
        if (!config.enableFurUnificationFix() || !ModList.get().isLoaded("alexsmobs") || event.getToolTip().isEmpty()) {
            return;
        }

        ResourceLocation key = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if (HiddenTargets.FUR_ITEMS.contains(key)) {
            event.getToolTip().set(0, Component.translatable("tooltip.essentiafixes.fur_item"));
        } else if (BISON_FUR_BLOCK_ID.equals(key)) {
            event.getToolTip().set(0, Component.translatable("tooltip.essentiafixes.fur_block"));
        } else if (BISON_CARPET_ID.equals(key)) {
            event.getToolTip().set(0, Component.translatable("tooltip.essentiafixes.fur_carpet"));
        }
    }

    @SubscribeEvent
    public void onWandererTrades(WandererTradesEvent event) {
        if (!config.enableFurUnificationFix() || !ModList.get().isLoaded("alexsmobs") || !ModList.get().isLoaded("naturalist")) {
            return;
        }

        List<VillagerTrades.ItemListing> trades = event.getGenericTrades();
        trades.removeIf(listing -> listingSellsAny(listing, HiddenTargets.FUR_ITEMS));

        Item furItem = ForgeRegistries.ITEMS.getValue(NATURALIST_FUR_ID);
        if (furItem != null && furItem != Items.AIR) {
            trades.add((trader, random) -> new MerchantOffer(new ItemStack(Items.EMERALD), new ItemStack(furItem), 2, 1, 0.05F));
        }
    }

    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!config.enableEternalSpiritNonEdibleFix() || !ModList.get().isLoaded("born_in_chaos_v1")) {
            return;
        }

        ResourceLocation key = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if (ETHEREAL_SPIRIT_ID.equals(key)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    private void hideStacks(BuildCreativeModeTabContentsEvent event, Set<ResourceLocation> targets, boolean enabled) {
        hideMatching(event, targets::contains, enabled);
    }

    private void hideMatching(BuildCreativeModeTabContentsEvent event, java.util.function.Predicate<ResourceLocation> predicate, boolean enabled) {
        if (!enabled) {
            return;
        }

        List<ItemStack> toRemove = new ArrayList<>();
        for (Map.Entry<ItemStack, ?> entry : event.getEntries()) {
            ItemStack stack = entry.getKey();
            if (stack != null && !stack.isEmpty()) {
                ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
                if (predicate.test(id)) {
                    toRemove.add(stack);
                }
            }
        }
        toRemove.forEach(stack -> event.getEntries().remove(stack));
    }

    private void removeValhelsiaCurtainCraftingRecipes(MinecraftServer server) {
        if (server == null || !config.enableValhelsiaFurnitureCurtainsOnlyFix() || !ModList.get().isLoaded("valhelsia_furniture")) {
            return;
        }

        RecipeManager recipeManager = server.getRecipeManager();
        List<Recipe<?>> keptRecipes = new ArrayList<>();
        int removed = 0;

        for (Recipe<?> recipe : recipeManager.getRecipes()) {
            if (ValhelsiaFurnitureCompat.shouldRemoveCurtainRecipe(recipe.getId())) {
                removed++;
            } else {
                keptRecipes.add(recipe);
            }
        }

        if (removed > 0) {
            recipeManager.replaceRecipes(keptRecipes);
        }
        if (config.debugCompatFixes()) {
            logger.info("[compat] valhelsia curtain crafting recipes removed: {}", removed);
        }
    }

    private void registerCarryOnPickupHook() {
        if (!config.enableCarryOnAggroFix() || !ModList.get().isLoaded("carryon")) {
            return;
        }

        try {
            Class<?> eventClass = Class.forName("tschipp.carryon.events.EntityPickupEvent");
            Method addListener = MinecraftForge.EVENT_BUS.getClass().getMethod("addListener", EventPriority.class, boolean.class, Class.class, Consumer.class);
            addListener.invoke(MinecraftForge.EVENT_BUS, EventPriority.NORMAL, false, eventClass, (Consumer<Object>) this::onCarryOnEntityPickup);
        } catch (ReflectiveOperationException exception) {
            if (config.debugCompatFixes()) {
                logger.warn("[compat] failed to register Carry On pickup hook", exception);
            }
        }
    }

    private void onCarryOnEntityPickup(Object rawEvent) {
        if (!config.enableCarryOnAggroFix() || !(rawEvent instanceof Event event)) {
            return;
        }

        try {
            Field targetField = rawEvent.getClass().getField("target");
            if (targetField.get(rawEvent) instanceof Entity entity && (entity instanceof EnderMan || isAggroed(entity))) {
                event.setCanceled(true);
            }
        } catch (ReflectiveOperationException exception) {
            if (config.debugCompatFixes()) {
                logger.warn("[compat] failed during Carry On pickup check", exception);
            }
        }
    }

    private boolean isAggroed(Entity entity) {
        if (entity instanceof NeutralMob neutralMob && neutralMob.getRemainingPersistentAngerTime() > 0) {
            return true;
        }
        return entity instanceof Mob mob && mob.getTarget() != null;
    }

    private boolean listingSellsAny(VillagerTrades.ItemListing listing, Set<ResourceLocation> targetIds) {
        try {
            MerchantOffer offer = listing.getOffer(null, RandomSource.create(0L));
            if (offer != null) {
                ResourceLocation offeredId = ForgeRegistries.ITEMS.getKey(offer.getResult().getItem());
                return targetIds.contains(offeredId);
            }
        } catch (RuntimeException ignored) {
        }

        try {
            Field sellingItemField = listing.getClass().getDeclaredField("sellingItem");
            sellingItemField.setAccessible(true);
            if (sellingItemField.get(listing) instanceof ItemStack stack) {
                ResourceLocation offeredId = ForgeRegistries.ITEMS.getKey(stack.getItem());
                return targetIds.contains(offeredId);
            }
        } catch (ReflectiveOperationException ignored) {
        }

        return false;
    }

    private void patchAlexsMobsBrewingRecipes() {
        try {
            Item furItem = ForgeRegistries.ITEMS.getValue(NATURALIST_FUR_ID);
            if (furItem == null || furItem == Items.AIR) {
                return;
            }

            Field recipesField = BrewingRecipeRegistry.class.getDeclaredField("recipes");
            recipesField.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<IBrewingRecipe> recipes = (List<IBrewingRecipe>) recipesField.get(null);
            Constructor<?> constructor = Class.forName("com.github.alexthe666.alexsmobs.effect.ProperBrewingRecipe")
                    .getConstructor(Ingredient.class, Ingredient.class, ItemStack.class);

            for (int i = 0; i < recipes.size(); i++) {
                IBrewingRecipe recipe = recipes.get(i);
                if (!recipe.getClass().getName().equals("com.github.alexthe666.alexsmobs.effect.ProperBrewingRecipe")) {
                    continue;
                }

                Field ingredientField = recipe.getClass().getDeclaredField("ingredient");
                Field inputField = recipe.getClass().getDeclaredField("input");
                Field outputField = recipe.getClass().getDeclaredField("output");
                ingredientField.setAccessible(true);
                inputField.setAccessible(true);
                outputField.setAccessible(true);

                Ingredient ingredient = (Ingredient) ingredientField.get(recipe);
                if (!ingredientContainsAny(ingredient, HiddenTargets.FUR_ITEMS)) {
                    continue;
                }

                ItemStack output = ((ItemStack) outputField.get(recipe)).copy();
                ResourceLocation outputId = ForgeRegistries.POTIONS.getKey(PotionUtils.getPotion(output));
                if (KNOCKBACK_RESISTANCE_ID.equals(outputId) || LONG_KNOCKBACK_RESISTANCE_ID.equals(outputId) || STRONG_KNOCKBACK_RESISTANCE_ID.equals(outputId)) {
                    Ingredient input = (Ingredient) inputField.get(recipe);
                    Object replacement = constructor.newInstance(input, Ingredient.of(new ItemStack(furItem)), output);
                    recipes.set(i, (IBrewingRecipe) replacement);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            if (config.debugCompatFixes()) {
                logger.warn("[compat] failed to patch Alex's Mobs brewing recipes", exception);
            }
        }
    }

    private boolean ingredientContainsAny(Ingredient ingredient, Set<ResourceLocation> targetIds) {
        for (ItemStack stack : ingredient.getItems()) {
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (targetIds.contains(key)) {
                return true;
            }
        }
        return false;
    }

    private boolean isBossTarget(LivingEntity target) {
        if (target instanceof EnderDragon || target instanceof WitherBoss) {
            return true;
        }

        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
        return key != null && getBossChecklistBossIds().contains(key);
    }

    private Set<ResourceLocation> getBossChecklistBossIds() {
        if (bossChecklistBossIdsLoaded) {
            return bossChecklistBossIds == null ? Set.of() : bossChecklistBossIds;
        }

        bossChecklistBossIdsLoaded = true;
        bossChecklistBossIds = new HashSet<>();
        if (!ModList.get().isLoaded("boss_checklist")) {
            return bossChecklistBossIds;
        }

        try (InputStream stream = CompatService.class.getClassLoader().getResourceAsStream(BOSS_CHECKLIST_BOSSES_PATH)) {
            if (stream == null) {
                return bossChecklistBossIds;
            }

            for (JsonElement element : JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray()) {
                if (element.isJsonObject() && element.getAsJsonObject().has("id")) {
                    ResourceLocation id = ResourceLocation.tryParse(element.getAsJsonObject().get("id").getAsString());
                    if (id != null) {
                        bossChecklistBossIds.add(id);
                    }
                }
            }
        } catch (Exception exception) {
            if (config.debugCompatFixes()) {
                logger.warn("[compat] failed to load Boss Checklist boss ids", exception);
            }
        }

        return bossChecklistBossIds;
    }

    private boolean matchesEntityType(Entity entity, ResourceLocation id) {
        if (entity == null) {
            return false;
        }

        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id.equals(key);
    }
}
