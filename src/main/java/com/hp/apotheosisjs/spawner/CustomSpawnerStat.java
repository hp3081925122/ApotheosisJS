package com.hp.apotheosisjs.spawner;

import com.mojang.serialization.Codec;
import dev.shadowsoffire.apothic_spawners.block.ApothSpawnerTile;
import dev.shadowsoffire.apothic_spawners.stats.CustomStat;
import dev.shadowsoffire.apothic_spawners.stats.SpawnerStat;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

import java.util.Optional;

/**
 * 26.1.2 KubeJS 自定义注册的刷怪笼属性实现：
 * 直接继承 Apothic Spawners 原生 CustomStat<T>，实现 valueCodec() 与 valueStreamCodec()，
 * 由 ApothSpawnerTile 自动持久化、网络同步与保存到刷怪笼物品。
 */
public final class CustomSpawnerStat {
    private CustomSpawnerStat() {
    }

    /**
     * 自定义布尔型刷怪笼属性。
     */
    public static class CustomBoolStat extends CustomStat<Boolean> {
        public CustomBoolStat(boolean defaultValue) {
            super(defaultValue);
        }

        @Override
        public Codec<Boolean> valueCodec() {
            return Codec.BOOL;
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, Boolean> valueStreamCodec() {
            return ByteBufCodecs.BOOL;
        }

        @Override
        public Component getTooltipImpl(ApothSpawnerTile spawner) {
            return SpawnerStat.createTooltip(this, String.valueOf(this.getValue(spawner)));
        }

        @Override
        public boolean applyModifier(ApothSpawnerTile spawner, Boolean value, Optional<Boolean> min, Optional<Boolean> max) {
            boolean old = this.getValue(spawner);
            if (old == value) {
                return false;
            }
            this.setValue(spawner, value);
            return true;
        }
    }

    /**
     * 自定义整型数值刷怪笼属性（支持增量加减与硬边界约束）。
     */
    public static class CustomIntStat extends CustomStat<Integer> {
        private final int hardMin;
        private final int hardMax;

        public CustomIntStat(int defaultValue, int hardMin, int hardMax) {
            super(defaultValue);
            this.hardMin = hardMin;
            this.hardMax = hardMax;
        }

        @Override
        public Codec<Integer> valueCodec() {
            return Codec.INT;
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, Integer> valueStreamCodec() {
            return ByteBufCodecs.VAR_INT;
        }

        @Override
        public Component getTooltipImpl(ApothSpawnerTile spawner) {
            return SpawnerStat.createTooltip(this, String.valueOf(this.getValue(spawner)));
        }

        @Override
        public boolean applyModifier(ApothSpawnerTile spawner, Integer value, Optional<Integer> min, Optional<Integer> max) {
            int old = this.getValue(spawner);
            int low = Math.max(hardMin, min.orElse(hardMin));
            int high = Math.min(hardMax, max.orElse(hardMax));
            int next = Mth.clamp(old + value, low, high);
            if (next == old) {
                return false;
            }
            this.setValue(spawner, next);
            return true;
        }
    }

    /**
     * 自定义浮点型刷怪笼属性（支持增量加减与硬边界约束）。
     */
    public static class CustomFloatStat extends CustomStat<Float> {
        private final float hardMin;
        private final float hardMax;

        public CustomFloatStat(float defaultValue, float hardMin, float hardMax) {
            super(defaultValue);
            this.hardMin = hardMin;
            this.hardMax = hardMax;
        }

        @Override
        public Codec<Float> valueCodec() {
            return Codec.FLOAT;
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, Float> valueStreamCodec() {
            return ByteBufCodecs.FLOAT;
        }

        @Override
        public Component getTooltipImpl(ApothSpawnerTile spawner) {
            return SpawnerStat.createTooltip(this, String.format("%.2f", this.getValue(spawner)));
        }

        @Override
        public boolean applyModifier(ApothSpawnerTile spawner, Float value, Optional<Float> min, Optional<Float> max) {
            float old = this.getValue(spawner);
            float low = Math.max(hardMin, min.orElse(hardMin));
            float high = Math.min(hardMax, max.orElse(hardMax));
            float next = Mth.clamp(old + value, low, high);
            if (Math.abs(next - old) < 1e-6F) {
                return false;
            }
            this.setValue(spawner, next);
            return true;
        }
    }
}
