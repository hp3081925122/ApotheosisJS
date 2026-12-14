package com.hp.apotheosisjs.bridge;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.affix.ScriptedAffix;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.LootCategoryEventJS;
import com.hp.apotheosisjs.kubejs.event.ScriptedAffixCallbacks;
import com.hp.apotheosisjs.kubejs.event.SocketingEventJS;
import com.hp.apotheosisjs.kubejs.wrapper.ApothGemWrapper;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.affix.AffixRegistry;
import dev.shadowsoffire.apotheosis.event.CanSocketGemEvent;
import dev.shadowsoffire.apotheosis.event.GetItemSocketsEvent;
import dev.shadowsoffire.apotheosis.event.ItemSocketingEvent;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import dev.shadowsoffire.apothic_attributes.modifiers.EntityEquipmentSlot;
import dev.shadowsoffire.apothic_attributes.modifiers.EntitySlotGroup;
import dev.shadowsoffire.apothic_attributes.modifiers.EquipmentSlotCompat;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Apotheosis 主模块隔离桥接类（仅在 ModCompat.isApotheosisLoaded() 为真时加载）：
 * 负责在 RegisterEvent 中注册自定义 LootCategory、桥接宝石孔位事件以及热重载分类覆盖规则。
 */
public final class ApotheosisBridge {
    private static volatile boolean startupCollected = false;

    private ApotheosisBridge() {
    }

    public static void init(IEventBus modBus) {
        // 26.1.2 AffixRegistry 原生暴露 SubtypedSerializer，直接注册 apotheosisjs:scripted 无需 Mixin
        AffixRegistry.SERIALIZER.register(ScriptedAffix.CODEC_ID, ScriptedAffix.CODEC);
        modBus.addListener(ApotheosisBridge::onRegister);
        NeoForge.EVENT_BUS.addListener(ApotheosisBridge::onCanSocketGem);
        NeoForge.EVENT_BUS.addListener(ApotheosisBridge::onItemSocketing);
        NeoForge.EVENT_BUS.addListener(ApotheosisBridge::onGetItemSockets);
    }

    public static void collectStartupLootCategories() {
        if (startupCollected) {
            return;
        }
        startupCollected = true;
        if (ApothEvents.REGISTER_LOOT_CATEGORIES.hasListeners()) {
            try {
                ApothEvents.REGISTER_LOOT_CATEGORIES.post(ScriptType.STARTUP, new LootCategoryEventJS.Register());
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.registerLootCategories", t);
            }
        }
    }

    private static void onRegister(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Apoth.BuiltInRegs.LOOT_CATEGORY.key())) {
            return;
        }
        collectStartupLootCategories();
        List<LootCategoryEventJS.PendingCategory> pending = LootCategoryEventJS.getPendingCategories();
        if (pending.isEmpty()) {
            return;
        }
        event.register(Apoth.BuiltInRegs.LOOT_CATEGORY.key(), helper -> {
            for (LootCategoryEventJS.PendingCategory item : pending) {
                EntitySlotGroup slotGroup = buildSlotGroup(item.id(), item.slots());
                helper.register(item.id(), new LootCategory(item.validator(), slotGroup, item.priority()));
                ApotheosisJS.LOGGER.info("[ApotheosisJS] Registered custom LootCategory '{}'.", item.id());
            }
        });
    }

    private static EntitySlotGroup buildSlotGroup(Identifier categoryId, List<String> slotNames) {
        if (slotNames == null || slotNames.isEmpty()) {
            return EquipmentSlotCompat.fromVanilla(EquipmentSlotGroup.MAINHAND);
        }
        // 单一标准组名直接复用已注册的 EntitySlotGroup（含 Curios 槽位组）
        if (slotNames.size() == 1) {
            EntitySlotGroup direct = resolveDirectSlotGroup(slotNames.getFirst());
            if (direct != null) {
                return direct;
            }
        }
        List<Holder<EntityEquipmentSlot>> holders = new ArrayList<>();
        for (String raw : slotNames) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String norm = raw.trim().toLowerCase(Locale.ROOT);
            EquipmentSlot vanilla = switch (norm) {
                case "mainhand", "main_hand" -> EquipmentSlot.MAINHAND;
                case "offhand", "off_hand" -> EquipmentSlot.OFFHAND;
                case "head", "helmet" -> EquipmentSlot.HEAD;
                case "chest", "chestplate" -> EquipmentSlot.CHEST;
                case "legs", "leggings" -> EquipmentSlot.LEGS;
                case "feet", "boots" -> EquipmentSlot.FEET;
                default -> null;
            };
            if (vanilla != null) {
                holders.add(EquipmentSlotCompat.fromVanilla(vanilla));
                continue;
            }
            Identifier id = norm.contains(":")
                    ? Identifier.parse(norm)
                    : Identifier.fromNamespaceAndPath("apothic_attributes", norm);
            ALObjects.BuiltInRegs.ENTITY_EQUIPMENT_SLOT.get(id).ifPresent(holders::add);
        }
        if (holders.isEmpty()) {
            return EquipmentSlotCompat.fromVanilla(EquipmentSlotGroup.MAINHAND);
        }
        return new EntitySlotGroup(
                Identifier.fromNamespaceAndPath(ApotheosisJS.MOD_ID, "cat_" + categoryId.getPath()),
                HolderSet.direct(holders)
        );
    }

    public static EntitySlotGroup resolveDirectSlotGroup(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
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
        Identifier rl = norm.contains(":")
                ? Identifier.parse(norm)
                : Identifier.fromNamespaceAndPath("apothic_attributes", norm);
        return ALObjects.BuiltInRegs.ENTITY_SLOT_GROUP.getValue(rl);
    }

    public static void reloadServerRules() {
        LootCategoryEventJS.clearServerOverrides();
        if (ApothEvents.LOOT_CATEGORY_OVERRIDE.hasListeners()) {
            try {
                ApothEvents.LOOT_CATEGORY_OVERRIDE.post(ScriptType.SERVER, new LootCategoryEventJS.Override(true));
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.lootCategoryOverride (server)", t);
            }
        }
    }

    public static void clearServerScriptedHandlers() {
        ScriptedAffixCallbacks.clearServerHandlers();
    }

    private static void onCanSocketGem(CanSocketGemEvent event) {
        if (!ApothEvents.CAN_SOCKET_GEM.hasListeners()) {
            return;
        }
        try {
            SocketingEventJS.CanSocket jsEvent = new SocketingEventJS.CanSocket(
                    event.getInputStack(),
                    event.getInputGem(),
                    ApothGemWrapper.getGemId(event.getInputGem()),
                    ApothGemWrapper.getGemPurity(event.getInputGem())
            );
            EventResult res = ApothEvents.CAN_SOCKET_GEM.post(ScriptType.SERVER, jsEvent);
            if (res.interruptFalse()) {
                event.setCanceled(true);
            }
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.canSocketGem", t);
        }
    }

    private static void onItemSocketing(ItemSocketingEvent event) {
        if (!ApothEvents.SOCKET_GEM.hasListeners()) {
            return;
        }
        try {
            SocketingEventJS.ModifyResult jsEvent = new SocketingEventJS.ModifyResult(
                    event.getInputStack(),
                    event.getInputGem(),
                    ApothGemWrapper.getGemId(event.getInputGem()),
                    ApothGemWrapper.getGemPurity(event.getInputGem()),
                    event.getOutput(),
                    event::setOutput
            );
            ApothEvents.SOCKET_GEM.post(ScriptType.SERVER, jsEvent);
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.socketGem", t);
        }
    }

    private static void onGetItemSockets(GetItemSocketsEvent event) {
        Identifier itemId = BuiltInRegistries.ITEM.getKey(event.getStack().getItem());
        if (itemId == null || !ApothEvents.GET_ITEM_SOCKETS.hasListeners(itemId)) {
            return;
        }
        try {
            SocketingEventJS.GetSockets jsEvent = new SocketingEventJS.GetSockets(
                    event.getStack(),
                    event.getSockets(),
                    event::setSockets
            );
            ApothEvents.GET_ITEM_SOCKETS.post(ScriptType.SERVER, itemId, jsEvent);
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.getItemSockets", t);
        }
    }
}
