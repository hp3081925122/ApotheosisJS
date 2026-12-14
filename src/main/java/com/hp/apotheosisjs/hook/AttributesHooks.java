package com.hp.apotheosisjs.hook;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.CombatEventJS;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;

import org.jspecify.annotations.Nullable;

/**
 * Apothic Attributes 模块 Mixin 运行时回调容器（严禁放入 mixin 包）。
 */
public final class AttributesHooks {
    private AttributesHooks() {
    }

    public static CombatEventJS.@Nullable CriticalStrike fireCriticalStrike(LivingEntity attacker, LivingEntity target, DamageSource source,
                                                                  float baseDamage, double critChance, float critDamage,
                                                                  int critCount, float critMultiplier) {
        try {
            CombatEventJS.CriticalStrike ev = new CombatEventJS.CriticalStrike(
                    attacker, target, source, baseDamage, critChance, critDamage, critCount, critMultiplier
            );
            EventResult res = ApothEvents.CRITICAL_STRIKE.post(ScriptType.SERVER, ev);
            return res.interruptFalse() ? null : ev;
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.criticalStrike", t);
            return null;
        }
    }

    public static boolean fireDodge(LivingEntity target, @Nullable Entity attacker, @Nullable DamageSource source,
                                    @Nullable Projectile projectile, boolean isProjectile) {
        if (!ApothEvents.DODGE.hasListeners()) {
            return true;
        }
        try {
            EventResult res = ApothEvents.DODGE.post(ScriptType.SERVER,
                    new CombatEventJS.Dodge(target, attacker, source, projectile, isProjectile));
            return !res.interruptFalse();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.dodge", t);
            return true;
        }
    }
}
