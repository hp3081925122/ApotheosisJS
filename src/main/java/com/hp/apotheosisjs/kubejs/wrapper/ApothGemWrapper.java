package com.hp.apotheosisjs.kubejs.wrapper;

import com.google.common.collect.ImmutableList;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.adventure.event.ItemSocketingEvent;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.apotheosis.adventure.socket.SocketHelper;
import dev.shadowsoffire.apotheosis.adventure.socket.SocketedGems;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.Gem;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.GemInstance;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.GemItem;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.GemRegistry;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 神话宝石与孔位 JS 工具类（绑定名：ApothGem）：
 * 提供宝石物品构造、孔位读写、镶嵌校验、程序化镶嵌与拔出接口。
 */
public final class ApothGemWrapper {
    private ApothGemWrapper() {
    }

    /**
     * 构造指定宝石 ID 与稀有度的宝石物品（稀有度会自动钳制到该宝石允许区间）。
     */
    public static ItemStack createGem(String gemId, String rarityId) {
        if (gemId == null || gemId.isBlank()) {
            return ItemStack.EMPTY;
        }
        Gem gem = GemRegistry.INSTANCE.getValue(ApothAffixWrapper.parseApothId(gemId.trim()));
        LootRarity rarity = ApothAffixWrapper.resolveRarity(rarityId);
        if (gem == null || rarity == null) {
            return ItemStack.EMPTY;
        }
        return GemRegistry.createGemStack(gem, gem.clamp(rarity));
    }

    /**
     * 在指定服务端世界按幸运值随机生成一颗宝石。
     */
    public static ItemStack createRandomGem(ServerLevel level, float luck) {
        if (level == null) {
            return ItemStack.EMPTY;
        }
        return GemRegistry.createRandomGemStack(level.getRandom(), level, luck);
    }

    public static ItemStack createRandomGem(ServerLevel level) {
        return createRandomGem(level, 0F);
    }

    /**
     * 读取宝石物品对应的宝石 ID（非有效宝石返回 null）。
     */
    @Nullable
    public static String getGemId(ItemStack gemStack) {
        if (gemStack == null || gemStack.isEmpty()) {
            return null;
        }
        DynamicHolder<Gem> holder = GemItem.getGem(gemStack);
        return holder.isBound() ? holder.getId().toString() : null;
    }

    /**
     * 读取宝石物品的稀有度 ID（非有效宝石返回 null）。
     */
    @Nullable
    public static String getGemRarity(ItemStack gemStack) {
        if (gemStack == null || gemStack.isEmpty()) {
            return null;
        }
        DynamicHolder<LootRarity> holder = AffixHelper.getRarity(gemStack);
        return holder.isBound() ? holder.getId().toString() : null;
    }

    /**
     * 判断给定物品是否为有效未镶嵌宝石。
     */
    public static boolean isValidGem(ItemStack gemStack) {
        return gemStack != null && !gemStack.isEmpty() && GemInstance.unsocketed(gemStack).isValidUnsocketed();
    }

    /**
     * 列出全部已注册的宝石 ID。
     */
    public static List<String> getAllGems() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : GemRegistry.INSTANCE.getKeys()) {
            out.add(id.toString());
        }
        out.sort(String::compareTo);
        return out;
    }

    /**
     * 读写物品的宝石孔位数量。
     */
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

    /**
     * 返回物品当前已镶嵌的有效宝石 ItemStack 列表（副本）。
     */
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

    /**
     * 检测指定宝石能否镶嵌到给定物品中（包含原生唯一性检查与 ItemSocketingEvent.CanSocket）。
     */
    public static boolean canSocket(ItemStack stack, ItemStack gemStack) {
        if (stack == null || stack.isEmpty() || gemStack == null || gemStack.isEmpty()) {
            return false;
        }
        if (!SocketHelper.hasEmptySockets(stack)) {
            return false;
        }
        GemInstance inst = GemInstance.socketed(stack, gemStack);
        if (!inst.isValid()) {
            return false;
        }
        if (inst.gem().get().isUnique()) {
            for (GemInstance existing : SocketHelper.getGems(stack)) {
                if (existing.isValid() && existing.gem().equals(inst.gem())) {
                    return false;
                }
            }
        }
        ItemSocketingEvent.CanSocket canEvent = new ItemSocketingEvent.CanSocket(stack, gemStack);
        MinecraftForge.EVENT_BUS.post(canEvent);
        return canEvent.getResult() != Event.Result.DENY;
    }

    /**
     * 将一颗宝石镶嵌到物品的第一个空孔中，返回镶嵌后的新 ItemStack（失败时返回空栈）。
     */
    public static ItemStack socketGem(ItemStack stack, ItemStack gemStack) {
        if (!canSocket(stack, gemStack)) {
            return ItemStack.EMPTY;
        }
        ItemStack out = stack.copy();
        out.setCount(1);
        ItemStack gemCopy = gemStack.copy();
        gemCopy.setCount(1);
        SocketedGems current = SocketHelper.getGems(out);
        List<GemInstance> list = new ArrayList<>(current.gems());
        int idx = SocketHelper.getFirstEmptySocket(out);
        if (idx < 0 || idx >= list.size()) {
            return ItemStack.EMPTY;
        }
        list.set(idx, GemInstance.socketed(out, gemCopy));
        SocketHelper.setGems(out, new SocketedGems(ImmutableList.copyOf(list)));
        ItemSocketingEvent.ModifyResult modEvent = new ItemSocketingEvent.ModifyResult(stack, gemStack, out);
        MinecraftForge.EVENT_BUS.post(modEvent);
        return modEvent.getOutput();
    }

    /**
     * 从指定槽位拔出一颗宝石，返回被拔出的宝石 ItemStack（槽位无效或为空返回 ItemStack.EMPTY）。
     */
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

    /**
     * 清空物品上所有已镶嵌的宝石并返回被取出的宝石列表。
     */
    public static List<ItemStack> clearGems(ItemStack stack) {
        List<ItemStack> removed = getSocketedGems(stack);
        if (stack != null && !stack.isEmpty()) {
            SocketHelper.setGems(stack, SocketedGems.EMPTY);
        }
        return removed;
    }
}
