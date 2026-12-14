package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.hook.ApothMixinHooks;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.EnchantSpawnerAttrEventJS;
import dev.shadowsoffire.apotheosis.advancements.AdvancementTriggers;
import dev.shadowsoffire.apotheosis.spawn.modifiers.SpawnerModifier;
import dev.shadowsoffire.apotheosis.spawn.spawner.ApothSpawnerBlock;
import dev.shadowsoffire.apotheosis.spawn.spawner.ApothSpawnerTile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截玩家右键改造神话刷怪笼，仅当脚本监听 ApothEvents.spawnerModify 时接管执行。
 */
@Mixin(value = ApothSpawnerBlock.class)
public abstract class ApothSpawnerBlockMixin {
    @Inject(
            method = "use(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void apotheosisjs$interceptSpawnerModify(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (world.isClientSide || !ApothEvents.SPAWNER_MODIFY.hasListeners()) {
            return;
        }
        BlockEntity te = world.getBlockEntity(pos);
        if (!(te instanceof ApothSpawnerTile tile)) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        ItemStack otherStack = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        SpawnerModifier match = SpawnerModifier.findMatch(tile, stack, otherStack);
        if (match == null) {
            return;
        }
        EnchantSpawnerAttrEventJS.SpawnerModify ev = ApothMixinHooks.fireSpawnerModify(player, world, pos, tile, match, stack, otherStack);
        if (ev == null) {
            // 事件被取消：阻止改造且不消耗物品
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }
        if (match.apply(tile)) {
            if (!player.isCreative()) {
                if (ev.isConsumesMainHand()) {
                    stack.shrink(1);
                }
                if (ev.isConsumesOffHand()) {
                    otherStack.shrink(1);
                }
            }
            if (player instanceof ServerPlayer sp) {
                AdvancementTriggers.SPAWNER_MODIFIER.trigger(sp, tile, match);
            }
            world.sendBlockUpdated(pos, state, state, 3);
            cir.setReturnValue(InteractionResult.SUCCESS);
        } else {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
}
