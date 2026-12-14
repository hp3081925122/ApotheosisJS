package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.hook.ApothMixinHooks;
import dev.shadowsoffire.apotheosis.spawn.spawner.ApothSpawnerTile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截神话刷怪笼实体生成逻辑，在实体加入世界前触发 ApothEvents.spawnerSpawn。
 */
@Mixin(value = ApothSpawnerTile.SpawnerLogicExt.class)
public abstract class ApothSpawnerLogicMixin {
    @Unique
    private ApothSpawnerTile apotheosisjs$tile;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void apotheosisjs$captureOuterTile(ApothSpawnerTile tile, CallbackInfo ci) {
        this.apotheosisjs$tile = tile;
    }

    @Redirect(
            method = "serverTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;tryAddFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)Z"
            )
    )
    private boolean apotheosisjs$interceptSpawnerEntityAdd(ServerLevel level, Entity entity, ServerLevel tickLevel, BlockPos pos) {
        if (this.apotheosisjs$tile != null) {
            if (!ApothMixinHooks.fireSpawnerSpawn(level, pos, this.apotheosisjs$tile, entity)) {
                return false;
            }
        }
        return level.tryAddFreshEntityWithPassengers(entity);
    }
}
