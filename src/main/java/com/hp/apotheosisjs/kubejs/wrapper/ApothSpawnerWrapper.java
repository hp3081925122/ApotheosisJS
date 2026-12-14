package com.hp.apotheosisjs.kubejs.wrapper;

import dev.shadowsoffire.apothic_spawners.ApothicSpawners;
import dev.shadowsoffire.apothic_spawners.block.ApothSpawnerTile;
import dev.shadowsoffire.apothic_spawners.stats.SpawnerStat;
import dev.shadowsoffire.apothic_spawners.stats.SpawnerStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 神话刷怪笼 JS 工具类（绑定名：ApothSpawner，1.21.1 全 16 项内置属性 + 自定义属性完整版）：
 * 涵盖 min_delay、max_delay、spawn_count、max_nearby_entities、req_player_range、spawn_range、
 * initial_health、ignore_players、ignore_conditions、redstone_control、ignore_light、no_ai、
 * silent、youthful（兼容别名 baby）、burning、echoing 及全部自定义注册属性。
 */
public final class ApothSpawnerWrapper {
    private ApothSpawnerWrapper() {
    }

    public static boolean isApothSpawner(Level level, BlockPos pos) {
        return getTile(level, pos) != null;
    }

    /**
     * 1.21.1 新增：查询指定坐标刷怪笼是否处于不稳定倒计时（爆炸前）状态。
     */
    public static boolean isUnstable(Level level, BlockPos pos) {
        ApothSpawnerTile tile = getTile(level, pos);
        return tile != null && tile.isUnstable();
    }

    /**
     * 1.21.1 新增：手动触发指定坐标刷怪笼进入不稳定引爆流程。
     */
    public static boolean beginInstability(Level level, BlockPos pos) {
        ApothSpawnerTile tile = getTile(level, pos);
        if (tile == null || tile.isUnstable()) {
            return false;
        }
        tile.beginInstability();
        return true;
    }

    public static List<String> getAllStatIds() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : SpawnerStats.REGISTRY.keySet()) {
            out.add(id.toString());
        }
        out.sort(String::compareTo);
        return out;
    }

    public static Map<String, Object> getStats(Level level, BlockPos pos) {
        ApothSpawnerTile tile = getTile(level, pos);
        if (tile == null) {
            return new LinkedHashMap<>();
        }
        return readTileStats(tile);
    }

    @Nullable
    public static Object getStat(Level level, BlockPos pos, String statId) {
        ApothSpawnerTile tile = getTile(level, pos);
        SpawnerStat<?> stat = resolveStat(statId);
        if (tile == null || stat == null) {
            return null;
        }
        return stat.getValue(tile);
    }

    public static boolean setStat(Level level, BlockPos pos, String statId, Object value) {
        ApothSpawnerTile tile = getTile(level, pos);
        if (tile == null || statId == null || value == null) {
            return false;
        }
        boolean ok = applyRawStat(tile, statId, value);
        if (ok) {
            syncTile(level, pos, tile);
        }
        return ok;
    }

    public static boolean setStats(Level level, BlockPos pos, Map<String, Object> values) {
        ApothSpawnerTile tile = getTile(level, pos);
        if (tile == null || values == null || values.isEmpty()) {
            return false;
        }
        boolean changed = false;
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                changed |= applyRawStat(tile, entry.getKey(), entry.getValue());
            }
        }
        if (changed) {
            syncTile(level, pos, tile);
        }
        return changed;
    }

    public static Map<String, Object> getItemStats(ItemStack stack, @Nullable Level level) {
        if (stack == null || stack.isEmpty() || !stack.has(DataComponents.BLOCK_ENTITY_DATA)) {
            return new LinkedHashMap<>();
        }
        RegistryAccess regs = resolveRegistries(level);
        if (regs == null) {
            return new LinkedHashMap<>();
        }
        CustomData data = stack.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY);
        ApothSpawnerTile temp = new ApothSpawnerTile(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        data.loadInto(temp, regs);
        return readTileStats(temp);
    }

    public static Map<String, Object> getItemStats(ItemStack stack) {
        return getItemStats(stack, null);
    }

    public static ItemStack setItemStats(ItemStack stack, Map<String, Object> values, @Nullable Level level) {
        if (stack == null || stack.isEmpty() || values == null || values.isEmpty()) {
            return stack == null ? ItemStack.EMPTY : stack;
        }
        RegistryAccess regs = resolveRegistries(level);
        if (regs == null) {
            return stack;
        }
        ApothSpawnerTile temp = new ApothSpawnerTile(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        if (stack.has(DataComponents.BLOCK_ENTITY_DATA)) {
            stack.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY).loadInto(temp, regs);
        }
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                applyRawStat(temp, entry.getKey(), entry.getValue());
            }
        }
        temp.saveToItem(stack, regs);
        return stack;
    }

    public static ItemStack setItemStats(ItemStack stack, Map<String, Object> values) {
        return setItemStats(stack, values, null);
    }

    public static ItemStack createSpawnerItem(String entityId, @Nullable Map<String, Object> stats, @Nullable Level level) {
        ItemStack stack = new ItemStack(Items.SPAWNER);
        RegistryAccess regs = resolveRegistries(level);
        if (regs == null) {
            return stack;
        }
        ApothSpawnerTile temp = new ApothSpawnerTile(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        if (entityId != null && !entityId.isBlank()) {
            ResourceLocation rl = ResourceLocation.parse(entityId.trim());
            if (BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
                EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.get(rl);
                temp.setEntityId(entityType, RandomSource.create());
            }
        }
        if (stats != null && !stats.isEmpty()) {
            for (Map.Entry<String, Object> entry : stats.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    applyRawStat(temp, entry.getKey(), entry.getValue());
                }
            }
        }
        temp.saveToItem(stack, regs);
        return stack;
    }

    public static ItemStack createSpawnerItem(String entityId, @Nullable Map<String, Object> stats) {
        return createSpawnerItem(entityId, stats, null);
    }

    public static ItemStack createSpawnerItem(String entityId) {
        return createSpawnerItem(entityId, null, null);
    }

    @Nullable
    public static String getEntityId(ApothSpawnerTile tile) {
        if (tile == null) {
            return null;
        }
        RegistryAccess regs = resolveRegistries(tile.getLevel());
        if (regs == null) {
            return null;
        }
        CompoundTag tag = tile.saveWithoutMetadata(regs);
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
        for (SpawnerStat<?> stat : SpawnerStats.REGISTRY) {
            ResourceLocation id = stat.getId();
            Object val = stat.getValue(tile);
            if (id != null) {
                out.put(id.toString(), val);
                if (ApothicSpawners.MODID.equals(id.getNamespace())) {
                    out.put(id.getPath(), val);
                }
            }
        }
        return out;
    }

    @Nullable
    public static SpawnerStat<?> resolveStat(@Nullable String statId) {
        if (statId == null || statId.isBlank()) {
            return null;
        }
        String norm = statId.trim().toLowerCase(Locale.ROOT);
        // 兼容 1.20.1 baby 属性名 -> 1.21.1 youthful
        if ("baby".equals(norm) || "apothic_spawners:baby".equals(norm)) {
            return SpawnerStats.YOUTHFUL;
        }
        ResourceLocation rl = norm.contains(":") ? ResourceLocation.parse(norm) : ApothicSpawners.loc(norm);
        return SpawnerStats.REGISTRY.get(rl);
    }

    @SuppressWarnings("unchecked")
    private static boolean applyRawStat(ApothSpawnerTile tile, String statId, Object value) {
        SpawnerStat<?> stat = resolveStat(statId);
        if (stat == null) {
            return false;
        }
        Object current = stat.getValue(tile);
        if (current instanceof Boolean) {
            ((SpawnerStat<Boolean>) stat).setValue(tile, toBool(value));
            return true;
        }
        if (current instanceof Integer && value instanceof Number num) {
            ((SpawnerStat<Integer>) stat).setValue(tile, num.intValue());
            return true;
        }
        if (current instanceof Float && value instanceof Number num) {
            ((SpawnerStat<Float>) stat).setValue(tile, num.floatValue());
            return true;
        }
        if (current instanceof Double && value instanceof Number num) {
            ((SpawnerStat<Double>) stat).setValue(tile, num.doubleValue());
            return true;
        }
        return false;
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

    @Nullable
    private static RegistryAccess resolveRegistries(@Nullable Level level) {
        if (level != null) {
            return level.registryAccess();
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null ? server.registryAccess() : null;
    }
}
