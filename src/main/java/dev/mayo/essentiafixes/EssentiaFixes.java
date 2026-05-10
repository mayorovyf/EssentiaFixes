package dev.mayo.essentiafixes;

import com.mojang.logging.LogUtils;
import dev.mayo.essentiafixes.compat.CompatService;
import dev.mayo.essentiafixes.compat.SmithingFixConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Collection;

@Mod(EssentiaFixes.MOD_ID)
public final class EssentiaFixes {
    public static final String MOD_ID = "essentiafixes";

    public static final Logger LOGGER = LogUtils.getLogger();
    private static final String TMRV_MOD_ID = "toomanyrecipeviewers";
    private static final String EMI_DELIGHT_MOD_ID = "emidelight";
    private static final String FARMERS_DELIGHT_MOD_ID = "farmersdelight";
    private static final String CURIOS_MOD_ID = "curios";
    private static final String RELICS_MOD_ID = "relics";
    private static final String GALOSPHERE_MOD_ID = "galosphere";
    private static final String MOWZIES_MOBS_MOD_ID = "mowziesmobs";
    private static final String TMRV_JEI_PLUGINS_CLASS = "dev.nolij.toomanyrecipeviewers.JEIPlugins";
    private static final String FARMERS_DELIGHT_JEI_PLUGIN_CLASS = "vectorwing.farmersdelight.integration.jei.JEIPlugin";
    private static final String CURIOS_SLOT_MANAGER_CLASS = "top.theillusivec4.curios.common.data.CuriosSlotManager";
    private static final String CURIOS_SLOT_TYPE_CLASS = "top.theillusivec4.curios.common.slottype.SlotType";
    private static final String PINK_SALT_PILLAR_CLASS = "net.orcinus.galosphere.entities.PinkSaltPillar";
    private static final String AXE_ATTACK_CLASS = "com.bobmowzie.mowziesmobs.server.entity.effects.EntityAxeAttack";
    private static final String CURIOS_BACK_SLOT = "back";
    private static final ResourceLocation FARMERS_DELIGHT_JEI_PLUGIN_ID =
            ResourceLocation.fromNamespaceAndPath(FARMERS_DELIGHT_MOD_ID, "jei_plugin");
    private static final ResourceLocation STERLING_HELMET_ID =
            ResourceLocation.fromNamespaceAndPath(GALOSPHERE_MOD_ID, "sterling_helmet");
    private static final ResourceLocation WROUGHT_AXE_ID =
            ResourceLocation.fromNamespaceAndPath(MOWZIES_MOBS_MOD_ID, "wrought_axe");
    private static final UUID HEAD_ARMOR_MODIFIER_UUID =
            UUID.fromString("2AD3F246-FEE1-4E67-B886-69FD380BB150");
    private static final TagKey<EntityType<?>> FORGE_BOSSES_TAG =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("forge", "bosses"));
    private static final TagKey<EntityType<?>> COMMON_BOSSES_TAG =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "bosses"));
    private static final double STERLING_HELMET_BONUS_ARMOR = 1.0D;
    private static final float SALTBOUND_TABLET_BOSS_DAMAGE_MULTIPLIER = 0.2F;
    private static final float WROUGHT_AXE_SWEEP_DAMAGE_MULTIPLIER = 9.0F / 7.0F;

    public EssentiaFixes(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.COMMON, SmithingFixConfig.SPEC);
        context.getModEventBus().addListener(this::onClientSetup);
        context.getModEventBus().addListener(this::onCommonSetup);
        context.getModEventBus().addListener(this::onLoadComplete);
        context.getModEventBus().addListener(CompatService.get()::onBuildCreativeTabContents);
        MinecraftForge.EVENT_BUS.addListener(this::onItemAttributeModifiers);
        MinecraftForge.EVENT_BUS.addListener(this::onLivingHurt);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStarted);
        MinecraftForge.EVENT_BUS.register(CompatService.get());
        CompatService.get().bootstrap();
    }

    private void onClientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            disableFarmersDelightTmrvPlugin();
            disableCuriosBackSlot("CLIENT");
        });
    }

    private void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> CompatService.get().applyCommonSetup());
    }

    private void onLoadComplete(final FMLLoadCompleteEvent event) {
        CompatService.get().onLoadComplete();
    }

    private static void disableFarmersDelightTmrvPlugin() {
        if (!ModList.get().isLoaded(TMRV_MOD_ID)) {
            return;
        }
        if (!ModList.get().isLoaded(EMI_DELIGHT_MOD_ID)) {
            LOGGER.debug("Skipping TMRV Farmer's Delight fix because {} is not loaded", EMI_DELIGHT_MOD_ID);
            return;
        }
        if (!ModList.get().isLoaded(FARMERS_DELIGHT_MOD_ID)) {
            LOGGER.debug("Skipping TMRV Farmer's Delight fix because {} is not loaded", FARMERS_DELIGHT_MOD_ID);
            return;
        }

        try {
            Class<?> jeiPluginsClass = Class.forName(TMRV_JEI_PLUGINS_CLASS);
            int removedFromAllPlugins = removeFarmersDelightPlugin(jeiPluginsClass.getField("allPlugins"));
            int removedFromModPlugins = removeFarmersDelightPlugin(jeiPluginsClass.getField("modPlugins"));

            if (removedFromAllPlugins > 0 || removedFromModPlugins > 0) {
                LOGGER.info(
                        "Disabled Farmer's Delight JEI bridge inside TMRV to avoid duplicate EMI pages (allPlugins: {}, modPlugins: {})",
                        removedFromAllPlugins,
                        removedFromModPlugins
                );
            } else {
                LOGGER.debug("Farmer's Delight JEI bridge was not present in TMRV plugin lists");
            }
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.error("Failed to disable Farmer's Delight JEI bridge inside TMRV", exception);
        }
    }

    @SuppressWarnings("unchecked")
    private static int removeFarmersDelightPlugin(Field field) throws IllegalAccessException {
        List<Object> plugins = (List<Object>) field.get(null);
        int sizeBefore = plugins.size();
        plugins.removeIf(EssentiaFixes::isFarmersDelightJeiPlugin);
        return sizeBefore - plugins.size();
    }

    private static boolean isFarmersDelightJeiPlugin(Object plugin) {
        if (plugin == null) {
            return false;
        }
        if (FARMERS_DELIGHT_JEI_PLUGIN_CLASS.equals(plugin.getClass().getName())) {
            return true;
        }

        try {
            Method getPluginUid = plugin.getClass().getMethod("getPluginUid");
            Object pluginUid = getPluginUid.invoke(plugin);
            return FARMERS_DELIGHT_JEI_PLUGIN_ID.equals(pluginUid);
        } catch (ReflectiveOperationException exception) {
            LOGGER.debug("Could not inspect JEI plugin {} while filtering TMRV", plugin.getClass().getName(), exception);
            return false;
        }
    }

    private void onServerStarted(final ServerStartedEvent event) {
        disableCuriosBackSlot("SERVER");
        CompatService.get().onServerStarted();
    }

    private static void disableCuriosBackSlot(String managerFieldName) {
        if (!ModList.get().isLoaded(CURIOS_MOD_ID)) {
            return;
        }
        if (!ModList.get().isLoaded(RELICS_MOD_ID)) {
            LOGGER.debug("Skipping Curios back slot fix because {} is not loaded", RELICS_MOD_ID);
            return;
        }

        try {
            Class<?> curiosSlotManagerClass = Class.forName(CURIOS_SLOT_MANAGER_CLASS);
            Field managerField = curiosSlotManagerClass.getField(managerFieldName);
            Object manager = managerField.get(null);

            if (manager == null) {
                LOGGER.debug("Skipping Curios back slot fix because {} manager is not initialized yet", managerFieldName);
                return;
            }

            Method getSlots = curiosSlotManagerClass.getMethod("getSlots");
            @SuppressWarnings("unchecked")
            Map<String, Object> slots = (Map<String, Object>) getSlots.invoke(manager);
            Object backSlot = slots.get(CURIOS_BACK_SLOT);

            if (backSlot == null) {
                LOGGER.debug("Curios {} manager does not contain a {} slot", managerFieldName, CURIOS_BACK_SLOT);
                return;
            }
            if (getCuriosSlotSize(backSlot) == 0) {
                LOGGER.debug("Curios {} manager already has {} slot disabled", managerFieldName, CURIOS_BACK_SLOT);
                return;
            }

            Map<String, Object> updatedSlots = new LinkedHashMap<>(slots);
            updatedSlots.put(CURIOS_BACK_SLOT, createZeroSizedCuriosSlot(backSlot));

            Field slotsField = curiosSlotManagerClass.getDeclaredField("slots");
            slotsField.setAccessible(true);
            slotsField.set(manager, updatedSlots);

            LOGGER.info("Disabled Curios {} slot in {} manager", CURIOS_BACK_SLOT, managerFieldName);
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.error("Failed to disable Curios {} slot in {} manager", CURIOS_BACK_SLOT, managerFieldName, exception);
        }
    }

    private static int getCuriosSlotSize(Object slot) throws ReflectiveOperationException {
        Method getSize = slot.getClass().getMethod("getSize");
        return (Integer) getSize.invoke(slot);
    }

    private static Object createZeroSizedCuriosSlot(Object slot) throws ReflectiveOperationException {
        Method writeNbt = slot.getClass().getMethod("writeNbt");
        CompoundTag slotData = (CompoundTag) writeNbt.invoke(slot);
        slotData.putInt("Size", 0);

        Class<?> slotTypeClass = Class.forName(CURIOS_SLOT_TYPE_CLASS);
        Method from = slotTypeClass.getMethod("from", CompoundTag.class);
        return from.invoke(null, slotData);
    }

    private void onItemAttributeModifiers(final ItemAttributeModifierEvent event) {
        if (!ModList.get().isLoaded(GALOSPHERE_MOD_ID)) {
            return;
        }
        if (event.getSlotType() != EquipmentSlot.HEAD) {
            return;
        }

        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if (!STERLING_HELMET_ID.equals(itemId)) {
            return;
        }

        Collection<AttributeModifier> armorModifiers = event.removeAttribute(Attributes.ARMOR);
        double mergedArmor = armorModifiers.stream()
                .mapToDouble(AttributeModifier::getAmount)
                .sum() + STERLING_HELMET_BONUS_ARMOR;

        event.addModifier(
                Attributes.ARMOR,
                new AttributeModifier(
                        HEAD_ARMOR_MODIFIER_UUID,
                        "Armor modifier",
                        mergedArmor,
                        AttributeModifier.Operation.ADDITION
                )
        );
    }

    private void onLivingHurt(final LivingHurtEvent event) {
        if (isSaltboundTabletBossHit(event.getSource().getDirectEntity(), event.getSource().getEntity(), event.getEntity())) {
            event.setAmount(event.getAmount() * SALTBOUND_TABLET_BOSS_DAMAGE_MULTIPLIER);
            return;
        }
        if (!ModList.get().isLoaded(MOWZIES_MOBS_MOD_ID)) {
            return;
        }
        if (!isHorizontalWroughtAxeSweep(event.getSource().getDirectEntity(), event.getSource().getEntity())) {
            return;
        }

        event.setAmount(event.getAmount() * WROUGHT_AXE_SWEEP_DAMAGE_MULTIPLIER);
    }

    private static boolean isSaltboundTabletBossHit(Entity directEntity, Entity attacker, Entity target) {
        if (!ModList.get().isLoaded(GALOSPHERE_MOD_ID)) {
            return false;
        }
        if (!(attacker instanceof Player)) {
            return false;
        }
        if (!(target instanceof net.minecraft.world.entity.LivingEntity livingTarget) || !isBoss(livingTarget)) {
            return false;
        }
        return directEntity != null && PINK_SALT_PILLAR_CLASS.equals(directEntity.getClass().getName());
    }

    private static boolean isBoss(net.minecraft.world.entity.LivingEntity entity) {
        return entity instanceof EnderDragon
                || entity instanceof WitherBoss
                || entity.getType().is(FORGE_BOSSES_TAG)
                || entity.getType().is(COMMON_BOSSES_TAG);
    }

    private static boolean isHorizontalWroughtAxeSweep(Entity directEntity, Entity attacker) {
        if (!(attacker instanceof Player)) {
            return false;
        }
        if (directEntity == null || !AXE_ATTACK_CLASS.equals(directEntity.getClass().getName())) {
            return false;
        }

        try {
            Method getVertical = directEntity.getClass().getMethod("getVertical");
            Object verticalValue = getVertical.invoke(directEntity);
            if (!(verticalValue instanceof Boolean vertical) || vertical) {
                return false;
            }

            Method getAxeStack = directEntity.getClass().getMethod("getAxeStack");
            Object axeStackValue = getAxeStack.invoke(directEntity);
            if (!(axeStackValue instanceof ItemStack axeStack)) {
                return false;
            }

            return WROUGHT_AXE_ID.equals(ForgeRegistries.ITEMS.getKey(axeStack.getItem()));
        } catch (ReflectiveOperationException exception) {
            LOGGER.debug("Failed to inspect Mowzie axe attack entity {}", directEntity.getClass().getName(), exception);
            return false;
        }
    }
}
