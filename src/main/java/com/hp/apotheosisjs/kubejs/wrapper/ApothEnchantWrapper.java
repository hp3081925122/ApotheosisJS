package com.hp.apotheosisjs.kubejs.wrapper;

import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.ench.EnchModule;
import dev.shadowsoffire.apotheosis.ench.EnchantmentInfo;
import dev.shadowsoffire.apotheosis.ench.library.EnchLibraryTile;
import dev.shadowsoffire.apotheosis.ench.table.ApothEnchantmentMenu;
import dev.shadowsoffire.apotheosis.ench.table.EnchantingStatRegistry;
import dev.shadowsoffire.apotheosis.potion.PotionCharmItem;
import dev.shadowsoffire.placebo.recipe.VanillaPacketDispatcher;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 神话附魔、附魔库与药水护符 JS 工具类（绑定名：ApothEnchant）：
 * 提供附魔台面板属性计算、玩家附魔种子重随、附魔库点数读写与药水护符构造接口。
 */
public final class ApothEnchantWrapper {
    private ApothEnchantWrapper() {
    }

    /**
     * 统计指定坐标附魔台当前周围方块的综合面板属性。
     */
    public static Map<String, Object> gatherTableStats(Level level, BlockPos pos, int itemEnchantability) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (level == null || pos == null) {
            return map;
        }
        ApothEnchantmentMenu.TableStats stats = ApothEnchantmentMenu.gatherStats(level, pos, itemEnchantability);
        map.put("eterna", stats.eterna());
        map.put("quanta", stats.quanta());
        map.put("arcana", stats.arcana());
        map.put("rectification", stats.rectification());
        map.put("clues", stats.clues());
        map.put("treasure", stats.treasure());
        List<String> blacklist = new ArrayList<>();
        for (Enchantment ench : stats.blacklist()) {
            ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(ench);
            if (id != null) {
                blacklist.add(id.toString());
            }
        }
        map.put("blacklist", blacklist);
        return map;
    }

    public static Map<String, Object> gatherTableStats(Level level, BlockPos pos) {
        return gatherTableStats(level, pos, 0);
    }

    /**
     * 读取单个方块在当前世界位置提供的附魔台属性。
     */
    public static Map<String, Object> getBlockStats(Level level, BlockPos pos) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (level == null || pos == null) {
            return map;
        }
        BlockState state = level.getBlockState(pos);
        map.put("eterna", EnchantingStatRegistry.getEterna(state, level, pos));
        map.put("maxEterna", EnchantingStatRegistry.getMaxEterna(state, level, pos));
        map.put("quanta", EnchantingStatRegistry.getQuanta(state, level, pos));
        map.put("arcana", EnchantingStatRegistry.getArcana(state, level, pos));
        map.put("rectification", EnchantingStatRegistry.getQuantaRectification(state, level, pos));
        map.put("clues", EnchantingStatRegistry.getBonusClues(state, level, pos));
        return map;
    }

    /**
     * 读取指定附魔在神话附魔体系中的 EnchantmentInfo 详情。
     */
    public static Map<String, Object> getEnchantmentInfo(String enchantmentId) {
        Map<String, Object> out = new LinkedHashMap<>();
        Enchantment ench = resolveEnchantment(enchantmentId);
        if (ench == null) {
            return out;
        }
        EnchantmentInfo info = EnchModule.getEnchInfo(ench);
        out.put("maxLevel", info.getMaxLevel());
        out.put("maxLootLevel", info.getMaxLootLevel());
        out.put("treasure", info.isTreasure());
        out.put("discoverable", info.isDiscoverable());
        out.put("lootable", info.isLootable());
        out.put("tradeable", info.isTradeable());
        return out;
    }

    /**
     * 重随玩家当前的附魔台种子（可用于脚本自定义刷新附魔词条机制）。
     */
    public static int rerollPlayerSeed(Player player) {
        if (player == null) {
            return 0;
        }
        player.onEnchantmentPerformed(ItemStack.EMPTY, 0);
        return player.getEnchantmentSeed();
    }

    /**
     * 获取附魔库中指定附魔的存储点数（非附魔库返回 0）。
     */
    public static int getLibraryPoints(Level level, BlockPos pos, String enchantmentId) {
        EnchLibraryTile tile = getLibrary(level, pos);
        Enchantment ench = resolveEnchantment(enchantmentId);
        if (tile == null || ench == null) {
            return 0;
        }
        return tile.getPointsMap().getInt(ench);
    }

    /**
     * 获取附魔库中指定附魔当前允许提取的最高等级。
     */
    public static int getLibraryMaxLevel(Level level, BlockPos pos, String enchantmentId) {
        EnchLibraryTile tile = getLibrary(level, pos);
        Enchantment ench = resolveEnchantment(enchantmentId);
        if (tile == null || ench == null) {
            return 0;
        }
        return tile.getMax(ench);
    }

    /**
     * 获取附魔库内所有附魔的点数映射表。
     */
    public static Map<String, Integer> getLibraryAllPoints(Level level, BlockPos pos) {
        Map<String, Integer> out = new LinkedHashMap<>();
        EnchLibraryTile tile = getLibrary(level, pos);
        if (tile == null) {
            return out;
        }
        for (Object2IntMap.Entry<Enchantment> entry : tile.getPointsMap().object2IntEntrySet()) {
            ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(entry.getKey());
            if (id != null && entry.getIntValue() > 0) {
                out.put(id.toString(), entry.getIntValue());
            }
        }
        return out;
    }

    /**
     * 向附魔库直接写入指定附魔的点数与最高等级记录，并同步到附近客户端。
     */
    public static boolean setLibraryPoints(Level level, BlockPos pos, String enchantmentId, int points, int maxLevel) {
        EnchLibraryTile tile = getLibrary(level, pos);
        Enchantment ench = resolveEnchantment(enchantmentId);
        if (tile == null || ench == null) {
            return false;
        }
        tile.getPointsMap().put(ench, Math.max(0, points));
        if (maxLevel > 0) {
            tile.getLevelsMap().put(ench, maxLevel);
        }
        tile.setChanged();
        if (!level.isClientSide) {
            VanillaPacketDispatcher.dispatchTEToNearbyPlayers(tile);
        }
        return true;
    }

    /**
     * 向附魔库存入一本附魔书。
     */
    public static boolean depositBook(Level level, BlockPos pos, ItemStack enchantedBook) {
        EnchLibraryTile tile = getLibrary(level, pos);
        if (tile == null || enchantedBook == null || enchantedBook.isEmpty()) {
            return false;
        }
        tile.depositBook(enchantedBook);
        return true;
    }

    /**
     * 创建指定药水 ID 的药水护符（enabled 指定是否默认开启）。
     */
    public static ItemStack createPotionCharm(String potionId, boolean enabled) {
        if (potionId == null || potionId.isBlank()) {
            return ItemStack.EMPTY;
        }
        Potion potion = ForgeRegistries.POTIONS.getValue(new ResourceLocation(potionId.trim()));
        if (potion == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = PotionUtils.setPotion(new ItemStack(Apoth.Items.POTION_CHARM.get()), potion);
        stack.getOrCreateTag().putBoolean("charm_enabled", enabled);
        return stack;
    }

    public static ItemStack createPotionCharm(String potionId) {
        return createPotionCharm(potionId, false);
    }

    /**
     * 使用自定义状态效果构造药水护符（无需注册对应 Potion）。
     */
    public static ItemStack createCustomPotionCharm(String effectId, int durationTicks, int amplifier, boolean enabled) {
        if (effectId == null || effectId.isBlank()) {
            return ItemStack.EMPTY;
        }
        MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation(effectId.trim()));
        if (effect == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(Apoth.Items.POTION_CHARM.get());
        PotionUtils.setCustomEffects(stack, List.of(new MobEffectInstance(effect, Math.max(20, durationTicks), Math.max(0, amplifier))));
        stack.getOrCreateTag().putBoolean("charm_enabled", enabled);
        return stack;
    }

    public static boolean isCharmEnabled(ItemStack stack) {
        return stack != null && stack.hasTag() && stack.getTag().getBoolean("charm_enabled");
    }

    public static void setCharmEnabled(ItemStack stack, boolean enabled) {
        if (stack != null && !stack.isEmpty()) {
            stack.getOrCreateTag().putBoolean("charm_enabled", enabled);
        }
    }

    /**
     * 动态将某状态效果加入药水护符黑名单或长持续刷新列表。
     */
    public static void blacklistCharmEffect(String effectId) {
        if (effectId != null && !effectId.isBlank()) {
            PotionCharmItem.BLACKLIST.add(new ResourceLocation(effectId.trim()));
        }
    }

    public static void extendCharmEffect(String effectId) {
        if (effectId != null && !effectId.isBlank()) {
            PotionCharmItem.EXTENDED_POTIONS.add(new ResourceLocation(effectId.trim()));
        }
    }

    @Nullable
    private static EnchLibraryTile getLibrary(@Nullable Level level, @Nullable BlockPos pos) {
        if (level == null || pos == null) {
            return null;
        }
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof EnchLibraryTile tile ? tile : null;
    }

    @Nullable
    private static Enchantment resolveEnchantment(@Nullable String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(id.trim()));
    }
}
