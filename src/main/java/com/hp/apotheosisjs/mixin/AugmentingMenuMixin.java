package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.hook.ApothMixinHooks;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.WorkbenchEventJS;
import com.hp.apotheosisjs.kubejs.wrapper.ApothAffixWrapper;
import dev.shadowsoffire.apotheosis.Apotheosis;
import dev.shadowsoffire.apotheosis.adventure.affix.Affix;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixRegistry;
import dev.shadowsoffire.apotheosis.adventure.affix.augmenting.AugmentingMenu;
import dev.shadowsoffire.apotheosis.adventure.affix.augmenting.AugmentingTableTile;
import dev.shadowsoffire.apotheosis.adventure.affix.augmenting.RerollResultMessage;
import dev.shadowsoffire.apotheosis.adventure.loot.LootController;
import dev.shadowsoffire.placebo.menu.BlockEntityMenu;
import dev.shadowsoffire.placebo.network.PacketDistro;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 拦截强化台的词条升级与词条重随操作：
 * 仅当监听了 ApothEvents.augmentItem 时接管执行，支持取消、改符印消耗、改升级步长、突破等级上限及指定重随结果。
 */
@Mixin(value = AugmentingMenu.class)
public abstract class AugmentingMenuMixin extends BlockEntityMenu<AugmentingTableTile> {
    @Shadow(remap = false)
    @Final
    protected Player player;

    @Shadow(remap = false)
    public abstract ItemStack getMainItem();

    @Shadow(remap = false)
    public abstract ItemStack getSigils();

    protected AugmentingMenuMixin(MenuType<?> type, int id, Inventory pInv, BlockPos pos) {
        super(type, id, pInv, pos);
    }

    @Inject(method = "clickMenuButton(Lnet/minecraft/world/entity/player/Player;I)Z", at = @At("HEAD"), cancellable = true)
    private void apotheosisjs$interceptAugment(Player clicker, int id, CallbackInfoReturnable<Boolean> cir) {
        if (this.level.isClientSide || !ApothEvents.AUGMENT_ITEM.hasListeners()) {
            return;
        }
        ItemStack mainItem = this.getMainItem();
        if (mainItem.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        int selected = id >> 1;
        List<AffixInstance> affixes = AugmentingMenu.computeItemAffixes(mainItem);
        if (affixes.isEmpty() || selected < 0 || selected >= affixes.size()) {
            cir.setReturnValue(false);
            return;
        }
        AffixInstance inst = affixes.get(selected);
        boolean isReroll = (id & 0b1) == AugmentingMenu.REROLL;
        WorkbenchEventJS.Augment ev = ApothMixinHooks.fireAugment(clicker, this.level, this.pos, mainItem, inst, isReroll);
        if (ev == null) {
            cir.setReturnValue(false);
            return;
        }

        ItemStack sigils = this.getSigils();
        int cost = ev.getSigilCost();

        if (!isReroll) {
            // 升级模式：允许脚本动态抬高 maxLevel 突破原版 1.0 上限，并自定义步长
            if (inst.level() >= ev.getMaxLevel()) {
                cir.setReturnValue(false);
                return;
            }
            if (!this.player.isCreative()) {
                if (sigils.getCount() < cost) {
                    cir.setReturnValue(false);
                    return;
                }
                if (cost > 0) {
                    sigils.shrink(cost);
                }
            }
            float nextLevel = Math.min(ev.getMaxLevel(), inst.level() + ev.getUpgradeStep());
            AffixInstance upgraded = nextLevel <= 1.0F
                    ? inst.withNewLevel(nextLevel)
                    : new AffixInstance(inst.affix(), mainItem, inst.rarity(), nextLevel);
            AffixHelper.applyAffix(mainItem, upgraded);
            this.slots.get(0).set(mainItem);
            playAugmentSounds(clicker);
            cir.setReturnValue(true);
            return;
        }

        // 重随模式：支持脚本指定目标词条与等级，未指定则走原版候选池随机
        DynamicHolder<? extends Affix> newAffix = null;
        if (ev.getOverrideAffixId() != null && !ev.getOverrideAffixId().isBlank()) {
            DynamicHolder<Affix> candidate = AffixRegistry.INSTANCE.holder(ApothAffixWrapper.parseApothId(ev.getOverrideAffixId().trim()));
            if (candidate.isBound()) {
                newAffix = candidate;
            }
        }
        if (newAffix == null) {
            List<DynamicHolder<? extends Affix>> alternatives = LootController.getAvailableAffixes(
                    mainItem,
                    inst.rarity().get(),
                    affixes.stream().map(AffixInstance::affix).collect(Collectors.toSet()),
                    inst.affix().get().getType()
            );
            if (alternatives.isEmpty()) {
                cir.setReturnValue(false);
                return;
            }
            newAffix = alternatives.get(clicker.getRandom().nextInt(alternatives.size()));
        }
        if (!this.player.isCreative()) {
            if (sigils.getCount() < cost) {
                cir.setReturnValue(false);
                return;
            }
            if (cost > 0) {
                sigils.shrink(cost);
            }
        }

        Map<DynamicHolder<? extends Affix>, AffixInstance> newAffixes = new HashMap<>(AffixHelper.getAffixes(mainItem));
        newAffixes.remove(inst.affix());
        float newLvl = ev.getOverrideLevel() >= 0F ? ev.getOverrideLevel() : clicker.getRandom().nextFloat();
        newAffixes.put(newAffix, new AffixInstance(newAffix, mainItem, inst.rarity(), newLvl));
        AffixHelper.setAffixes(mainItem, newAffixes);
        this.slots.get(0).set(mainItem);
        playAugmentSounds(clicker);
        this.broadcastChanges();
        PacketDistro.sendTo(Apotheosis.CHANNEL, new RerollResultMessage(newAffix), this.player);
        cir.setReturnValue(true);
    }

    private void playAugmentSounds(Player clicker) {
        clicker.level().playSound(null, this.pos, SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1F, clicker.level().random.nextFloat() * 0.25F + 1F);
        clicker.level().playSound(null, this.pos, SoundEvents.AMETHYST_CLUSTER_STEP, SoundSource.PLAYERS, 0.34F, clicker.level().random.nextFloat() * 0.2F + 0.8F);
        clicker.level().playSound(null, this.pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 0.45F, clicker.level().random.nextFloat() * 0.75F + 0.5F);
    }
}
