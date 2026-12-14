package com.hp.apotheosisjs.mixin.spawners;

import com.hp.apotheosisjs.hook.SpawnersHooks;
import dev.shadowsoffire.apothic_spawners.block.ApothSpawnerTile;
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
 * 拦截 1.21.1 ApothSpawnerTile.SpawnerLogicExt.serverTick 中的实体加入世界调用，触发 ApothEvents.spawnerSpawn。
 */
@Mixin(value = ApothSpawnerTile.SpawnerLogicExt.class)
public abstract class ApothSpawnerLogicMixin {

    @Unique
    private ApothSpawnerTile apotheosisjs$outer;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void apotheosisjs$captureOuter(ApothSpawnerTile outer, CallbackInfo ci) {
        this.apotheosisjs$outer = outer;
    }

    @Redirect(
            method = "serverTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;tryAddFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)Z"
            )
    )
    private boolean apotheosisjs$interceptSpawnerSpawn(ServerLevel level, Entity entity, ServerLevel methodLevel, BlockPos pos) {
        if (this.apotheosisjs$outer != null && !SpawnersHooks.fireSpawnerSpawn(level, pos, this.apotheosisjs$outer, entity)) {
            entity.discard();
            return false;
        }
        return level.tryAddFreshEntityWithPassengers(entity);
    }
}
