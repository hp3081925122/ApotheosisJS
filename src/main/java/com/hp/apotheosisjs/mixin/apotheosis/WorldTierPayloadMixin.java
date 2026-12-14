package com.hp.apotheosisjs.mixin.apotheosis;

import com.hp.apotheosisjs.hook.ApotheosisHooks;
import dev.shadowsoffire.apotheosis.net.WorldTierPayload;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 拦截玩家主动切换世界等级的 WorldTierPayload，触发 ApothEvents.worldTierChange 允许取消或重定向目标等级。
 */
@Mixin(value = WorldTierPayload.Provider.class, remap = false)
public class WorldTierPayloadMixin {

    @Redirect(
            method = "handle(Ldev/shadowsoffire/apotheosis/net/WorldTierPayload;Lnet/neoforged/neoforge/network/handling/IPayloadContext;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apotheosis/tiers/WorldTier;setTier(Lnet/minecraft/world/entity/player/Player;Ldev/shadowsoffire/apotheosis/tiers/WorldTier;)V"
            ),
            remap = false
    )
    private void apotheosisjs$interceptWorldTierChange(Player player, WorldTier targetTier, WorldTierPayload msg, IPayloadContext ctx) {
        if (ctx.flow() == PacketFlow.SERVERBOUND && player instanceof ServerPlayer sp) {
            WorldTier currentTier = WorldTier.getTier(sp);
            WorldTier resolved = ApotheosisHooks.fireWorldTierChange(sp, currentTier, targetTier);
            if (resolved == null) {
                // 取消切换时回同步当前世界等级，防止客户端界面状态不同步
                PacketDistributor.sendToPlayer(sp, new WorldTierPayload(currentTier));
                return;
            }
            WorldTier.setTier(sp, resolved);
            return;
        }
        WorldTier.setTier(player, targetTier);
    }
}
