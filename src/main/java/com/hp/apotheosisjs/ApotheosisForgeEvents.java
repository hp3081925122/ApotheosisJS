package com.hp.apotheosisjs;

import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.EnchantSpawnerAttrEventJS;
import com.hp.apotheosisjs.kubejs.event.SocketingEventJS;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.shadowsoffire.apotheosis.adventure.event.GetItemSocketsEvent;
import dev.shadowsoffire.apotheosis.adventure.event.ItemSocketingEvent;
import dev.shadowsoffire.attributeslib.api.AttributeChangedValueEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Forge 事件总线到 KubeJS ApothEvents 的桥接器：
 * 负责转发 Apotheosis 与 AttributesLib 原生公开事件，并做好高频监听器短路优化。
 */
public final class ApotheosisForgeEvents {
    private ApotheosisForgeEvents() {
    }

    @SubscribeEvent
    public static void onCanSocketGem(ItemSocketingEvent.CanSocket event) {
        if (!ApothEvents.CAN_SOCKET_GEM.hasListeners()) {
            return;
        }
        EventResult result = ApothEvents.CAN_SOCKET_GEM.post(ScriptType.SERVER, new SocketingEventJS.CanSocket(event));
        if (result.interruptFalse()) {
            event.setResult(Event.Result.DENY);
        } else if (result.interruptTrue()) {
            event.setResult(Event.Result.ALLOW);
        }
    }

    @SubscribeEvent
    public static void onSocketGem(ItemSocketingEvent.ModifyResult event) {
        if (!ApothEvents.SOCKET_GEM.hasListeners()) {
            return;
        }
        ApothEvents.SOCKET_GEM.post(ScriptType.SERVER, new SocketingEventJS.ModifyResult(event));
    }

    @SubscribeEvent
    public static void onGetItemSockets(GetItemSocketsEvent event) {
        if (!ApothEvents.GET_ITEM_SOCKETS.hasListeners() || event.getStack().isEmpty()) {
            return;
        }
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(event.getStack().getItem());
        if (itemId == null) {
            return;
        }
        // KubeJS 6 在 post(ScriptType.SERVER, ...) 时会自动串联 SERVER 与 STARTUP 监听器，切勿重复调用
        if (ApothEvents.GET_ITEM_SOCKETS.hasListeners(itemId)) {
            ApothEvents.GET_ITEM_SOCKETS.post(ScriptType.SERVER, itemId, new SocketingEventJS.GetSockets(event));
        }
    }

    @SubscribeEvent
    public static void onAttributeChanged(AttributeChangedValueEvent event) {
        if (!ApothEvents.ATTRIBUTE_CHANGED.hasListeners()) {
            return;
        }
        if (event.getEntity() == null || event.getEntity().level().isClientSide) {
            return;
        }
        ResourceLocation attrId = ForgeRegistries.ATTRIBUTES.getKey(event.getAttributeInstance().getAttribute());
        if (attrId == null || !ApothEvents.ATTRIBUTE_CHANGED.hasListeners(attrId)) {
            return;
        }
        ApothEvents.ATTRIBUTE_CHANGED.post(ScriptType.SERVER, attrId, new EnchantSpawnerAttrEventJS.AttributeChanged(event, attrId.toString()));
    }
}
