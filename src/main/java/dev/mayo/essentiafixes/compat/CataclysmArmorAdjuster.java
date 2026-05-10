package dev.mayo.essentiafixes.compat;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

import static dev.mayo.essentiafixes.compat.CompatIds.id;

public final class CataclysmArmorAdjuster {
    private static final Map<ResourceLocation, Integer> HELMET_ARMOR_VALUES = Map.of(id("cataclysm", "monstrous_helm"), 5);
    private static final UUID HEAD_ARMOR_MODIFIER_UUID = UUID.fromString("2AD3F246-FEE1-4E67-B886-69FD380BB150");

    private static Field defenseField;
    private static Field defaultModifiersField;
    private static Field knockbackResistanceField;

    private CataclysmArmorAdjuster() {
    }

    public static void applyOverrides(Logger logger) {
        if (!ModList.get().isLoaded("cataclysm")) {
            return;
        }

        for (Map.Entry<ResourceLocation, Integer> entry : HELMET_ARMOR_VALUES.entrySet()) {
            Item item = ForgeRegistries.ITEMS.getValue(entry.getKey());
            if (item instanceof ArmorItem armorItem && armorItem.getType() == ArmorItem.Type.HELMET) {
                try {
                    defenseField().setInt(armorItem, entry.getValue());
                    defaultModifiersField().set(armorItem, buildModifiers(armorItem, entry.getValue()));
                } catch (ReflectiveOperationException | RuntimeException exception) {
                    logger.warn("Failed to patch base armor fields for {}. Attribute event normalization will still run.", entry.getKey(), exception);
                }
            }
        }
    }

    public static void normalizeHelmetModifiers(ItemAttributeModifierEvent event, Logger logger) {
        if (!ModList.get().isLoaded("cataclysm") || event.getSlotType() != EquipmentSlot.HEAD) {
            return;
        }

        Item item = event.getItemStack().getItem();
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(item);
        Integer armor = HELMET_ARMOR_VALUES.get(itemId);
        if (armor == null || !(item instanceof ArmorItem armorItem) || armorItem.getType() != ArmorItem.Type.HELMET) {
            return;
        }

        event.removeAttribute(Attributes.ARMOR);
        event.removeAttribute(Attributes.ARMOR_TOUGHNESS);
        event.removeAttribute(Attributes.KNOCKBACK_RESISTANCE);
        event.addModifier(Attributes.ARMOR, new AttributeModifier(HEAD_ARMOR_MODIFIER_UUID, "Armor modifier", armor, AttributeModifier.Operation.ADDITION));
        event.addModifier(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(HEAD_ARMOR_MODIFIER_UUID, "Armor toughness", armorItem.getToughness(), AttributeModifier.Operation.ADDITION));

        float knockbackResistance = getKnockbackResistance(armorItem, logger);
        if (knockbackResistance > 0.0F) {
            event.addModifier(
                    Attributes.KNOCKBACK_RESISTANCE,
                    new AttributeModifier(HEAD_ARMOR_MODIFIER_UUID, "Armor knockback resistance", knockbackResistance, AttributeModifier.Operation.ADDITION)
            );
        }
    }

    private static Multimap<Attribute, AttributeModifier> buildModifiers(ArmorItem armorItem, int defense) {
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ARMOR, new AttributeModifier(HEAD_ARMOR_MODIFIER_UUID, "Armor modifier", defense, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(HEAD_ARMOR_MODIFIER_UUID, "Armor toughness", armorItem.getToughness(), AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    private static float getKnockbackResistance(ArmorItem armorItem, Logger logger) {
        try {
            return knockbackResistanceField().getFloat(armorItem);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            logger.debug("Failed to read armor knockback resistance from {}", armorItem, exception);
            return 0.0F;
        }
    }

    private static Field defenseField() {
        if (defenseField == null) {
            defenseField = findArmorField("f_40381_");
        }
        return defenseField;
    }

    private static Field defaultModifiersField() {
        if (defaultModifiersField == null) {
            defaultModifiersField = findArmorField("f_40383_");
        }
        return defaultModifiersField;
    }

    private static Field knockbackResistanceField() {
        if (knockbackResistanceField == null) {
            knockbackResistanceField = findArmorField("f_40378_");
        }
        return knockbackResistanceField;
    }

    private static Field findArmorField(String name) {
        Field field = ObfuscationReflectionHelper.findField(ArmorItem.class, name);
        field.setAccessible(true);
        return field;
    }
}
