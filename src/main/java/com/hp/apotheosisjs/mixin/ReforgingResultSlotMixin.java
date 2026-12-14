package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.hook.ApothMixinHooks;
import dev.shadowsoffire.apotheosis.adventure.affix.reforging.ReforgingMenu;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截重铸结果槽位的取出资格校验与取出完成回调。
 */
@Mixin(value = ReforgingMenu.ReforgingResultSlot.class)
public abstract class ReforgingResultSlotMixin extends SlotItemHandler {
    @Unique
    private ReforgingMenu apotheosisjs$menu;

    public ReforgingResultSlotMixin(IItemHandler itemHandler, int index, int xPosition, int yPosition) {
        super(itemHandler, index, xPosition, yPosition);
    }

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void apotheosisjs$captureOuterMenu(ReforgingMenu menu, IItemHandler itemHandler, int index, int xPosition, int yPosition, CallbackInfo ci) {
        this.apotheosisjs$menu = menu;
    }

    @Inject(method = "mayPickup(Lnet/minecraft/world/entity/player/Player;)Z", at = @At("RETURN"), cancellable = true)
    private void apotheosisjs$checkCanReforge(Player playerIn, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || playerIn.level().isClientSide || this.apotheosisjs$menu == null) {
            return;
        }
        ItemStack input = this.apotheosisjs$menu.getSlot(0).getItem();
        LootRarity rarity = this.apotheosisjs$menu.getRarity();
        if (!ApothMixinHooks.fireCanReforge(playerIn, playerIn.level(), playerIn.blockPosition(), input, rarity, this.getSlotIndex())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "onTake(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"))
    private void apotheosisjs$captureInputBeforeTake(Player player, ItemStack stack, CallbackInfo ci) {
        if (!player.level().isClientSide && this.apotheosisjs$menu != null) {
            ApothMixinHooks.setReforgeTakenInput(this.apotheosisjs$menu.getSlot(0).getItem().copy());
        }
    }

    @Inject(method = "onTake(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V", at = @At("RETURN"))
    private void apotheosisjs$fireCompleteAfterTake(Player player, ItemStack stack, CallbackInfo ci) {
        if (!player.level().isClientSide && this.apotheosisjs$menu != null) {
            ItemStack original = ApothMixinHooks.consumeReforgeTakenInput();
            if (original != null) {
                ApothMixinHooks.fireReforgeComplete(player, player.level(), player.blockPosition(), original, stack, this.apotheosisjs$menu.getRarity(), this.getSlotIndex());
            }
        }
    }
}
