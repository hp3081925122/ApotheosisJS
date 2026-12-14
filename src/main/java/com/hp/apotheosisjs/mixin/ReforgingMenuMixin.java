package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.hook.ApothMixinHooks;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.WorkbenchEventJS;
import dev.shadowsoffire.apotheosis.adventure.affix.reforging.ReforgingMenu;
import dev.shadowsoffire.apotheosis.adventure.affix.reforging.ReforgingTableTile;
import dev.shadowsoffire.apotheosis.adventure.loot.LootController;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.placebo.menu.BlockEntityMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截重铸台消耗计算与候选产物生成：
 * 在服务端触发 reforgeCost（改消耗）、canReforge（资格校验）与 reforgePreview（改预览产物）。
 */
@Mixin(value = ReforgingMenu.class, remap = false)
public abstract class ReforgingMenuMixin extends BlockEntityMenu<ReforgingTableTile> {
    @Shadow
    @Final
    protected Player player;

    @Shadow
    @Final
    protected int[] costs;

    @Shadow
    public abstract LootRarity getRarity();

    @Unique
    private int apotheosisjs$currentSlotIndex = 0;

    protected ReforgingMenuMixin(MenuType<?> type, int id, Inventory pInv, BlockPos pos) {
        super(type, id, pInv, pos);
    }

    @Inject(method = "slotsChanged(Lnet/minecraft/world/Container;)V", at = @At("HEAD"), remap = true)
    private void apotheosisjs$resetSlotCounter(Container container, CallbackInfo ci) {
        this.apotheosisjs$currentSlotIndex = 0;
    }

    @Inject(
            method = "slotsChanged(Lnet/minecraft/world/Container;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apotheosis/adventure/affix/reforging/ReforgingMenu;getSlot(I)Lnet/minecraft/world/inventory/Slot;",
                    ordinal = 0,
                    remap = true
            ),
            remap = true
    )
    private void apotheosisjs$hookReforgeCost(Container container, CallbackInfo ci) {
        if (this.level.isClientSide || !ApothEvents.REFORGE_COST.hasListeners()) {
            return;
        }
        LootRarity rarity = this.getRarity();
        if (rarity == null) {
            return;
        }
        ItemStack input = this.getSlot(0).getItem();
        WorkbenchEventJS.ReforgeCost ev = ApothMixinHooks.fireReforgeCost(
                this.player, this.level, this.pos, input, rarity, this.costs[0], this.costs[1], this.costs[2]
        );
        if (ev != null) {
            this.costs[0] = ev.getSigilCost();
            this.costs[1] = ev.getMaterialCost();
            this.costs[2] = ev.getLevelCost();
        }
    }

    @Redirect(
            method = "slotsChanged(Lnet/minecraft/world/Container;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apotheosis/adventure/loot/LootController;createLootItem(Lnet/minecraft/world/item/ItemStack;Ldev/shadowsoffire/apotheosis/adventure/loot/LootRarity;Lnet/minecraft/util/RandomSource;)Lnet/minecraft/world/item/ItemStack;",
                    remap = false
            ),
            remap = true
    )
    private ItemStack apotheosisjs$hookPreview(ItemStack copyInput, LootRarity rarity, RandomSource rand) {
        int slotIdx = this.apotheosisjs$currentSlotIndex++;
        if (!this.level.isClientSide) {
            if (!ApothMixinHooks.fireCanReforge(this.player, this.level, this.pos, copyInput, rarity, slotIdx)) {
                return ItemStack.EMPTY;
            }
        }
        ItemStack generated = LootController.createLootItem(copyInput, rarity, rand);
        if (!this.level.isClientSide) {
            return ApothMixinHooks.fireReforgePreview(this.player, this.level, this.pos, copyInput, rarity, slotIdx, generated);
        }
        return generated;
    }
}
