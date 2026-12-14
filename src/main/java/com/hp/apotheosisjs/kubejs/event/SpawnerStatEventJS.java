package com.hp.apotheosisjs.kubejs.event;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.spawner.CustomSpawnerStat;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.shadowsoffire.apotheosis.spawn.modifiers.SpawnerStats;

/**
 * 启动期自定义刷怪笼属性注册事件（事件名：ApothEvents.registerSpawnerStats）：
 * 注册后可直接用于 spawner_modifier 配方、ApothSpawner.getStat/setStat 以及 spawnerSpawn 出怪回调。
 */
public class SpawnerStatEventJS extends EventJS {
    /**
     * 注册一个布尔型自定义刷怪笼属性。
     */
    public void registerBoolean(String id, boolean defaultValue) {
        if (id == null || id.isBlank()) {
            return;
        }
        String key = id.trim();
        if (SpawnerStats.REGISTRY.containsKey(key)) {
            ApotheosisJS.LOGGER.warn("[ApotheosisJS] SpawnerStat '{}' is already registered, skipping.", key);
            return;
        }
        SpawnerStats.REGISTRY.put(key, new CustomSpawnerStat.CustomBoolStat(key, defaultValue));
    }

    public void registerBoolean(String id) {
        registerBoolean(id, false);
    }

    /**
     * 注册一个整型自定义刷怪笼属性。
     */
    public void registerInt(String id, int defaultValue, int min, int max) {
        if (id == null || id.isBlank()) {
            return;
        }
        String key = id.trim();
        if (SpawnerStats.REGISTRY.containsKey(key)) {
            ApotheosisJS.LOGGER.warn("[ApotheosisJS] SpawnerStat '{}' is already registered, skipping.", key);
            return;
        }
        SpawnerStats.REGISTRY.put(key, new CustomSpawnerStat.CustomIntStat(key, defaultValue, min, Math.max(min, max)));
    }

    public void registerInt(String id, int defaultValue) {
        registerInt(id, defaultValue, 0, Short.MAX_VALUE);
    }
}
