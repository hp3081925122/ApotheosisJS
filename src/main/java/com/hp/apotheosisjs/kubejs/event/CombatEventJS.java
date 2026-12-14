package com.hp.apotheosisjs.kubejs.event;

import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

/**
 * Apothic Attributes 战斗判定与物品属性修饰符事件集合（纯原版签名，保证软依赖隔离）。
 */
public final class CombatEventJS {
    private CombatEventJS() {
    }

    public static class CriticalStrike implements KubeEvent {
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

    public static class Dodge implements KubeEvent {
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

    /**
     * 1.21.1 新增：桥接 Apothic Attributes 的 StackAttributeModifiersEvent（支持原版槽位与 Curios 槽位组）。
     */
    public static class ItemAttributeModifiers implements KubeEvent {
        public interface Delegate {
            boolean addModifier(String attributeId, String modifierId, double amount, String operation, String slotGroup);

            void replaceModifier(String attributeId, String modifierId, double amount, String operation, String slotGroup);

            boolean removeModifier(String attributeId, String modifierId);

            boolean removeAllModifiersFor(String attributeId);

            void clearModifiers();
        }

        private final ItemStack stack;
        private final Delegate delegate;

        public ItemAttributeModifiers(ItemStack stack, Delegate delegate) {
            this.stack = stack;
            this.delegate = delegate;
        }

        public ItemStack getItemStack() {
            return stack;
        }

        public ItemStack getStack() {
            return stack;
        }

        public boolean addModifier(String attributeId, String modifierId, double amount, String operation, String slotGroup) {
            return delegate.addModifier(attributeId, modifierId, amount, operation, slotGroup);
        }

        public void replaceModifier(String attributeId, String modifierId, double amount, String operation, String slotGroup) {
            delegate.replaceModifier(attributeId, modifierId, amount, operation, slotGroup);
        }

        public boolean removeModifier(String attributeId, String modifierId) {
            return delegate.removeModifier(attributeId, modifierId);
        }

        public boolean removeAllModifiersFor(String attributeId) {
            return delegate.removeAllModifiersFor(attributeId);
        }

        public void clearModifiers() {
            delegate.clearModifiers();
        }
    }
}
