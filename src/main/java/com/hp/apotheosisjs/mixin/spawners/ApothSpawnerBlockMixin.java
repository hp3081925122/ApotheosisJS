package com.hp.apotheosisjs.mixin.spawners;

import com.hp.apotheosisjs.hook.SpawnersHooks;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.EnchantSpawnerAttrEventJS;
import dev.shadowsoffire.apothic_spawners.block.ApothSpawnerBlock;
import dev.shadowsoffire.apothic_spawners.block.ApothSpawnerTile;
import dev.shadowsoffire.apothic_spawners.modifiers.SpawnerModifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截 1.21.1 ApothSpawnerBlock.useItemOn：
 * 在刷怪笼右键应用改造配方前触发 ApothEvents.spawnerModify，支持取消操作与覆写主副手物品消耗规则。
 */
@Mixin(value = ApothSpawnerBlock.class)
public abstract class ApothSpawnerBlockMixin {

    @Unique
    private static final ThreadLocal<EnchantSpawnerAttrEventJS.SpawnerModify> APOTHEOSISJS_MODIFY_EV = new ThreadLocal<>();

    @Redirect(
            method = "useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/ItemInteractionResult;",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apothic_spawners/modifiers/SpawnerModifier;apply(Ldev/shadowsoffire/apothic_spawners/block/ApothSpawnerTile;)Z"
            )
    )
    private boolean apotheosisjs$interceptApply(SpawnerModifier modifier, ApothSpawnerTile tile,
                                                ItemStack stack, BlockState state, Level world, BlockPos pos,
                                                Player player, InteractionHand hand, BlockHitResult hit) {
        if (!world.isClientSide && ApothEvents.SPAWNER_MODIFY.hasListeners()) {
            ItemStack otherStack = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            EnchantSpawnerAttrEventJS.SpawnerModify ev = SpawnersHooks.fireSpawnerModify(player, world, pos, tile, modifier, stack, otherStack);
            if (ev == null) {
                return false;
            }
            APOTHEOSISJS_MODIFY_EV.set(ev);
        }
        return modifier.apply(tile);
    }

    @Redirect(
            method = "useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/ItemInteractionResult;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V",
                    ordinal = 0
            )
    )
    private void apotheosisjs$maybeShrinkMainHand(ItemStack stack, int count) {
        EnchantSpawnerAttrEventJS.SpawnerModify ev = APOTHEOSISJS_MODIFY_EV.get();
        if (ev == null || ev.isConsumesMainHand()) {
            stack.shrink(count);
        }
    }

    @Redirect(
            method = "useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/ItemInteractionResult;",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apothic_spawners/modifiers/SpawnerModifier;consumesOffhand()Z"
            )
    )
    private boolean apotheosisjs$overrideConsumesOffhand(SpawnerModifier modifier) {
        EnchantSpawnerAttrEventJS.SpawnerModify ev = APOTHEOSISJS_MODIFY_EV.get();
        return ev != null ? ev.isConsumesOffHand() : modifier.consumesOffhand();
    }

    @Inject(
            method = "useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/ItemInteractionResult;",
            at = @At("RETURN")
    )
    private void apotheosisjs$clearModifyContext(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                                 Player player, InteractionHand hand, BlockHitResult hit,
                                                 CallbackInfoReturnable<ItemInteractionResult> cir) {
        APOTHEOSISJS_MODIFY_EV.remove();
    }
}
