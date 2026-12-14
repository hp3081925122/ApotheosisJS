package com.hp.apotheosisjs.kubejs.event;

import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 启动期自定义刷怪笼属性注册事件（事件名：ApothEvents.registerSpawnerStats）：
 * 在启动脚本中收集定义，由 SpawnersBridge 在 NeoForge RegisterEvent 中正式注册至 SpawnerStats.REGISTRY。
 */
public class SpawnerStatEventJS implements KubeEvent {

    public enum StatKind {
        BOOLEAN, INT, FLOAT
    }

    public record PendingStat(ResourceLocation id, StatKind kind, boolean boolDefault, int intDefault, int intMin, int intMax,
                              float floatDefault, float floatMin, float floatMax) {
    }

    private static final List<PendingStat> PENDING_STATS = new CopyOnWriteArrayList<>();

    public static List<PendingStat> getPendingStats() {
        return Collections.unmodifiableList(PENDING_STATS);
    }

    private static ResourceLocation parseStatId(String id) {
        String trimmed = id.trim();
        return trimmed.contains(":")
                ? ResourceLocation.parse(trimmed)
                : ResourceLocation.fromNamespaceAndPath("apothic_spawners", trimmed);
    }

    public void registerBoolean(String id, boolean defaultValue) {
        if (id == null || id.isBlank()) {
            return;
        }
        PENDING_STATS.add(new PendingStat(parseStatId(id), StatKind.BOOLEAN, defaultValue, 0, 0, 0, 0F, 0F, 0F));
    }

    public void registerBoolean(String id) {
        registerBoolean(id, false);
    }

    public void registerInt(String id, int defaultValue, int min, int max) {
        if (id == null || id.isBlank()) {
            return;
        }
        PENDING_STATS.add(new PendingStat(parseStatId(id), StatKind.INT, false, defaultValue, min, Math.max(min, max), 0F, 0F, 0F));
    }

    public void registerInt(String id, int defaultValue) {
        registerInt(id, defaultValue, 0, Short.MAX_VALUE);
    }

    public void registerFloat(String id, float defaultValue, float min, float max) {
        if (id == null || id.isBlank()) {
            return;
        }
        PENDING_STATS.add(new PendingStat(parseStatId(id), StatKind.FLOAT, false, 0, 0, 0, defaultValue, min, Math.max(min, max)));
    }
}
