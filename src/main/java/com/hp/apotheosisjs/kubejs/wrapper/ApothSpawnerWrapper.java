package com.hp.apotheosisjs.kubejs.wrapper;

import com.hp.apotheosisjs.spawner.CustomSpawnerStat;
import dev.shadowsoffire.apotheosis.spawn.modifiers.SpawnerStat;
import dev.shadowsoffire.apotheosis.spawn.modifiers.SpawnerStats;
import dev.shadowsoffire.apotheosis.spawn.spawner.ApothSpawnerTile;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 神话刷怪笼 JS 工具类（绑定名：ApothSpawner）：
 * 提供世界内与物品形态刷怪笼的 13 项 Apothic 属性读写及定制刷怪笼生成接口。
 */
public final class ApothSpawnerWrapper {
    private ApothSpawnerWrapper() {
    }

    /**
     * 判断指定坐标是否为神话刷怪笼方块实体。
     */
    public static boolean isApothSpawner(Level level, BlockPos pos) {
        return getTile(level, pos) != null;
    }

    /**
     * 返回 1.20.1 全部已注册的刷怪笼属性 ID 列表。
     */
    public static List<String> getAllStatIds() {
        return new ArrayList<>(SpawnerStats.REGISTRY.keySet());
    }

    /**
     * 读取指定坐标刷怪笼的全部 13 项属性值映射表。
     */
    public static Map<String, Object> getStats(Level level, BlockPos pos) {
        Map<String, Object> out = new LinkedHashMap<>();
        ApothSpawnerTile tile = getTile(level, pos);
        if (tile == null) {
            return out;
        }
        return readTileStats(tile);
    }

    /**
     * 读取指定坐标刷怪笼的单项属性值（无效返回 null）。
     */
    @Nullable
    public static Object getStat(Level level, BlockPos pos, String statId) {
        ApothSpawnerTile tile = getTile(level, pos);
        if (tile == null || statId == null) {
            return null;
        }
        SpawnerStat<?> stat = SpawnerStats.REGISTRY.get(statId.trim());
        return stat != null ? stat.getValue(tile) : null;
    }

    /**
     * 设置指定坐标刷怪笼的单项属性值并立即同步客户端。
     */
    public static boolean setStat(Level level, BlockPos pos, String statId, Object value) {
        ApothSpawnerTile tile = getTile(level, pos);
        if (tile == null || statId == null || value == null) {
            return false;
        }
        boolean ok = applyRawStat(tile, statId.trim(), value);
        if (ok) {
            syncTile(level, pos, tile);
        }
        return ok;
    }

    /**
     * 批量设置指定坐标刷怪笼的多项属性值并同步客户端。
     */
    public static boolean setStats(Level level, BlockPos pos, Map<String, Object> values) {
        ApothSpawnerTile tile = getTile(level, pos);
        if (tile == null || values == null || values.isEmpty()) {
            return false;
        }
        boolean changed = false;
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                changed |= applyRawStat(tile, entry.getKey().trim(), entry.getValue());
            }
        }
        if (changed) {
            syncTile(level, pos, tile);
        }
        return changed;
    }

    /**
     * 读取刷怪笼物品（含 BlockEntityTag）上的全部属性。
     */
    public static Map<String, Object> getItemStats(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag() || !stack.getTag().contains("BlockEntityTag", Tag.TAG_COMPOUND)) {
            return new LinkedHashMap<>();
        }
        ApothSpawnerTile temp = new ApothSpawnerTile(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        temp.load(stack.getTag().getCompound("BlockEntityTag"));
        return readTileStats(temp);
    }

    /**
     * 修改刷怪笼物品上的指定属性集合。
     */
    public static ItemStack setItemStats(ItemStack stack, Map<String, Object> values) {
        if (stack == null || stack.isEmpty() || values == null || values.isEmpty()) {
            return stack == null ? ItemStack.EMPTY : stack;
        }
        ApothSpawnerTile temp = new ApothSpawnerTile(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        if (stack.hasTag() && stack.getTag().contains("BlockEntityTag", Tag.TAG_COMPOUND)) {
            temp.load(stack.getTag().getCompound("BlockEntityTag"));
        }
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                applyRawStat(temp, entry.getKey().trim(), entry.getValue());
            }
        }
        stack.getOrCreateTag().put("BlockEntityTag", temp.saveWithoutMetadata());
        return stack;
    }

    /**
     * 构造一个定制生物与 Apothic 属性的刷怪笼物品（适合任务奖励/地牢掉落）。
     */
    public static ItemStack createSpawnerItem(String entityId, @Nullable Map<String, Object> stats) {
        ItemStack stack = new ItemStack(Items.SPAWNER);
        ApothSpawnerTile temp = new ApothSpawnerTile(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        if (entityId != null && !entityId.isBlank()) {
            EntityType<?> entityType = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(entityId.trim()));
            if (entityType != null) {
                temp.setEntityId(entityType, net.minecraft.util.RandomSource.create());
            }
        }
        if (stats != null && !stats.isEmpty()) {
            for (Map.Entry<String, Object> entry : stats.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    applyRawStat(temp, entry.getKey().trim(), entry.getValue());
                }
            }
        }
        stack.getOrCreateTag().put("BlockEntityTag", temp.saveWithoutMetadata());
        return stack;
    }

    public static ItemStack createSpawnerItem(String entityId) {
        return createSpawnerItem(entityId, null);
    }

    /**
     * 从刷怪笼 Tile 读取当前绑定的生物类型 ID 字符串（无法解析时返回 null）。
     */
    @Nullable
    public static String getEntityId(ApothSpawnerTile tile) {
        if (tile == null) {
            return null;
        }
        CompoundTag tag = tile.saveWithoutMetadata();
        if (tag.contains("SpawnData", Tag.TAG_COMPOUND)) {
            CompoundTag entityTag = tag.getCompound("SpawnData").getCompound("entity");
            if (entityTag.contains("id", Tag.TAG_STRING)) {
                return entityTag.getString("id");
            }
        }
        return null;
    }

    public static Map<String, Object> readTileStats(ApothSpawnerTile tile) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, SpawnerStat<?>> entry : SpawnerStats.REGISTRY.entrySet()) {
            out.put(entry.getKey(), entry.getValue().getValue(tile));
        }
        return out;
    }

    private static boolean applyRawStat(ApothSpawnerTile tile, String statId, Object value) {
        // 先处理布尔类 Apothic 专有属性
        switch (statId) {
            case "ignore_players" -> {
                tile.ignoresPlayers = toBool(value);
                return true;
            }
            case "ignore_conditions" -> {
                tile.ignoresConditions = toBool(value);
                return true;
            }
            case "redstone_control" -> {
                tile.redstoneControl = toBool(value);
                return true;
            }
            case "ignore_light" -> {
                tile.ignoresLight = toBool(value);
                return true;
            }
            case "no_ai" -> {
                tile.hasNoAI = toBool(value);
                return true;
            }
            case "silent" -> {
                tile.silent = toBool(value);
                return true;
            }
            case "baby" -> {
                tile.baby = toBool(value);
                return true;
            }
            default -> {
                // 数值类原版 BaseSpawner 属性直接走 SpawnerStats.ShortStat 增量差值，避免反射访问私有字段
                SpawnerStat<?> stat = SpawnerStats.REGISTRY.get(statId);
                if (stat == null) {
                    return false;
                }
                if (stat instanceof CustomSpawnerStat.CustomBoolStat customBool) {
                    customBool.setValue(tile, toBool(value));
                    return true;
                }
                if (stat instanceof CustomSpawnerStat.CustomIntStat customInt && value instanceof Number num) {
                    customInt.setValue(tile, num.intValue());
                    return true;
                }
                Object cur = stat.getValue(tile);
                if (cur instanceof Short curShort && value instanceof Number num) {
                    short target = (short) Math.max(0, Math.min(Short.MAX_VALUE, num.intValue()));
                    short delta = (short) (target - curShort);
                    if (delta == 0) {
                        return true;
                    }
                    @SuppressWarnings("unchecked")
                    SpawnerStat<Short> shortStat = (SpawnerStat<Short>) stat;
                    return shortStat.apply(delta, (short) 0, Short.MAX_VALUE, tile);
                }
                return false;
            }
        }
    }

    private static boolean toBool(Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof Number n) {
            return n.intValue() != 0;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    private static void syncTile(Level level, BlockPos pos, ApothSpawnerTile tile) {
        tile.setChanged();
        if (!level.isClientSide) {
            BlockState state = level.getBlockState(pos);
            level.sendBlockUpdated(pos, state, state, 3);
        }
    }

    @Nullable
    private static ApothSpawnerTile getTile(@Nullable Level level, @Nullable BlockPos pos) {
        if (level == null || pos == null) {
            return null;
        }
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof ApothSpawnerTile tile ? tile : null;
    }
}
