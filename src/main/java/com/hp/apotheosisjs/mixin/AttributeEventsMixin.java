package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.hook.ApothMixinHooks;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.CombatEventJS;
import dev.shadowsoffire.attributeslib.AttributesLib;
import dev.shadowsoffire.attributeslib.api.ALObjects;
import dev.shadowsoffire.attributeslib.impl.AttributeEvents;
import dev.shadowsoffire.attributeslib.packet.CritParticleMessage;
import dev.shadowsoffire.placebo.network.PacketDistro;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截 AttributesLib 暴击与近战/投射物闪避判定，转发至 ApothEvents.criticalStrike 与 ApothEvents.dodge。
 */
@Mixin(value = AttributeEvents.class, remap = false)
public abstract class AttributeEventsMixin {
    @Shadow
    public static boolean isDodging(LivingEntity target) {
        throw new AssertionError();
    }

    @Inject(method = "apothCriticalStrike(Lnet/minecraftforge/event/entity/living/LivingHurtEvent;)V", at = @At("HEAD"), cancellable = true)
    private void apotheosisjs$interceptCrit(LivingHurtEvent e, CallbackInfo ci) {
        if (!ApothEvents.CRITICAL_STRIKE.hasListeners()) {
            return;
        }
        LivingEntity attacker = e.getSource().getEntity() instanceof LivingEntity le ? le : null;
        if (attacker == null) {
            return;
        }
        double critChance = attacker.getAttributeValue(ALObjects.Attributes.CRIT_CHANCE.get());
        float critDmg = (float) attacker.getAttributeValue(ALObjects.Attributes.CRIT_DAMAGE.get());
        RandomSource rand = e.getEntity().getRandom();

        double remainingChance = critChance;
        float curCritDmg = critDmg;
        float critMult = 1.0F;
        int critCount = 0;

        while (rand.nextFloat() <= remainingChance && curCritDmg > 1.0F) {
            remainingChance--;
            critMult *= curCritDmg;
            curCritDmg *= 0.85F;
            critCount++;
        }

        CombatEventJS.CriticalStrike jsEvent = ApothMixinHooks.fireCriticalStrike(
                attacker, e.getEntity(), e.getSource(), e.getAmount(), critChance, critDmg, critCount, critMult
        );
        if (jsEvent != null) {
            float finalMult = jsEvent.getCritMultiplier();
            e.setAmount(e.getAmount() * finalMult);
            if (jsEvent.isSendParticles() && !attacker.level().isClientSide && attacker.level() instanceof ServerLevel sl) {
                PacketDistro.sendToTracking(AttributesLib.CHANNEL, new CritParticleMessage(e.getEntity().getId()), sl, e.getEntity().blockPosition());
            }
        }
        ci.cancel();
    }

    @Redirect(
            method = "dodge(Lnet/minecraftforge/event/entity/living/LivingAttackEvent;)V",
            at = @At(value = "INVOKE", target = "Ldev/shadowsoffire/attributeslib/impl/AttributeEvents;isDodging(Lnet/minecraft/world/entity/LivingEntity;)Z")
    )
    private boolean apotheosisjs$interceptMeleeDodge(LivingEntity target, LivingAttackEvent e) {
        if (!isDodging(target)) {
            return false;
        }
        Entity attacker = e.getSource().getDirectEntity();
        return ApothMixinHooks.fireDodge(target, attacker, e.getSource(), null, false);
    }

    @Redirect(
            method = "dodge(Lnet/minecraftforge/event/entity/ProjectileImpactEvent;)V",
            at = @At(value = "INVOKE", target = "Ldev/shadowsoffire/attributeslib/impl/AttributeEvents;isDodging(Lnet/minecraft/world/entity/LivingEntity;)Z")
    )
    private boolean apotheosisjs$interceptProjectileDodge(LivingEntity target, ProjectileImpactEvent e) {
        if (!isDodging(target)) {
            return false;
        }
        Projectile proj = e.getProjectile();
        return ApothMixinHooks.fireDodge(target, proj != null ? proj.getOwner() : null, null, proj, true);
    }
}
