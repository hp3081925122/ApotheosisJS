package com.hp.apotheosisjs.mixin.apotheosis;

import com.hp.apotheosisjs.hook.ApotheosisHooks;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.WorkbenchEventJS;
import com.hp.apotheosisjs.kubejs.wrapper.ApothAffixWrapper;
import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.affix.Affix;
import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.affix.AffixRegistry;
import dev.shadowsoffire.apotheosis.affix.ItemAffixes;
import dev.shadowsoffire.apotheosis.affix.augmenting.AugmentingMenu;
import dev.shadowsoffire.apotheosis.affix.augmenting.AugmentingTableTile;
import dev.shadowsoffire.apotheosis.net.RerollResultPayload;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.placebo.dynreg.DynamicHolder;
import dev.shadowsoffire.placebo.menu.BlockEntityMenu;
import dev.shadowsoffire.placebo.util.EnchantmentUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * 拦截 26.1.2 AugmentingMenu.clickMenuButton：
 * 当存在 ApothEvents.augmentItem 监听器时，支持取消操作、动态改写符印/经验消耗、强化步长、突破上限（最高 2.0）以及强制指定重随词条。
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

    @Shadow(remap = false)
    protected static List<DynamicHolder<Affix>> computeAlternatives(Player player, ItemStack stack, AffixInstance selected) {
        throw new AssertionError();
    }

    @Shadow(remap = false)
    protected static List<Weighted<Affix>> getWeightedAffixes(List<DynamicHolder<Affix>> affixes, GenContext ctx) {
        throw new AssertionError();
    }

    protected AugmentingMenuMixin(MenuType<?> type, int id, Inventory pInv, BlockPos pos) {
        super(type, id, pInv, pos);
    }

    @Inject(method = "clickMenuButton(Lnet/minecraft/world/entity/player/Player;I)Z", at = @At("HEAD"), cancellable = true)
    private void apotheosisjs$interceptAugment(Player clicker, int id, CallbackInfoReturnable<Boolean> cir) {
        if (!ApothEvents.AUGMENT_ITEM.hasListeners() || clicker.level().isClientSide()) {
            return;
        }
        int selected = id >> 1;
        ItemStack mainItem = this.getMainItem();
        if (mainItem.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        List<AffixInstance> affixes = AugmentingMenu.computeItemAffixes(mainItem);
        if (affixes.isEmpty() || selected < 0 || selected >= affixes.size()) {
            cir.setReturnValue(false);
            return;
        }

        int mode = id & 0b1;
        boolean reroll = mode == AugmentingMenu.REROLL_BTN;
        AffixInstance inst = affixes.get(selected);

        WorkbenchEventJS.Augment ev = ApotheosisHooks.fireAugment(clicker, this.level, this.pos, mainItem, inst, reroll);
        if (ev == null) {
            cir.setReturnValue(false);
            return;
        }

        ItemStack sigils = this.getSigils();
        int sigilCost = ev.getSigilCost();
        int levelCost = ev.getLevelCost();

        if (!reroll) {
            if (inst.isLevelIndependent() || inst.level() >= ev.getMaxLevel()) {
                cir.setReturnValue(false);
                return;
            }
            if (!this.player.isCreative()) {
                if (sigils.getCount() < sigilCost || this.player.experienceLevel < levelCost) {
                    cir.setReturnValue(false);
                    return;
                }
                if (sigilCost > 0) {
                    sigils.shrink(sigilCost);
                }
                if (levelCost > 0) {
                    EnchantmentUtils.chargeExperience(clicker, EnchantmentUtils.getTotalExperienceForLevel(levelCost));
                }
            }
            float nextLevel = Math.min(inst.level() + ev.getUpgradeStep(), ev.getMaxLevel());
            AffixHelper.applyAffix(mainItem, inst.withNewLevel(Mth.clamp(nextLevel, 0F, Affix.MAX_LEVEL)));
            this.slots.get(0).set(mainItem);
            clicker.level().playSound(null, this.pos, SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1F, clicker.level().getRandom().nextFloat() * 0.25F + 1F);
            clicker.level().playSound(null, this.pos, SoundEvents.AMETHYST_CLUSTER_STEP, SoundSource.PLAYERS, 0.34F, clicker.level().getRandom().nextFloat() * 0.2F + 0.8F);
            clicker.level().playSound(null, this.pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 0.45F, clicker.level().getRandom().nextFloat() * 0.75F + 0.5F);
            this.broadcastChanges();
            this.tile.setChanged();
            cir.setReturnValue(true);
            return;
        }

        DynamicHolder<Affix> newAffix = null;
        if (ev.getOverrideAffixId() != null && !ev.getOverrideAffixId().isBlank()) {
            DynamicHolder<Affix> forced = AffixRegistry.INSTANCE.holder(ApothAffixWrapper.parseApothId(ev.getOverrideAffixId()));
            if (forced.isBound()) {
                newAffix = forced;
            }
        }
        if (newAffix == null) {
            List<DynamicHolder<Affix>> alternatives = computeAlternatives(clicker, mainItem, inst);
            if (alternatives.isEmpty()) {
                cir.setReturnValue(false);
                return;
            }
            GenContext ctx = GenContext.forPlayer(clicker);
            List<Weighted<Affix>> weighted = getWeightedAffixes(alternatives, ctx);
            newAffix = WeightedRandom.getRandomItem(clicker.getRandom(), weighted, Weighted::weight)
                    .map(Weighted::value)
                    .map(AffixRegistry.INSTANCE::holder)
                    .orElse(null);
            if (newAffix == null) {
                newAffix = alternatives.get(clicker.getRandom().nextInt(alternatives.size()));
            }
        }

        if (!this.player.isCreative()) {
            if (sigils.getCount() < sigilCost || this.player.experienceLevel < levelCost) {
                cir.setReturnValue(false);
                return;
            }
            if (sigilCost > 0) {
                sigils.shrink(sigilCost);
            }
            if (levelCost > 0) {
                EnchantmentUtils.chargeExperience(clicker, EnchantmentUtils.getTotalExperienceForLevel(levelCost));
            }
        }

        ItemAffixes.Builder builder = mainItem.getOrDefault(Apoth.Components.AFFIXES, ItemAffixes.EMPTY).toBuilder();
        builder.remove(inst.affix());
        float newLevel = ev.getOverrideLevel() >= 0F
                ? Mth.clamp(ev.getOverrideLevel(), 0F, Affix.MAX_LEVEL)
                : clicker.getRandom().nextFloat();
        builder.put(newAffix, newLevel);
        AffixHelper.setAffixes(mainItem, builder.build());
        this.slots.get(0).set(mainItem);
        clicker.level().playSound(null, this.pos, SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1F, clicker.level().getRandom().nextFloat() * 0.25F + 1F);
        clicker.level().playSound(null, this.pos, SoundEvents.AMETHYST_CLUSTER_STEP, SoundSource.PLAYERS, 0.34F, clicker.level().getRandom().nextFloat() * 0.2F + 0.8F);
        clicker.level().playSound(null, this.pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 0.45F, clicker.level().getRandom().nextFloat() * 0.75F + 0.5F);
        this.broadcastChanges();
        if (this.player instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayer(sp, new RerollResultPayload(newAffix));
        }
        this.tile.setChanged();
        cir.setReturnValue(true);
    }
}
