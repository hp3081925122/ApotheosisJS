package com.hp.apotheosisjs.bridge;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.CombatEventJS;
import com.hp.apotheosisjs.kubejs.event.ScriptedAffixCallbacks;
import com.hp.apotheosisjs.kubejs.wrapper.ApothAttributesWrapper;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import dev.shadowsoffire.apothic_attributes.api.AbilityCooldowns;
import dev.shadowsoffire.apothic_attributes.modifiers.EntitySlotGroup;
import dev.shadowsoffire.apothic_attributes.modifiers.EquipmentSlotCompat;
import dev.shadowsoffire.apothic_attributes.modifiers.StackAttributeModifiersEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Apothic Attributes 模块隔离桥接类（仅在 ModCompat.isAttributesLoaded() 为真时加载）：
 * 注入 ScriptedAffix 的 AbilityCooldowns（CDR 联动）并桥接 StackAttributeModifiersEvent 到 ApothEvents.itemAttributeModifiers。
 */
public final class AttributesBridge {
    private AttributesBridge() {
    }

    public static void init(IEventBus modBus) {
        ScriptedAffixCallbacks.setCooldownBridge(new ScriptedAffixCallbacks.CooldownBridge() {
            @Override
            public boolean isOnCooldown(LivingEntity entity, ResourceLocation id, int cooldownTicks) {
                return AbilityCooldowns.isOnCooldown(entity, id, cooldownTicks);
            }

            @Override
            public void startCooldown(LivingEntity entity, ResourceLocation id) {
                AbilityCooldowns.startCooldown(entity, id);
            }
        });
        NeoForge.EVENT_BUS.addListener(AttributesBridge::onStackAttributeModifiers);
    }

    public static void onAfterInit() {
    }

    private static void onStackAttributeModifiers(StackAttributeModifiersEvent event) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem());
        if (itemId == null || !ApothEvents.ITEM_ATTRIBUTE_MODIFIERS.hasListeners(itemId)) {
            return;
        }
        try {
            CombatEventJS.ItemAttributeModifiers jsEvent = new CombatEventJS.ItemAttributeModifiers(
                    event.getItemStack(),
                    new StackDelegate(event)
            );
            ApothEvents.ITEM_ATTRIBUTE_MODIFIERS.post(ScriptType.SERVER, itemId, jsEvent);
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.itemAttributeModifiers", t);
        }
    }

    private static final class StackDelegate implements CombatEventJS.ItemAttributeModifiers.Delegate {
        private final StackAttributeModifiersEvent event;

        StackDelegate(StackAttributeModifiersEvent event) {
            this.event = event;
        }

        @Override
        public boolean addModifier(String attributeId, String modifierId, double amount, String operation, String slotGroup) {
            Holder<Attribute> attr = ApothAttributesWrapper.resolveAttribute(attributeId);
            EntitySlotGroup slot = resolveSlotGroup(slotGroup);
            if (attr == null || slot == null || modifierId == null || modifierId.isBlank()) {
                return false;
            }
            return event.addModifier(attr, new AttributeModifier(parseModId(modifierId), amount, parseOperation(operation)), slot);
        }

        @Override
        public void replaceModifier(String attributeId, String modifierId, double amount, String operation, String slotGroup) {
            Holder<Attribute> attr = ApothAttributesWrapper.resolveAttribute(attributeId);
            EntitySlotGroup slot = resolveSlotGroup(slotGroup);
            if (attr == null || slot == null || modifierId == null || modifierId.isBlank()) {
                return;
            }
            event.replaceModifier(attr, new AttributeModifier(parseModId(modifierId), amount, parseOperation(operation)), slot);
        }

        @Override
        public boolean removeModifier(String attributeId, String modifierId) {
            Holder<Attribute> attr = ApothAttributesWrapper.resolveAttribute(attributeId);
            if (attr == null || modifierId == null || modifierId.isBlank()) {
                return false;
            }
            return event.removeModifier(attr, parseModId(modifierId));
        }

        @Override
        public boolean removeAllModifiersFor(String attributeId) {
            Holder<Attribute> attr = ApothAttributesWrapper.resolveAttribute(attributeId);
            return attr != null && event.removeAllModifiersFor(attr);
        }

        @Override
        public void clearModifiers() {
            event.clearModifiers();
        }
    }

    private static ResourceLocation parseModId(String raw) {
        String trimmed = raw.trim();
        return trimmed.contains(":") ? ResourceLocation.parse(trimmed) : ResourceLocation.fromNamespaceAndPath(ApotheosisJS.MOD_ID, trimmed);
    }

    private static AttributeModifier.Operation parseOperation(@Nullable String op) {
        if (op == null || op.isBlank()) {
            return AttributeModifier.Operation.ADD_VALUE;
        }
        return switch (op.trim().toLowerCase(Locale.ROOT)) {
            case "add_multiplied_base", "multiply_base", "add_mult_base" -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
            case "add_multiplied_total", "multiply_total", "add_mult_total" -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
            default -> AttributeModifier.Operation.ADD_VALUE;
        };
    }

    @Nullable
    private static EntitySlotGroup resolveSlotGroup(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return EquipmentSlotCompat.fromVanilla(EquipmentSlotGroup.MAINHAND);
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        EquipmentSlotGroup vanilla = switch (norm) {
            case "any" -> EquipmentSlotGroup.ANY;
            case "mainhand", "main_hand" -> EquipmentSlotGroup.MAINHAND;
            case "offhand", "off_hand" -> EquipmentSlotGroup.OFFHAND;
            case "hand", "hands" -> EquipmentSlotGroup.HAND;
            case "head", "helmet" -> EquipmentSlotGroup.HEAD;
            case "chest", "chestplate" -> EquipmentSlotGroup.CHEST;
            case "legs", "leggings" -> EquipmentSlotGroup.LEGS;
            case "feet", "boots" -> EquipmentSlotGroup.FEET;
            case "armor" -> EquipmentSlotGroup.ARMOR;
            default -> null;
        };
        if (vanilla != null) {
            return EquipmentSlotCompat.fromVanilla(vanilla);
        }
        ResourceLocation rl = norm.contains(":")
                ? ResourceLocation.parse(norm)
                : ResourceLocation.fromNamespaceAndPath("apothic_attributes", norm);
        return ALObjects.BuiltInRegs.ENTITY_SLOT_GROUP.get(rl);
    }
}
