package com.hp.apotheosisjs.kubejs.event;

import dev.latvian.mods.kubejs.event.EventJS;
import dev.shadowsoffire.apotheosis.adventure.boss.ApothBoss;
import dev.shadowsoffire.apotheosis.adventure.boss.ApothMiniboss;
import dev.shadowsoffire.apotheosis.adventure.boss.BossRegistry;
import dev.shadowsoffire.apotheosis.adventure.boss.MinibossRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * 神话自然 Boss 与精英怪（Miniboss）生成拦截事件。
 */
public final class BossSpawnEventJS {
    private BossSpawnEventJS() {
    }

    /**
     * 自然 Boss 生成前拦截事件：
     * cancel() 阻止 Boss 生成；setAnnounce(false) 可抑制全服提示与光柱消息；setCooldownTicks 可调整维度冷却。
     */
    public static class Boss extends EventJS {
        private final ServerLevel level;
        private final BlockPos pos;
        private final Player nearestPlayer;
        private final ApothBoss bossDef;
        private final Mob bossEntity;
        private boolean announce = true;
        private int cooldownTicks;

        public Boss(ServerLevel level, BlockPos pos, Player nearestPlayer, ApothBoss bossDef, Mob bossEntity, int defaultCooldown) {
            this.level = level;
            this.pos = pos;
            this.nearestPlayer = nearestPlayer;
            this.bossDef = bossDef;
            this.bossEntity = bossEntity;
            this.cooldownTicks = defaultCooldown;
        }

        public ServerLevel getLevel() {
            return level;
        }

        public BlockPos getPos() {
            return pos;
        }

        public Player getNearestPlayer() {
            return nearestPlayer;
        }

        @Nullable
        public String getBossId() {
            ResourceLocation key = BossRegistry.INSTANCE.getKey(bossDef);
            return key != null ? key.toString() : null;
        }

        public Mob getEntity() {
            return bossEntity;
        }

        public boolean isAnnounce() {
            return announce;
        }

        public void setAnnounce(boolean announce) {
            this.announce = announce;
        }

        public int getCooldownTicks() {
            return cooldownTicks;
        }

        public void setCooldownTicks(int cooldownTicks) {
            this.cooldownTicks = Math.max(0, cooldownTicks);
        }
    }

    /**
     * 精英怪（Miniboss）转化前拦截事件（cancel() 阻止该怪物被转化为精英怪）。
     */
    public static class Miniboss extends EventJS {
        private final ServerLevel level;
        private final BlockPos pos;
        private final Player nearestPlayer;
        private final ApothMiniboss minibossDef;
        private final Mob entity;

        public Miniboss(ServerLevel level, BlockPos pos, Player nearestPlayer, ApothMiniboss minibossDef, Mob entity) {
            this.level = level;
            this.pos = pos;
            this.nearestPlayer = nearestPlayer;
            this.minibossDef = minibossDef;
            this.entity = entity;
        }

        public ServerLevel getLevel() {
            return level;
        }

        public BlockPos getPos() {
            return pos;
        }

        public Player getNearestPlayer() {
            return nearestPlayer;
        }

        @Nullable
        public String getMinibossId() {
            ResourceLocation key = MinibossRegistry.INSTANCE.getKey(minibossDef);
            return key != null ? key.toString() : null;
        }

        public Mob getEntity() {
            return entity;
        }
    }
}
