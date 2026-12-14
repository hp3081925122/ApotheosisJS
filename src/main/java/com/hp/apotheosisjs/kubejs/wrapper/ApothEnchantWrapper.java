package com.hp.apotheosisjs.kubejs.wrapper;

import com.hp.apotheosisjs.ModCompat;
import dev.shadowsoffire.apothic_enchanting.ApothicEnchanting;
import dev.shadowsoffire.apothic_enchanting.EnchantmentInfo;
import dev.shadowsoffire.apothic_enchanting.library.EnchLibraryTile;
import dev.shadowsoffire.apothic_enchanting.table.EnchantingStatRegistry;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats;
import dev.shadowsoffire.placebo.network.VanillaPacketDispatcher;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import org.jspecify.annotations.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 神话附魔与附魔库 JS 工具类（绑定名：ApothEnchant，1.21.1 Apothic Enchanting 完整版）：
 * 提供附魔台面板属性、方块附魔属性、附魔上限查询、附魔种子重随、附魔库点数读写；
 * 当 apotheosis 模组同时存在时亦保留药水护符委托方法，保持与 1.20.1 脚本兼容。
 */
public final class ApothEnchantWrapper {
    private ApothEnchantWrapper() {
    }

    public static Map<String, Object> gatherTableStats(Level level, BlockPos pos) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (level == null || pos == null) {
            return map;
        }
        EnchantmentTableStats stats = EnchantmentTableStats.gatherStats(level, pos);
        map.put("eterna", stats.eterna());
        map.put("quanta", stats.quanta());
        map.put("arcana", stats.arcana());
        map.put("clues", stats.clues());
        map.put("treasure", stats.treasure());
        map.put("stable", stats.stable());
        List<String> blacklist = new ArrayList<>();
        for (Holder<Enchantment> ench : stats.blacklist()) {
            ench.unwrapKey().ifPresent(k -> blacklist.add(k.identifier().toString()));
        }
        map.put("blacklist", blacklist);
        return map;
    }

    /**
     * 1.20.1 三参兼容重载。
     */
    public static Map<String, Object> gatherTableStats(Level level, BlockPos pos, int ignoredEnchantability) {
        return gatherTableStats(level, pos);
    }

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
        map.put("clues", EnchantingStatRegistry.getBonusClues(state, level, pos));
        return map;
    }

    public static Map<String, Object> getEnchantmentInfo(@Nullable Level level, String enchantmentId) {
        Map<String, Object> out = new LinkedHashMap<>();
        Holder<Enchantment> holder = resolveEnchantment(level, enchantmentId);
        if (holder == null) {
            return out;
        }
        EnchantmentInfo info = ApothicEnchanting.getEnchInfo(holder);
        out.put("maxLevel", info.getMaxLevel(holder));
        out.put("maxLootLevel", info.getMaxLootLevel(holder));
        out.put("maxAnvilCombineLevel", info.getMaxAnvilCombineLevel(holder));
        out.put("levelCap", info.levelCap());
        out.put("minPower1", info.getMinPower(1, holder));
        out.put("maxPower1", info.getMaxPower(1, holder));
        return out;
    }

    public static Map<String, Object> getEnchantmentInfo(String enchantmentId) {
        return getEnchantmentInfo(null, enchantmentId);
    }

    public static int rerollPlayerSeed(Player player) {
        if (player == null) {
            return 0;
        }
        player.onEnchantmentPerformed(ItemStack.EMPTY, 0);
        return player.getEnchantmentSeed();
    }

    public static int getLibraryPoints(Level level, BlockPos pos, String enchantmentId) {
        EnchLibraryTile tile = getLibrary(level, pos);
        Holder<Enchantment> ench = resolveEnchantment(level, enchantmentId);
        if (tile == null || ench == null) {
            return 0;
        }
        return tile.getPointsMap().getInt(ench);
    }

    public static int getLibraryMaxLevel(Level level, BlockPos pos, String enchantmentId) {
        EnchLibraryTile tile = getLibrary(level, pos);
        Holder<Enchantment> ench = resolveEnchantment(level, enchantmentId);
        if (tile == null || ench == null) {
            return 0;
        }
        return tile.getMax(ench);
    }

    public static Map<String, Integer> getLibraryAllPoints(Level level, BlockPos pos) {
        Map<String, Integer> out = new LinkedHashMap<>();
        EnchLibraryTile tile = getLibrary(level, pos);
        if (tile == null) {
            return out;
        }
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : tile.getPointsMap().object2IntEntrySet()) {
            if (entry.getIntValue() > 0) {
                entry.getKey().unwrapKey().ifPresent(k -> out.put(k.identifier().toString(), entry.getIntValue()));
            }
        }
        return out;
    }

    public static boolean setLibraryPoints(Level level, BlockPos pos, String enchantmentId, int points, int maxLevel) {
        EnchLibraryTile tile = getLibrary(level, pos);
        Holder<Enchantment> ench = resolveEnchantment(level, enchantmentId);
        if (tile == null || ench == null) {
            return false;
        }
        tile.getPointsMap().put(ench, Math.max(0, points));
        if (maxLevel > 0) {
            tile.getLevelsMap().put(ench, maxLevel);
        }
        tile.setChanged();
        if (!level.isClientSide()) {
            VanillaPacketDispatcher.dispatchTEToNearbyPlayers(tile);
        }
        return true;
    }

    public static boolean depositBook(Level level, BlockPos pos, ItemStack enchantedBook) {
        EnchLibraryTile tile = getLibrary(level, pos);
        if (tile == null || enchantedBook == null || enchantedBook.isEmpty()) {
            return false;
        }
        tile.depositBook(enchantedBook);
        return true;
    }

    // ==================== 1.20.1 药水护符向后兼容委托 ====================

    public static ItemStack createPotionCharm(String potionId, boolean enabled) {
        return ModCompat.isApotheosisLoaded() ? ApothAffixWrapper.createPotionCharm(potionId, enabled) : ItemStack.EMPTY;
    }

    public static ItemStack createPotionCharm(String potionId) {
        return createPotionCharm(potionId, false);
    }

    public static ItemStack createCustomPotionCharm(String effectId, int durationTicks, int amplifier, boolean enabled) {
        return ModCompat.isApotheosisLoaded()
                ? ApothAffixWrapper.createCustomPotionCharm(effectId, durationTicks, amplifier, enabled)
                : ItemStack.EMPTY;
    }

    public static boolean isCharmEnabled(ItemStack stack) {
        return ModCompat.isApotheosisLoaded() && ApothAffixWrapper.isCharmEnabled(stack);
    }

    public static void setCharmEnabled(ItemStack stack, boolean enabled) {
        if (ModCompat.isApotheosisLoaded()) {
            ApothAffixWrapper.setCharmEnabled(stack, enabled);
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
    public static Holder<Enchantment> resolveEnchantment(@Nullable Level level, @Nullable String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        RegistryAccess regs = null;
        if (level != null) {
            regs = level.registryAccess();
        } else {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                regs = server.registryAccess();
            }
        }
        if (regs == null) {
            return null;
        }
        ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse(id.trim()));
        return regs.lookupOrThrow(Registries.ENCHANTMENT).get(key).orElse(null);
    }
}
