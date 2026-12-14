package com.hp.apotheosisjs.kubejs.wrapper;

import com.google.common.collect.ImmutableList;
import dev.shadowsoffire.apotheosis.socket.SocketHelper;
import dev.shadowsoffire.apotheosis.socket.SocketedGems;
import dev.shadowsoffire.apotheosis.socket.gem.Gem;
import dev.shadowsoffire.apotheosis.socket.gem.GemInstance;
import dev.shadowsoffire.apotheosis.socket.gem.GemItem;
import dev.shadowsoffire.apotheosis.socket.gem.GemRegistry;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import dev.shadowsoffire.apotheosis.socket.gem.UnsocketedGem;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 神话宝石与孔位 JS 工具类（绑定名：ApothGem，1.21.1 Purity 纯度体系完整版）：
 * 提供宝石构造、随机宝石、纯度查询、孔位读写、原生镶嵌校验/执行与拔出接口。
 */
public final class ApothGemWrapper {
    private ApothGemWrapper() {
    }

    @Nullable
    public static Purity resolvePurity(@Nullable String purityName) {
        if (purityName == null || purityName.isBlank()) {
            return null;
        }
        String norm = purityName.trim().toLowerCase(Locale.ROOT);
        if (norm.contains(":")) {
            norm = norm.substring(norm.indexOf(':') + 1);
        }
        // 兼容 1.20.1 稀有度名自动映射到 1.21.1 纯度档位
        switch (norm) {
            case "common" -> norm = "cracked";
            case "uncommon" -> norm = "chipped";
            case "rare" -> norm = "flawed";
            case "epic" -> norm = "normal";
            case "mythic" -> norm = "flawless";
            case "ancient" -> norm = "perfect";
            default -> {
            }
        }
        for (Purity p : Purity.values()) {
            if (p.getSerializedName().equalsIgnoreCase(norm) || p.name().equalsIgnoreCase(norm)) {
                return p;
            }
        }
        return null;
    }

    /**
     * 构造指定宝石 ID 与纯度（cracked/chipped/flawed/normal/flawless/perfect）的宝石物品（自动钳制至最低纯度）。
     */
    public static ItemStack createGem(String gemId, String purityName) {
        if (gemId == null || gemId.isBlank()) {
            return ItemStack.EMPTY;
        }
        Gem gem = GemRegistry.INSTANCE.getValue(ApothAffixWrapper.parseApothId(gemId));
        Purity purity = resolvePurity(purityName);
        if (gem == null || purity == null) {
            return ItemStack.EMPTY;
        }
        return gem.toStack(Purity.max(purity, gem.getMinPurity()));
    }

    public static ItemStack createRandomGem(Player player) {
        if (player == null || player.level().isClientSide) {
            return ItemStack.EMPTY;
        }
        return GemRegistry.createRandomGemStack(GenContext.forPlayer(player));
    }

    public static ItemStack createRandomGem(ServerLevel level, float luck, @Nullable String tierName) {
        if (level == null) {
            return ItemStack.EMPTY;
        }
        WorldTier tier = ApothAffixWrapper.resolveWorldTier(tierName);
        if (tier == null) {
            tier = WorldTier.HAVEN;
        }
        return GemRegistry.createRandomGemStack(GenContext.standalone(level.getRandom(), tier, luck, level, BlockPos.ZERO));
    }

    public static ItemStack createRandomGem(ServerLevel level, float luck) {
        return createRandomGem(level, luck, null);
    }

    public static ItemStack createRandomGem(ServerLevel level) {
        return createRandomGem(level, 0F, null);
    }

    @Nullable
    public static String getGemId(ItemStack gemStack) {
        if (gemStack == null || gemStack.isEmpty()) {
            return null;
        }
        DynamicHolder<Gem> holder = GemItem.getGem(gemStack);
        return holder.isBound() ? holder.getId().toString() : null;
    }

    @Nullable
    public static String getGemPurity(ItemStack gemStack) {
        if (gemStack == null || gemStack.isEmpty()) {
            return null;
        }
        UnsocketedGem inst = UnsocketedGem.of(gemStack);
        return inst.isValid() ? inst.purity().getSerializedName() : null;
    }

    /**
     * 1.20.1 兼容别名：返回宝石的 1.21.1 纯度名称。
     */
    @Nullable
    public static String getGemRarity(ItemStack gemStack) {
        return getGemPurity(gemStack);
    }

    public static List<String> getAllPurities() {
        List<String> out = new ArrayList<>();
        for (Purity p : Purity.values()) {
            out.add(p.getSerializedName());
        }
        return out;
    }

    public static boolean isValidGem(ItemStack gemStack) {
        return gemStack != null && !gemStack.isEmpty() && UnsocketedGem.of(gemStack).isValid();
    }

    public static List<String> getAllGems() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : GemRegistry.INSTANCE.getKeys()) {
            out.add(id.toString());
        }
        out.sort(String::compareTo);
        return out;
    }

    public static int getSockets(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0 : SocketHelper.getSockets(stack);
    }

    public static void setSockets(ItemStack stack, int sockets) {
        if (stack != null && !stack.isEmpty()) {
            SocketHelper.setSockets(stack, Math.max(0, sockets));
        }
    }

    public static int addSockets(ItemStack stack, int delta) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        int next = Math.max(0, SocketHelper.getSockets(stack) + delta);
        SocketHelper.setSockets(stack, next);
        return next;
    }

    public static boolean hasEmptySockets(ItemStack stack) {
        return stack != null && !stack.isEmpty() && SocketHelper.hasEmptySockets(stack);
    }

    public static int getFirstEmptySocket(ItemStack stack) {
        return stack == null || stack.isEmpty() ? -1 : SocketHelper.getFirstEmptySocket(stack);
    }

    public static List<ItemStack> getSocketedGems(ItemStack stack) {
        List<ItemStack> out = new ArrayList<>();
        if (stack == null || stack.isEmpty()) {
            return out;
        }
        for (GemInstance inst : SocketHelper.getGems(stack)) {
            if (inst.isValid()) {
                out.add(inst.gemStack().copy());
            }
        }
        return out;
    }

    public static boolean canSocket(ItemStack stack, ItemStack gemStack) {
        if (stack == null || stack.isEmpty() || gemStack == null || gemStack.isEmpty()) {
            return false;
        }
        return SocketHelper.canSocketGemInItem(stack, gemStack);
    }

    public static ItemStack socketGem(ItemStack stack, ItemStack gemStack) {
        if (stack == null || stack.isEmpty() || gemStack == null || gemStack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return SocketHelper.socketGemInItem(stack, gemStack);
    }

    public static ItemStack removeGem(ItemStack stack, int slotIndex) {
        if (stack == null || stack.isEmpty() || slotIndex < 0) {
            return ItemStack.EMPTY;
        }
        SocketedGems current = SocketHelper.getGems(stack);
        if (slotIndex >= current.size()) {
            return ItemStack.EMPTY;
        }
        GemInstance target = current.get(slotIndex);
        if (!target.isValid()) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = target.gemStack().copy();
        List<GemInstance> list = new ArrayList<>(current.gems());
        list.set(slotIndex, GemInstance.EMPTY);
        SocketHelper.setGems(stack, new SocketedGems(ImmutableList.copyOf(list)));
        return removed;
    }

    public static List<ItemStack> clearGems(ItemStack stack) {
        List<ItemStack> removed = getSocketedGems(stack);
        if (stack != null && !stack.isEmpty()) {
            SocketHelper.setGems(stack, SocketedGems.EMPTY);
        }
        return removed;
    }
}
