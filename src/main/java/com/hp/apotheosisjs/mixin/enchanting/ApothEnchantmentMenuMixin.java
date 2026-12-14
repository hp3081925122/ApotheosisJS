package com.hp.apotheosisjs.mixin.enchanting;

import com.hp.apotheosisjs.hook.EnchantingHooks;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import dev.shadowsoffire.apothic_enchanting.payloads.StatsPayload;
import dev.shadowsoffire.apothic_enchanting.table.ApothEnchantmentMenu;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截 1.21.1 ApothEnchantmentMenu.gatherStats，在面板统计完毕后派发 ApothEvents.enchantingTableStats 并同步最新 StatsPayload。
 */
@Mixin(value = ApothEnchantmentMenu.class, remap = false)
public abstract class ApothEnchantmentMenuMixin {

    @Shadow
    protected EnchantmentTableStats stats;

    @Shadow
    @Final
    protected Player player;

    @Inject(method = "gatherStats()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void apotheosisjs$interceptGatherStats(CallbackInfo ci) {
        if (!ApothEvents.ENCHANTING_TABLE_STATS.hasListeners()) {
            return;
        }
        EnchantmentMenuAccessor accessor = (EnchantmentMenuAccessor) this;
        ContainerLevelAccess access = accessor.apotheosisjs$getAccess();
        ItemStack toEnchant = accessor.apotheosisjs$getEnchantSlots().getItem(0);

        access.evaluate((world, pos) -> {
            EnchantmentTableStats base = EnchantmentTableStats.gatherStats(world, pos);
            this.stats = EnchantingHooks.fireTableStats(this.player, world, pos, toEnchant, base);
            if (this.player instanceof ServerPlayer sp) {
                PacketDistributor.sendToPlayer(sp, new StatsPayload(this.stats));
            }
            return this;
        });
        ci.cancel();
    }
}
