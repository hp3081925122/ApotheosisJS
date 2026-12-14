package com.hp.apotheosisjs.mixin.apotheosis;

import com.hp.apotheosisjs.hook.ApotheosisHooks;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import dev.shadowsoffire.apotheosis.affix.salvaging.SalvagingMenu;
import dev.shadowsoffire.apotheosis.affix.salvaging.SalvagingTableTile;
import dev.shadowsoffire.placebo.cap.InternalItemHandler;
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
 * 拦截 1.21.1 SalvagingMenu.salvageAll：
 * 逐件触发 ApothEvents.salvageItem，允许脚本保护特定物品不被拆解或动态增删产出物。
 */
@Mixin(value = SalvagingMenu.class)
public abstract class SalvagingMenuMixin extends BlockEntityMenu<SalvagingTableTile> {

    @Shadow(remap = false)
    @Final
    protected Player player;

    @Shadow(remap = false)
    protected abstract void giveItem(Player player, ItemStack stack);

    protected SalvagingMenuMixin(MenuType<?> type, int id, Inventory pInv, BlockPos pos) {
        super(type, id, pInv, pos);
    }

    @Inject(method = "salvageAll()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void apotheosisjs$interceptSalvageAll(CallbackInfo ci) {
        if (!ApothEvents.SALVAGE_ITEM.hasListeners() || this.level.isClientSide) {
            return;
        }
        InternalItemHandler outputInv = ((SalvagingTableTileAccessor) this.tile).apotheosisjs$getOutput();
        for (int inSlot = 0; inSlot < 12; inSlot++) {
            Slot s = this.getSlot(inSlot);
            ItemStack stack = s.getItem();
            if (stack.isEmpty()) {
                continue;
            }
            List<ItemStack> outputs = new ArrayList<>(SalvagingMenu.getSalvageResults(this.level, stack));
            if (!ApotheosisHooks.fireSalvage(this.player, this.level, this.pos, stack, outputs)) {
                continue;
            }
            s.set(ItemStack.EMPTY);
            for (ItemStack out : outputs) {
                if (out == null || out.isEmpty()) {
                    continue;
                }
                for (int outSlot = 0; outSlot < 6; outSlot++) {
                    if (out.isEmpty()) {
                        break;
                    }
                    out = outputInv.insertItem(outSlot, out, false);
                }
                if (!out.isEmpty()) {
                    this.giveItem(this.player, out);
                }
            }
        }
        ci.cancel();
    }
}
