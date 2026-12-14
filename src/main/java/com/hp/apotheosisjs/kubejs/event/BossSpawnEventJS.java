package com.hp.apotheosisjs.kubejs.event;

import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import org.jspecify.annotations.Nullable;

/**
 * 神话自然入侵者（Invader / Boss）与精英怪（Elite / Miniboss）生成拦截事件。
 */
public final class BossSpawnEventJS {
    private BossSpawnEventJS() {
    }

    public static class Boss implements KubeEvent {
        private final ServerLevel level;
        private final BlockPos pos;
        private final Player nearestPlayer;
        @Nullable
        private final String bossId;
        private final String worldTier;
        private final Mob bossEntity;
        private boolean announce = true;
        private int cooldownTicks;

        public Boss(ServerLevel level, BlockPos pos, Player nearestPlayer, @Nullable String bossId,
                    String worldTier, Mob bossEntity, int defaultCooldown) {
            this.level = level;
            this.pos = pos;
            this.nearestPlayer = nearestPlayer;
            this.bossId = bossId;
            this.worldTier = worldTier;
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
            return bossId;
        }

        @Nullable
        public String getInvaderId() {
            return bossId;
        }

        public String getWorldTier() {
            return worldTier;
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

    public static class Miniboss implements KubeEvent {
        private final ServerLevel level;
        private final BlockPos pos;
        private final Player nearestPlayer;
        @Nullable
        private final String minibossId;
        private final String worldTier;
        private final Mob entity;

        public Miniboss(ServerLevel level, BlockPos pos, Player nearestPlayer, @Nullable String minibossId,
                        String worldTier, Mob entity) {
            this.level = level;
            this.pos = pos;
            this.nearestPlayer = nearestPlayer;
            this.minibossId = minibossId;
            this.worldTier = worldTier;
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
            return minibossId;
        }

        @Nullable
        public String getEliteId() {
            return minibossId;
        }

        public String getWorldTier() {
            return worldTier;
        }

        public Mob getEntity() {
            return entity;
        }
    }
}
