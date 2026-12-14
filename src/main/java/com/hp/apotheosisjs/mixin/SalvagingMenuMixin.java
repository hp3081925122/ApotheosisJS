package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.hook.ApothMixinHooks;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import dev.shadowsoffire.apotheosis.adventure.affix.salvaging.SalvagingMenu;
import dev.shadowsoffire.apotheosis.adventure.affix.salvaging.SalvagingTableTile;
import dev.shadowsoffire.placebo.menu.BlockEntityMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * 拦截拆解台批量拆解逻辑：仅当脚本注册了 ApothEvents.salvageItem 时介入，支持保护指定物品或修改拆解产出。
 */
@Mixin(value = SalvagingMenu.class, remap = false)
public abstract class SalvagingMenuMixin extends BlockEntityMenu<SalvagingTableTile> {
    @Shadow
    @Final
    protected Player player;

    @Shadow
    protected abstract void giveItem(Player player, ItemStack stack);

    protected SalvagingMenuMixin(MenuType<?> type, int id, Inventory pInv, BlockPos pos) {
        super(type, id, pInv, pos);
    }

    @Inject(method = "salvageAll()V", at = @At("HEAD"), cancellable = true)
    private void apotheosisjs$interceptSalvageAll(CallbackInfo ci) {
        if (this.level.isClientSide || !ApothEvents.SALVAGE_ITEM.hasListeners()) {
            return;
        }
        for (int inSlot = 0; inSlot < 12; inSlot++) {
            Slot s = this.getSlot(inSlot);
            ItemStack stack = s.getItem();
            if (stack.isEmpty()) {
                continue;
            }
            List<ItemStack> outputs = new ArrayList<>(SalvagingMenu.salvageItem(this.level, stack));
            if (!ApothMixinHooks.fireSalvage(this.player, this.level, this.pos, stack, outputs)) {
                continue;
            }
            s.set(ItemStack.EMPTY);
            for (ItemStack out : outputs) {
                if (out == null || out.isEmpty()) {
                    continue;
                }
                ItemStack remaining = out;
                for (int outSlot = 0; outSlot < 6; outSlot++) {
                    if (remaining.isEmpty()) {
                        break;
                    }
                    remaining = ((SalvagingTableTileAccessor) this.tile).apotheosisjs$getOutput().insertItem(outSlot, remaining, false);
                }
                if (!remaining.isEmpty()) {
                    this.giveItem(this.player, remaining);
                }
            }
        }
        ci.cancel();
    }
}
