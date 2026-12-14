package com.hp.apotheosisjs.mixin.apotheosis;

import com.hp.apotheosisjs.hook.ApotheosisHooks;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingMenu;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截 1.21.1 ReforgingResultSlot.mayPickup 与 onTake，驱动 ApothEvents.canReforge 与 reforgeComplete。
 */
@Mixin(value = ReforgingMenu.ReforgingResultSlot.class)
public abstract class ReforgingResultSlotMixin extends SlotItemHandler {

    @Unique
    private ReforgingMenu apotheosisjs$outer;

    public ReforgingResultSlotMixin(IItemHandler itemHandler, int index, int xPosition, int yPosition) {
        super(itemHandler, index, xPosition, yPosition);
    }

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void apotheosisjs$captureOuter(ReforgingMenu outer, IItemHandler itemHandler, int index, int xPosition, int yPosition, CallbackInfo ci) {
        this.apotheosisjs$outer = outer;
    }

    @Inject(method = "mayPickup(Lnet/minecraft/world/entity/player/Player;)Z", at = @At("RETURN"), cancellable = true)
    private void apotheosisjs$checkCanReforge(Player playerIn, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || playerIn.level().isClientSide || this.apotheosisjs$outer == null) {
            return;
        }
        ItemStack input = this.apotheosisjs$outer.getSlot(0).getItem();
        LootRarity rarity = this.apotheosisjs$outer.getRarity();
        if (rarity == null || input.isEmpty()) {
            return;
        }
        if (!ApotheosisHooks.fireCanReforge(playerIn, playerIn.level(), playerIn.blockPosition(), input, rarity, this.getSlotIndex())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "onTake(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"))
    private void apotheosisjs$captureInputBeforeTake(Player player, ItemStack stack, CallbackInfo ci) {
        if (!player.level().isClientSide && this.apotheosisjs$outer != null) {
            ApotheosisHooks.setReforgeTakenInput(this.apotheosisjs$outer.getSlot(0).getItem().copy());
        }
    }

    @Inject(method = "onTake(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V", at = @At("TAIL"))
    private void apotheosisjs$fireReforgeComplete(Player player, ItemStack stack, CallbackInfo ci) {
        if (player.level().isClientSide || this.apotheosisjs$outer == null) {
            return;
        }
        ItemStack original = ApotheosisHooks.consumeReforgeTakenInput();
        if (original == null) {
            original = ItemStack.EMPTY;
        }
        ApotheosisHooks.fireReforgeComplete(
                player, player.level(), player.blockPosition(), original, stack, this.apotheosisjs$outer.getRarity(), this.getSlotIndex()
        );
    }
}
