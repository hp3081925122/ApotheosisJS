package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.hook.ApothMixinHooks;
import dev.shadowsoffire.apotheosis.adventure.boss.ApothBoss;
import dev.shadowsoffire.apotheosis.adventure.boss.ApothMiniboss;
import dev.shadowsoffire.apotheosis.adventure.boss.BossEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.List;

/**
 * 拦截自然 Boss 生成（可取消、抑制播报、改冷却）与精英怪（Miniboss）转化。
 */
@Mixin(value = BossEvents.class, remap = false)
public abstract class BossEventsMixin {
    @Shadow
    private static boolean canSpawn(LevelAccessor world, Mob entity, double playerDist) {
        throw new AssertionError();
    }

    @Redirect(
            method = "naturalBosses(Lnet/minecraftforge/event/entity/living/MobSpawnEvent$FinalizeSpawn;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apotheosis/adventure/boss/ApothBoss;createBoss(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;F)Lnet/minecraft/world/entity/Mob;"
            )
    )
    private Mob apotheosisjs$onCreateBoss(ApothBoss def, ServerLevelAccessor sLevel, BlockPos pos, RandomSource rand, float luck) {
        Mob boss = def.createBoss(sLevel, pos, rand, luck);
        Player nearest = sLevel.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), -1, false);
        ServerLevel serverLevel = sLevel.getLevel();
        if (serverLevel != null && nearest != null) {
            ApothMixinHooks.BossSpawnContext ctx = ApothMixinHooks.fireBossSpawn(serverLevel, pos, nearest, def, boss);
            ApothMixinHooks.setBossContext(ctx);
        } else {
            ApothMixinHooks.clearBossContext();
        }
        return boss;
    }

    @Redirect(
            method = "naturalBosses(Lnet/minecraftforge/event/entity/living/MobSpawnEvent$FinalizeSpawn;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apotheosis/adventure/boss/BossEvents;canSpawn(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Mob;D)Z"
            )
    )
    private boolean apotheosisjs$checkBossCancelled(LevelAccessor world, Mob entity, double playerDist) {
        ApothMixinHooks.BossSpawnContext ctx = ApothMixinHooks.getBossContext();
        if (ctx != null && ctx.cancelled) {
            return false;
        }
        return canSpawn(world, entity, playerDist);
    }

    @Redirect(
            method = "naturalBosses(Lnet/minecraftforge/event/entity/living/MobSpawnEvent$FinalizeSpawn;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/ServerLevelAccessor;players()Ljava/util/List;",
                    remap = true
            )
    )
    private List<? extends Player> apotheosisjs$filterBossAnnounce(ServerLevelAccessor sLevel) {
        ApothMixinHooks.BossSpawnContext ctx = ApothMixinHooks.getBossContext();
        if (ctx != null && !ctx.announce) {
            return Collections.emptyList();
        }
        return sLevel.players();
    }

    @ModifyArg(
            method = "naturalBosses(Lnet/minecraftforge/event/entity/living/MobSpawnEvent$FinalizeSpawn;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lit/unimi/dsi/fastutil/objects/Object2IntMap;put(Ljava/lang/Object;I)I"
            ),
            index = 1
    )
    private int apotheosisjs$modifyBossCooldown(int originalCooldown) {
        ApothMixinHooks.BossSpawnContext ctx = ApothMixinHooks.getBossContext();
        return ctx != null ? ctx.cooldownTicks : originalCooldown;
    }

    @Inject(method = "naturalBosses(Lnet/minecraftforge/event/entity/living/MobSpawnEvent$FinalizeSpawn;)V", at = @At("RETURN"))
    private void apotheosisjs$cleanupBossContext(MobSpawnEvent.FinalizeSpawn e, CallbackInfo ci) {
        ApothMixinHooks.clearBossContext();
    }

    @Redirect(
            method = "minibosses(Lnet/minecraftforge/event/entity/living/MobSpawnEvent$FinalizeSpawn;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apotheosis/adventure/boss/ApothMiniboss;isExcluded(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/entity/MobSpawnType;)Z"
            )
    )
    private boolean apotheosisjs$interceptMiniboss(ApothMiniboss def, Mob mob, ServerLevelAccessor sLevel, MobSpawnType spawnType) {
        if (def.isExcluded(mob, sLevel, spawnType)) {
            return true;
        }
        Player nearest = sLevel.getNearestPlayer(mob, -1);
        ServerLevel serverLevel = sLevel.getLevel();
        if (serverLevel != null && nearest != null) {
            if (!ApothMixinHooks.fireMinibossSpawn(serverLevel, mob.blockPosition(), nearest, def, mob)) {
                return true;
            }
        }
        return false;
    }
}
