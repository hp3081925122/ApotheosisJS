package com.hp.apotheosisjs.spawner;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.shadowsoffire.apotheosis.spawn.modifiers.SpawnerStat;
import dev.shadowsoffire.apotheosis.spawn.modifiers.StatModifier;
import dev.shadowsoffire.apotheosis.spawn.spawner.ApothSpawnerBlock;
import dev.shadowsoffire.apotheosis.spawn.spawner.ApothSpawnerTile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Optional;

/**
 * KubeJS 自定义注册的刷怪笼属性实现（数据持久化在 ApothSpawnerTile.getPersistentData() 内，
 * 自动随区块存档、网络包同步以及精准采集掉落的刷怪笼物品保留）。
 */
public final class CustomSpawnerStat {
    public static final String NBT_ROOT = "apotheosisjs_stats";

    private CustomSpawnerStat() {
    }

    public static CompoundTag getOrCreateStore(ApothSpawnerTile tile) {
        CompoundTag persistent = tile.getPersistentData();
        if (!persistent.contains(NBT_ROOT, 10)) {
            persistent.put(NBT_ROOT, new CompoundTag());
        }
        return persistent.getCompound(NBT_ROOT);
    }

    public static CompoundTag getStoreOrEmpty(ApothSpawnerTile tile) {
        CompoundTag persistent = tile.getPersistentData();
        return persistent.contains(NBT_ROOT, 10) ? persistent.getCompound(NBT_ROOT) : new CompoundTag();
    }

    /**
     * 自定义布尔型刷怪笼属性。
     */
    public static class CustomBoolStat implements SpawnerStat<Boolean> {
        private final String id;
        private final boolean defaultValue;
        private final Codec<StatModifier<Boolean>> codec;

        public CustomBoolStat(String id, boolean defaultValue) {
            this.id = id;
            this.defaultValue = defaultValue;
            this.codec = RecordCodecBuilder.create(inst -> inst.group(
                    Codec.BOOL.fieldOf("value").forGetter(StatModifier::value)
            ).apply(inst, val -> new StatModifier<>(this, val, false, true)));
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public Codec<StatModifier<Boolean>> getModifierCodec() {
            return codec;
        }

        @Override
        public Boolean getValue(ApothSpawnerTile spawner) {
            CompoundTag store = getStoreOrEmpty(spawner);
            return store.contains(id) ? store.getBoolean(id) : defaultValue;
        }

        public void setValue(ApothSpawnerTile spawner, boolean val) {
            getOrCreateStore(spawner).putBoolean(id, val);
        }

        @Override
        public Component getTooltip(ApothSpawnerTile spawner) {
            boolean val = getValue(spawner);
            return val != defaultValue ? ApothSpawnerBlock.concat(this.name(), val) : CommonComponents.EMPTY;
        }

        @Override
        public boolean apply(Boolean value, Boolean min, Boolean max, ApothSpawnerTile spawner) {
            boolean old = getValue(spawner);
            if (old == value) {
                return false;
            }
            setValue(spawner, value);
            return true;
        }
    }

    /**
     * 自定义整型数值刷怪笼属性（支持增量加减与 min/max 边界约束）。
     */
    public static class CustomIntStat implements SpawnerStat<Integer> {
        private final String id;
        private final int defaultValue;
        private final int hardMin;
        private final int hardMax;
        private final Codec<StatModifier<Integer>> codec;

        public CustomIntStat(String id, int defaultValue, int hardMin, int hardMax) {
            this.id = id;
            this.defaultValue = defaultValue;
            this.hardMin = hardMin;
            this.hardMax = hardMax;
            this.codec = RecordCodecBuilder.create(inst -> inst.group(
                    Codec.INT.fieldOf("value").forGetter(StatModifier::value),
                    Codec.INT.optionalFieldOf("min").forGetter(m -> Optional.of(m.min())),
                    Codec.INT.optionalFieldOf("max").forGetter(m -> Optional.of(m.max()))
            ).apply(inst, (val, min, max) -> new StatModifier<>(this, val, min.orElse(hardMin), max.orElse(hardMax))));
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public Codec<StatModifier<Integer>> getModifierCodec() {
            return codec;
        }

        @Override
        public Integer getValue(ApothSpawnerTile spawner) {
            CompoundTag store = getStoreOrEmpty(spawner);
            return store.contains(id) ? store.getInt(id) : defaultValue;
        }

        public void setValue(ApothSpawnerTile spawner, int val) {
            getOrCreateStore(spawner).putInt(id, Mth.clamp(val, hardMin, hardMax));
        }

        @Override
        public Component getTooltip(ApothSpawnerTile spawner) {
            int val = getValue(spawner);
            return val != defaultValue ? ApothSpawnerBlock.concat(this.name(), val) : CommonComponents.EMPTY;
        }

        @Override
        public boolean apply(Integer value, Integer min, Integer max, ApothSpawnerTile spawner) {
            int old = getValue(spawner);
            int low = Math.max(hardMin, min != null ? min : hardMin);
            int high = Math.min(hardMax, max != null ? max : hardMax);
            int next = Mth.clamp(old + value, low, high);
            if (next == old) {
                return false;
            }
            setValue(spawner, next);
            return true;
        }
    }
}
