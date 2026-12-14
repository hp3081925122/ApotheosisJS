package com.hp.apotheosisjs.mixin.apotheosis;

import com.hp.apotheosisjs.hook.ApotheosisHooks;
import com.hp.apotheosisjs.kubejs.event.WorkbenchEventJS;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingMenu;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingTableTile;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.placebo.cap.InternalItemHandler;
import dev.shadowsoffire.placebo.menu.BlockEntityMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截 26.1.2 ReforgingMenu.slotsChanged：
 * 支持动态修改重铸消耗（ApothEvents.reforgeCost）、重铸资格（canReforge）与候选产物预览（reforgePreview），
 * 适配 26.1.2 NeoForge Transfer API（InternalItemHandler.set）。
 */
@Mixin(value = ReforgingMenu.class)
public abstract class ReforgingMenuMixin extends BlockEntityMenu<ReforgingTableTile> {

    @Shadow(remap = false)
    @Final
    protected Player player;

    @Shadow(remap = false)
    @Final
    protected int[] costs;

    @Shadow(remap = false)
    @Nullable
    public abstract LootRarity getRarity();

    protected ReforgingMenuMixin(MenuType<?> type, int id, Inventory pInv, BlockPos pos) {
        super(type, id, pInv, pos);
    }

    @Inject(
            method = "slotsChanged(Lnet/minecraft/world/Container;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apotheosis/affix/reforging/ReforgingMenu;getSlot(I)Lnet/minecraft/world/inventory/Slot;",
                    ordinal = 0
            )
    )
    private void apotheosisjs$modifyReforgeCosts(Container container, CallbackInfo ci) {
        if (this.level.isClientSide()) {
            return;
        }
        LootRarity rarity = this.getRarity();
        if (rarity == null) {
            return;
        }
        ItemStack input = this.getSlot(0).getItem();
        WorkbenchEventJS.ReforgeCost costEv = ApotheosisHooks.fireReforgeCost(
                this.player, this.level, this.pos, input, rarity, this.costs[0], this.costs[1], this.costs[2]
        );
        if (costEv != null) {
            this.costs[0] = costEv.getSigilCost();
            this.costs[1] = costEv.getMaterialCost();
            this.costs[2] = costEv.getLevelCost();
        }
    }

    @Redirect(
            method = "slotsChanged(Lnet/minecraft/world/Container;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/placebo/cap/InternalItemHandler;set(ILnet/neoforged/neoforge/transfer/resource/Resource;I)V"
            )
    )
    private void apotheosisjs$interceptReforgePreview(InternalItemHandler choicesInv, int slot, Resource resource, int amount) {
        if (!this.level.isClientSide() && resource instanceof ItemResource itemRes && amount > 0 && !itemRes.isEmpty()) {
            LootRarity rarity = this.getRarity();
            ItemStack input = this.getSlot(0).getItem();
            if (rarity != null && !input.isEmpty()) {
                if (!ApotheosisHooks.fireCanReforge(this.player, this.level, this.pos, input, rarity, slot)) {
                    choicesInv.set(slot, ItemResource.EMPTY, 0);
                    return;
                }
                ItemStack output = ApotheosisHooks.fireReforgePreview(
                        this.player, this.level, this.pos, input, rarity, slot, itemRes.toStack(amount)
                );
                if (output == null || output.isEmpty()) {
                    choicesInv.set(slot, ItemResource.EMPTY, 0);
                } else {
                    choicesInv.set(slot, ItemResource.of(output), output.getCount());
                }
                return;
            }
        }
        if (resource instanceof ItemResource ir) {
            choicesInv.set(slot, ir, amount);
        } else {
            choicesInv.set(slot, ItemResource.EMPTY, 0);
        }
    }
}
