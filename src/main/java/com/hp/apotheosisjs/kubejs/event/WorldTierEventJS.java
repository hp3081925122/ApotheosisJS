package com.hp.apotheosisjs.kubejs.event;

import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.world.entity.player.Player;

/**
 * 1.21.1 新增：世界等级（World Tier）切换与解锁判定事件。
 */
public final class WorldTierEventJS {
    private WorldTierEventJS() {
    }

    /**
     * 玩家尝试通过界面（Ctrl+T）切换世界等级时触发：
     * cancel() 可阻止切换（例如战斗中禁止切档、需要消耗道具或冷却未结束）；setToTier 可重定向目标等级。
     */
    public static class Change implements KubeEvent {
        private final Player player;
        private final String fromTier;
        private String toTier;

        public Change(Player player, String fromTier, String toTier) {
            this.player = player;
            this.fromTier = fromTier;
            this.toTier = toTier;
        }

        public Player getPlayer() {
            return player;
        }

        public String getFromTier() {
            return fromTier;
        }

        public String getToTier() {
            return toTier;
        }

        public void setToTier(String toTier) {
            if (toTier != null && !toTier.isBlank()) {
                this.toTier = toTier.trim();
            }
        }
    }

    /**
     * 查询某世界等级对玩家是否已解锁时触发（拦截 WorldTier.isUnlocked）：
     * 可通过 setUnlocked(true/false) 按 GameStages / 维度 / 任务进度自由解锁或锁定世界等级。
     */
    public static class Unlock implements KubeEvent {
        private final Player player;
        private final String tier;
        private final boolean defaultUnlocked;
        private boolean unlocked;

        public Unlock(Player player, String tier, boolean defaultUnlocked) {
            this.player = player;
            this.tier = tier;
            this.defaultUnlocked = defaultUnlocked;
            this.unlocked = defaultUnlocked;
        }

        public Player getPlayer() {
            return player;
        }

        public String getTier() {
            return tier;
        }

        public boolean isDefaultUnlocked() {
            return defaultUnlocked;
        }

        public boolean isUnlocked() {
            return unlocked;
        }

        public void setUnlocked(boolean unlocked) {
            this.unlocked = unlocked;
        }
    }
}
