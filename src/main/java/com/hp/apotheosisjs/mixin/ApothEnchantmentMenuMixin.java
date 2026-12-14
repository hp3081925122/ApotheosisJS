package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.hook.ApothMixinHooks;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import dev.shadowsoffire.apotheosis.Apotheosis;
import dev.shadowsoffire.apotheosis.ench.table.ApothEnchantmentMenu;
import dev.shadowsoffire.apotheosis.ench.table.StatsMessage;
import dev.shadowsoffire.placebo.network.PacketDistro;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截附魔台面板属性统计，允许 KubeJS 按玩家、坐标、维度或待附魔物品动态修正 6 项面板属性与附魔黑名单。
 */
@Mixin(value = ApothEnchantmentMenu.class, remap = false)
public abstract class ApothEnchantmentMenuMixin extends EnchantmentMenu {
    @Shadow
    protected ApothEnchantmentMenu.TableStats stats;

    @Shadow
    @Final
    protected Player player;

    protected ApothEnchantmentMenuMixin(int id, Inventory inv, ContainerLevelAccess access) {
        super(id, inv, access);
    }

    @Inject(method = "gatherStats()V", at = @At("TAIL"))
    private void apotheosisjs$modifyTableStats(CallbackInfo ci) {
        if (!ApothEvents.ENCHANTING_TABLE_STATS.hasListeners()) {
            return;
        }
        ((EnchantmentMenuAccessor) this).apotheosisjs$getAccess().execute((world, pos) -> {
            if (world.isClientSide) {
                return;
            }
            ApothEnchantmentMenu.TableStats updated = ApothMixinHooks.fireTableStats(
                    this.player, world, pos, this.getSlot(0).getItem(), this.stats
            );
            if (!updated.equals(this.stats)) {
                this.stats = updated;
                PacketDistro.sendTo(Apotheosis.CHANNEL, new StatsMessage(this.stats), this.player);
            }
        });
    }
}
