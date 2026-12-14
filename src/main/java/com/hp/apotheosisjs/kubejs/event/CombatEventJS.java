package com.hp.apotheosisjs.kubejs.event;

import dev.latvian.mods.kubejs.event.EventJS;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;

import javax.annotation.Nullable;

/**
 * Apothic Attributes（AttributesLib）战斗判定事件：
 * 暴露暴击（含超暴击次数、倍率修改与暴击免疫）和闪避（近战与投射物闪避拦截）。
 */
public final class CombatEventJS {
    private CombatEventJS() {
    }

    /**
     * 神话暴击判定事件（cancel() 令本次攻击不暴击，也可以直接改写最终暴击倍率与粒子开关）。
     */
    public static class CriticalStrike extends EventJS {
        private final LivingEntity attacker;
        private final LivingEntity target;
        private final DamageSource source;
        private final float baseDamage;
        private final double critChance;
        private final float critDamage;
        private final int critCount;
        private float critMultiplier;
        private boolean sendParticles;

        public CriticalStrike(LivingEntity attacker, LivingEntity target, DamageSource source, float baseDamage,
                              double critChance, float critDamage, int critCount, float critMultiplier) {
            this.attacker = attacker;
            this.target = target;
            this.source = source;
            this.baseDamage = baseDamage;
            this.critChance = critChance;
            this.critDamage = critDamage;
            this.critCount = critCount;
            this.critMultiplier = critMultiplier;
            this.sendParticles = critMultiplier > 1.0F;
        }

        public LivingEntity getAttacker() {
            return attacker;
        }

        public LivingEntity getTarget() {
            return target;
        }

        public DamageSource getSource() {
            return source;
        }

        public float getBaseDamage() {
            return baseDamage;
        }

        public double getCritChance() {
            return critChance;
        }

        public float getCritDamage() {
            return critDamage;
        }

        public int getCritCount() {
            return critCount;
        }

        public boolean isCrit() {
            return critMultiplier > 1.0F;
        }

        public float getCritMultiplier() {
            return critMultiplier;
        }

        public void setCritMultiplier(float critMultiplier) {
            this.critMultiplier = Math.max(0.0F, critMultiplier);
            this.sendParticles = this.critMultiplier > 1.0F;
        }

        public boolean isSendParticles() {
            return sendParticles;
        }

        public void setSendParticles(boolean sendParticles) {
            this.sendParticles = sendParticles;
        }
    }

    /**
     * 神话闪避触发事件（仅在闪避判定成功时触发；cancel() 可使本次攻击无法被闪避）。
     */
    public static class Dodge extends EventJS {
        private final LivingEntity target;
        @Nullable
        private final Entity attacker;
        @Nullable
        private final DamageSource source;
        @Nullable
        private final Projectile projectile;
        private final boolean isProjectile;

        public Dodge(LivingEntity target, @Nullable Entity attacker, @Nullable DamageSource source,
                     @Nullable Projectile projectile, boolean isProjectile) {
            this.target = target;
            this.attacker = attacker;
            this.source = source;
            this.projectile = projectile;
            this.isProjectile = isProjectile;
        }

        public LivingEntity getTarget() {
            return target;
        }

        @Nullable
        public Entity getAttacker() {
            return attacker;
        }

        @Nullable
        public DamageSource getSource() {
            return source;
        }

        @Nullable
        public Projectile getProjectile() {
            return projectile;
        }

        public boolean isProjectile() {
            return isProjectile;
        }
    }
}
