package com.hp.apotheosisjs.bridge;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.SpawnerStatEventJS;
import com.hp.apotheosisjs.spawner.CustomSpawnerStat;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.shadowsoffire.apothic_spawners.stats.SpawnerStat;
import dev.shadowsoffire.apothic_spawners.stats.SpawnerStats;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.List;

/**
 * Apothic Spawners 模块隔离桥接类（仅在 ModCompat.isSpawnersLoaded() 为真时加载）：
 * 负责在 NeoForge RegisterEvent 中向 SpawnerStats.REGISTRY 正式注册自定义刷怪笼属性。
 */
public final class SpawnersBridge {
    private static volatile boolean startupCollected = false;

    private SpawnersBridge() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(SpawnersBridge::onRegister);
    }

    public static void collectStartupSpawnerStats() {
        if (startupCollected) {
            return;
        }
        startupCollected = true;
        if (ApothEvents.REGISTER_SPAWNER_STATS.hasListeners()) {
            try {
                ApothEvents.REGISTER_SPAWNER_STATS.post(ScriptType.STARTUP, new SpawnerStatEventJS());
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.registerSpawnerStats", t);
            }
        }
    }

    private static void onRegister(RegisterEvent event) {
        if (!event.getRegistryKey().equals(SpawnerStats.REGISTRY.key())) {
            return;
        }
        collectStartupSpawnerStats();
        List<SpawnerStatEventJS.PendingStat> pending = SpawnerStatEventJS.getPendingStats();
        if (pending.isEmpty()) {
            return;
        }
        event.register(SpawnerStats.REGISTRY.key(), helper -> {
            for (SpawnerStatEventJS.PendingStat statDef : pending) {
                SpawnerStat<?> stat = switch (statDef.kind()) {
                    case BOOLEAN -> new CustomSpawnerStat.CustomBoolStat(statDef.boolDefault());
                    case INT -> new CustomSpawnerStat.CustomIntStat(statDef.intDefault(), statDef.intMin(), statDef.intMax());
                    case FLOAT -> new CustomSpawnerStat.CustomFloatStat(statDef.floatDefault(), statDef.floatMin(), statDef.floatMax());
                };
                helper.register(statDef.id(), stat);
                ApotheosisJS.LOGGER.info("[ApotheosisJS] Registered custom SpawnerStat '{}'.", statDef.id());
            }
        });
    }
}
