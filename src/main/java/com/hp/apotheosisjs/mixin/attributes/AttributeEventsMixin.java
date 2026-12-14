package com.hp.apotheosisjs.mixin.attributes;

import com.hp.apotheosisjs.hook.AttributesHooks;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.CombatEventJS;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import dev.shadowsoffire.apothic_attributes.impl.AttributeEvents;
import dev.shadowsoffire.apothic_attributes.payload.CritParticlePayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截 1.21.1 Apothic Attributes（AttributeEvents）的暴击（apothCriticalStrike）与近战/投射物闪避判定（dodge）。
 */
@Mixin(value = AttributeEvents.class, remap = false)
public abstract class AttributeEventsMixin {

    @Shadow
    public static boolean isDodging(LivingEntity target) {
        throw new AssertionError();
    }

    @Inject(
            method = "apothCriticalStrike(Lnet/neoforged/neoforge/event/entity/living/LivingIncomingDamageEvent;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void apotheosisjs$interceptCriticalStrike(LivingIncomingDamageEvent e, CallbackInfo ci) {
        if (!ApothEvents.CRITICAL_STRIKE.hasListeners()) {
            return;
        }
        LivingEntity attacker = e.getSource().getEntity() instanceof LivingEntity le ? le : null;
        if (attacker == null || e.getSource().is(ALObjects.Tags.CANNOT_CRITICALLY_STRIKE)) {
            return;
        }

        double baseCritChance = attacker.getAttributeValue(ALObjects.Attributes.CRIT_CHANCE);
        float baseCritDmg = (float) attacker.getAttributeValue(ALObjects.Attributes.CRIT_DAMAGE);
        double critChance = baseCritChance;
        float critDmg = baseCritDmg;

        RandomSource rand = e.getEntity().getRandom();
        float baseDamage = e.getAmount();
        float damage = baseDamage;
        int critCount = 0;

        while (rand.nextFloat() <= critChance && critDmg > 1.0F) {
            critChance--;
            damage += baseDamage * (critDmg - 1.0F);
            critDmg *= 0.85F;
            critCount++;
        }

        float multiplier = baseDamage > 0F ? (damage / baseDamage) : 1.0F;
        CombatEventJS.CriticalStrike jsEvent = AttributesHooks.fireCriticalStrike(
                attacker, e.getEntity(), e.getSource(), baseDamage, baseCritChance, baseCritDmg, critCount, multiplier
        );
        if (jsEvent == null) {
            ci.cancel();
            return;
        }

        float finalDamage = baseDamage * jsEvent.getCritMultiplier();
        if (jsEvent.isSendParticles() && finalDamage > baseDamage && !attacker.level().isClientSide()) {
            PacketDistributor.sendToPlayersTrackingChunk(
                    (ServerLevel) attacker.level(),
                    e.getEntity().chunkPosition(),
                    new CritParticlePayload(e.getEntity().getId())
            );
        }
        e.setAmount(finalDamage);
        ci.cancel();
    }

    @Redirect(
            method = "dodge(Lnet/neoforged/neoforge/event/entity/living/LivingIncomingDamageEvent;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apothic_attributes/impl/AttributeEvents;isDodging(Lnet/minecraft/world/entity/LivingEntity;)Z"
            ),
            remap = false
    )
    private boolean apotheosisjs$interceptMeleeDodge(LivingEntity target, LivingIncomingDamageEvent e) {
        if (!isDodging(target)) {
            return false;
        }
        return AttributesHooks.fireDodge(target, e.getSource().getDirectEntity(), e.getSource(), null, false);
    }

    @Redirect(
            method = "dodge(Lnet/neoforged/neoforge/event/entity/ProjectileImpactEvent;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apothic_attributes/impl/AttributeEvents;isDodging(Lnet/minecraft/world/entity/LivingEntity;)Z"
            ),
            remap = false
    )
    private boolean apotheosisjs$interceptProjectileDodge(LivingEntity target, ProjectileImpactEvent e) {
        if (!isDodging(target)) {
            return false;
        }
        return AttributesHooks.fireDodge(target, e.getProjectile().getOwner(), null, e.getProjectile(), true);
    }
}
