package com.hp.apotheosisjs.mixin.apotheosis;

import com.hp.apotheosisjs.hook.ApotheosisHooks;
import dev.shadowsoffire.apotheosis.AdventureConfig;
import dev.shadowsoffire.apotheosis.mobs.ApothMobEvents;
import dev.shadowsoffire.apotheosis.mobs.types.Elite;
import dev.shadowsoffire.apotheosis.mobs.types.Invader;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/**
 * 拦截 1.21.1 ApothMobEvents 中的入侵者（Invader/Boss）与精英怪（Elite/Miniboss）自然生成。
 */
@Mixin(value = ApothMobEvents.class, remap = false)
public abstract class ApothMobEventsMixin {

    @Shadow
    private static boolean canSpawn(LevelAccessor world, Mob entity, double playerDist) {
        throw new AssertionError();
    }

    @Shadow
    public static void sendInvaderSpawnNotification(ServerLevel sLevel, Mob invader) {
        throw new AssertionError();
    }

    @Shadow
    private static void applyClusteredCooldown(ServerLevel level, Player trigger, WorldTier tier, Mob boss, long end) {
        throw new AssertionError();
    }

    @Unique
    private static final ThreadLocal<Invader> APOTHEOSISJS_CURRENT_INVADER = new ThreadLocal<>();

    @Redirect(
            method = "trySpawnInvader",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apotheosis/mobs/types/Invader;createBoss(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Ldev/shadowsoffire/apotheosis/tiers/GenContext;)Lnet/minecraft/world/entity/Mob;"
            ),
            remap = false
    )
    private Mob apotheosisjs$captureInvader(Invader def, ServerLevelAccessor level, BlockPos pos, GenContext ctx) {
        APOTHEOSISJS_CURRENT_INVADER.set(def);
        return def.createBoss(level, pos, ctx);
    }

    @Redirect(
            method = "trySpawnInvader",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apotheosis/mobs/ApothMobEvents;canSpawn(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Mob;D)Z"
            ),
            remap = false
    )
    private boolean apotheosisjs$interceptInvaderSpawn(LevelAccessor world, Mob boss, double playerDist,
                                                       FinalizeSpawnEvent e, Mob originalMob, GenContext ctx, Player player) {
        if (!canSpawn(world, boss, playerDist)) {
            return false;
        }
        Invader def = APOTHEOSISJS_CURRENT_INVADER.get();
        if (def != null && world instanceof ServerLevelAccessor sLevel) {
            ApotheosisHooks.BossSpawnContext hookCtx = ApotheosisHooks.fireBossSpawn(
                    sLevel.getLevel(),
                    boss.blockPosition(),
                    player,
                    def,
                    ctx.tier(),
                    boss,
                    AdventureConfig.bossSpawnCooldown
            );
            if (hookCtx.cancelled) {
                return false;
            }
            ApotheosisHooks.setBossContext(hookCtx);
        }
        return true;
    }

    @Redirect(
            method = "trySpawnInvader",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apotheosis/mobs/ApothMobEvents;sendInvaderSpawnNotification(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;)V"
            ),
            remap = false
    )
    private void apotheosisjs$maybeAnnounceInvader(ServerLevel sLevel, Mob invader) {
        ApotheosisHooks.BossSpawnContext ctx = ApotheosisHooks.getBossContext();
        if (ctx == null || ctx.announce) {
            sendInvaderSpawnNotification(sLevel, invader);
        }
    }

    @Redirect(
            method = "trySpawnInvader",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apotheosis/mobs/ApothMobEvents;applyClusteredCooldown(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/player/Player;Ldev/shadowsoffire/apotheosis/tiers/WorldTier;Lnet/minecraft/world/entity/Mob;J)V"
            ),
            remap = false
    )
    private void apotheosisjs$applyCustomCooldown(ServerLevel level, Player trigger, WorldTier tier, Mob boss, long end) {
        ApotheosisHooks.BossSpawnContext ctx = ApotheosisHooks.getBossContext();
        long finalEnd = ctx != null ? (level.getGameTime() + ctx.cooldownTicks) : end;
        applyClusteredCooldown(level, trigger, tier, boss, finalEnd);
    }

    @Inject(method = "trySpawnInvader", at = @At("RETURN"), remap = false)
    private void apotheosisjs$clearInvaderContext(FinalizeSpawnEvent e, Mob mob, GenContext ctx, Player player, CallbackInfoReturnable<Boolean> cir) {
        APOTHEOSISJS_CURRENT_INVADER.remove();
        ApotheosisHooks.clearBossContext();
    }

    @Redirect(
            method = "delayedEliteMobs",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apotheosis/mobs/types/Elite;transformMiniboss(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/entity/Mob;Ldev/shadowsoffire/apotheosis/tiers/GenContext;)V"
            ),
            remap = false
    )
    private void apotheosisjs$interceptEliteTransform(Elite def, ServerLevelAccessor level, Mob mob, GenContext ctx) {
        ServerLevel sLevel = level.getLevel();
        Player nearest = null;
        String playerUuid = mob.getPersistentData().getStringOr(Elite.PLAYER_KEY, "");
        if (!playerUuid.isEmpty()) {
            try {
                nearest = sLevel.getPlayerByUUID(UUID.fromString(playerUuid));
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (nearest == null) {
            nearest = sLevel.getNearestPlayer(mob, -1);
        }
        if (!ApotheosisHooks.fireMinibossSpawn(sLevel, mob.blockPosition(), nearest, def, ctx.tier(), mob)) {
            mob.getPersistentData().remove(Elite.MINIBOSS_KEY);
            mob.getPersistentData().remove(Elite.PLAYER_KEY);
            return;
        }
        def.transformMiniboss(level, mob, ctx);
    }
}
