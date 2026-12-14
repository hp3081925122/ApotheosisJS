package com.hp.apotheosisjs.kubejs.wrapper;

import dev.shadowsoffire.apotheosis.Apotheosis;
import dev.shadowsoffire.apotheosis.adventure.affix.Affix;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixRegistry;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixType;
import dev.shadowsoffire.apotheosis.adventure.boss.ApothBoss;
import dev.shadowsoffire.apotheosis.adventure.boss.BossRegistry;
import dev.shadowsoffire.apotheosis.adventure.boss.MinibossRegistry;
import dev.shadowsoffire.apotheosis.adventure.loot.LootCategory;
import dev.shadowsoffire.apotheosis.adventure.loot.LootController;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityRegistry;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import dev.shadowsoffire.placebo.reload.WeightedDynamicRegistry.IDimensional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 神话冒险模块核心 JS 工具类（绑定名：ApothAffix）：
 * 提供物品稀有度、词条、名称、LootCategory、随机词条装生成、投射物词条继承与 Boss 生成接口。
 */
public final class ApothAffixWrapper {
    private ApothAffixWrapper() {
    }

    /**
     * 解析稀有度 ID（支持省略命名空间，如 "mythic" -> "apotheosis:mythic"）。
     */
    @Nullable
    public static LootRarity resolveRarity(@Nullable String rarityId) {
        if (rarityId == null || rarityId.isBlank()) {
            return null;
        }
        DynamicHolder<LootRarity> holder = RarityRegistry.byLegacyId(rarityId.trim());
        return holder.isBound() ? holder.get() : null;
    }

    /**
     * 解析词条资源路径（默认使用 apotheosis 命名空间）。
     */
    public static ResourceLocation parseApothId(String id) {
        return id.contains(":") ? new ResourceLocation(id) : Apotheosis.loc(id);
    }

    /**
     * 读取物品的稀有度 ID 字符串（未绑定时返回 null）。
     */
    @Nullable
    public static String getRarity(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        DynamicHolder<LootRarity> holder = AffixHelper.getRarity(stack);
        return holder.isBound() ? holder.getId().toString() : null;
    }

    /**
     * 设置物品稀有度，返回是否设置成功。
     */
    public static boolean setRarity(ItemStack stack, String rarityId) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        LootRarity rarity = resolveRarity(rarityId);
        if (rarity == null) {
            return false;
        }
        AffixHelper.setRarity(stack, rarity);
        return true;
    }

    /**
     * 列出当前所有已加载的稀有度 ID（按阶位有序排列）。
     */
    public static List<String> getAllRarities() {
        List<String> out = new ArrayList<>();
        for (DynamicHolder<LootRarity> holder : RarityRegistry.INSTANCE.getOrderedRarities()) {
            out.add(holder.getId().toString());
        }
        return out;
    }

    /**
     * 查询某稀有度对应的重铸/拆解材料物品。
     */
    @Nullable
    public static Item getRarityMaterial(String rarityId) {
        LootRarity rarity = resolveRarity(rarityId);
        return rarity != null ? rarity.getMaterial() : null;
    }

    /**
     * 查询某物品是否为稀有度材料，若是则返回对应稀有度 ID，否则返回 null。
     */
    @Nullable
    public static String getMaterialRarity(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        DynamicHolder<LootRarity> holder = RarityRegistry.getMaterialRarity(stack.getItem());
        return holder.isBound() ? holder.getId().toString() : null;
    }

    /**
     * 判断物品是否带有任意神话词条。
     */
    public static boolean hasAffixes(ItemStack stack) {
        return stack != null && !stack.isEmpty() && AffixHelper.hasAffixes(stack);
    }

    /**
     * 获取物品当前所有词条的映射表（键：词条 ID，值：等级 0.0~1.0）。
     */
    public static Map<String, Float> getAffixes(ItemStack stack) {
        Map<String, Float> result = new LinkedHashMap<>();
        if (stack == null || stack.isEmpty()) {
            return result;
        }
        for (Map.Entry<DynamicHolder<? extends Affix>, AffixInstance> entry : AffixHelper.getAffixes(stack).entrySet()) {
            if (entry.getKey().isBound()) {
                result.put(entry.getKey().getId().toString(), entry.getValue().level());
            }
        }
        return result;
    }

    /**
     * 读取物品上指定词条的等级（0.0~1.0）；不存在则返回 -1。
     */
    public static float getAffixLevel(ItemStack stack, String affixId) {
        if (stack == null || stack.isEmpty() || affixId == null || affixId.isBlank()) {
            return -1F;
        }
        ResourceLocation rl = parseApothId(affixId.trim());
        for (Map.Entry<DynamicHolder<? extends Affix>, AffixInstance> entry : AffixHelper.getAffixes(stack).entrySet()) {
            if (entry.getKey().getId().equals(rl)) {
                return entry.getValue().level();
            }
        }
        return -1F;
    }

    /**
     * 为物品添加或覆盖指定词条（若物品尚未设置稀有度，默认赋予最低稀有度）。
     */
    public static boolean applyAffix(ItemStack stack, String affixId, float level) {
        if (stack == null || stack.isEmpty() || affixId == null || affixId.isBlank()) {
            return false;
        }
        DynamicHolder<Affix> affix = AffixRegistry.INSTANCE.holder(parseApothId(affixId.trim()));
        if (!affix.isBound()) {
            return false;
        }
        DynamicHolder<LootRarity> rarity = AffixHelper.getRarity(stack);
        if (!rarity.isBound()) {
            rarity = RarityRegistry.getMinRarity();
            AffixHelper.setRarity(stack, rarity.get());
        }
        AffixInstance inst = new AffixInstance(affix, stack, rarity, Mth.clamp(level, 0F, 1F));
        AffixHelper.applyAffix(stack, inst);
        return true;
    }

    /**
     * 移除物品上的指定词条，返回是否实际移除了词条。
     */
    public static boolean removeAffix(ItemStack stack, String affixId) {
        if (stack == null || stack.isEmpty() || affixId == null || affixId.isBlank()) {
            return false;
        }
        ResourceLocation rl = parseApothId(affixId.trim());
        Map<DynamicHolder<? extends Affix>, AffixInstance> current = new HashMap<>(AffixHelper.getAffixes(stack));
        boolean removed = current.entrySet().removeIf(e -> e.getKey().getId().equals(rl));
        if (removed) {
            AffixHelper.setAffixes(stack, current);
        }
        return removed;
    }

    /**
     * 清空物品上的全部词条（保留宝石孔位与名称等其他数据；如需一并清除稀有度可传 clearRarity=true）。
     */
    public static void clearAffixes(ItemStack stack, boolean clearRarity) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        AffixHelper.setAffixes(stack, Map.of());
        if (clearRarity) {
            CompoundTag afxData = stack.getTagElement(AffixHelper.AFFIX_DATA);
            if (afxData != null) {
                afxData.remove(AffixHelper.RARITY);
                afxData.remove(AffixHelper.NAME);
            }
        }
    }

    public static void clearAffixes(ItemStack stack) {
        clearAffixes(stack, false);
    }

    /**
     * 列出全部已注册的词条 ID。
     */
    public static List<String> getAllAffixes() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : AffixRegistry.INSTANCE.getKeys()) {
            out.add(id.toString());
        }
        out.sort(String::compareTo);
        return out;
    }

    /**
     * 按词条类型（STAT / POTION / BASIC_EFFECT / ABILITY / DURABILITY / SOCKET）列出词条 ID。
     */
    public static List<String> getAffixesByType(String typeName) {
        List<String> out = new ArrayList<>();
        if (typeName == null || typeName.isBlank()) {
            return out;
        }
        AffixType type;
        try {
            type = AffixType.valueOf(typeName.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return out;
        }
        for (DynamicHolder<Affix> holder : AffixHelper.byType(type)) {
            out.add(holder.getId().toString());
        }
        out.sort(String::compareTo);
        return out;
    }

    /**
     * 获取/设置神话物品自定义词条名。
     */
    public static Component getName(ItemStack stack) {
        return stack == null || stack.isEmpty() ? Component.empty() : AffixHelper.getName(stack);
    }

    public static void setName(ItemStack stack, Component name) {
        if (stack != null && !stack.isEmpty() && name != null) {
            AffixHelper.setName(stack, name);
        }
    }

    /**
     * 将武器上的词条与宝石数据复制到投射物实体（用于自定义远程武器/法术投射物吃词条）。
     */
    public static void copyToProjectile(ItemStack weaponStack, Entity projectile) {
        if (weaponStack != null && !weaponStack.isEmpty() && projectile != null) {
            AffixHelper.copyFrom(weaponStack, projectile);
        }
    }

    /**
     * 获取物品当前的 LootCategory 实例与名称。
     */
    public static LootCategory getCategory(ItemStack stack) {
        return stack == null || stack.isEmpty() ? LootCategory.NONE : LootCategory.forItem(stack);
    }

    public static String getCategoryName(ItemStack stack) {
        return getCategory(stack).getName();
    }

    /**
     * 列出全部已注册的 LootCategory 名称（含 KubeJS 自定义注册的分类）。
     */
    public static List<String> getAllCategories() {
        List<String> out = new ArrayList<>();
        for (LootCategory cat : LootCategory.VALUES) {
            out.add(cat.getName());
        }
        return out;
    }

    /**
     * 将给定物品随机转换为指定稀有度的词条装备（不修改原栈，返回新 ItemStack）。
     */
    public static ItemStack createLootItem(ItemStack stack, String rarityId, @Nullable RandomSource random) {
        if (stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        LootRarity rarity = resolveRarity(rarityId);
        if (rarity == null) {
            return stack.copy();
        }
        RandomSource rand = random != null ? random : RandomSource.create();
        return LootController.createLootItem(stack.copy(), rarity, rand);
    }

    public static ItemStack createLootItem(ItemStack stack, String rarityId) {
        return createLootItem(stack, rarityId, null);
    }

    /**
     * 使用强制指定的 LootCategory 为物品生成指定稀有度的词条装备。
     */
    public static ItemStack createLootItemWithCategory(ItemStack stack, String categoryId, String rarityId, @Nullable RandomSource random) {
        if (stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        LootCategory cat = LootCategory.byId(categoryId);
        LootRarity rarity = resolveRarity(rarityId);
        if (cat == null || cat.isNone() || rarity == null) {
            return stack.copy();
        }
        RandomSource rand = random != null ? random : RandomSource.create();
        return LootController.createLootItem(stack.copy(), cat, rarity, rand);
    }

    public static ItemStack createLootItemWithCategory(ItemStack stack, String categoryId, String rarityId) {
        return createLootItemWithCategory(stack, categoryId, rarityId, null);
    }

    /**
     * 从神话战利品池中按玩家幸运值与维度生成一件随机词条装备（rarityId 可传 null 表示按权重随机）。
     */
    public static ItemStack createRandomLootItem(Player player, @Nullable String rarityId) {
        if (player == null || !(player.level() instanceof ServerLevelAccessor sLevel)) {
            return ItemStack.EMPTY;
        }
        LootRarity rarity = resolveRarity(rarityId);
        return LootController.createRandomLootItem(sLevel.getRandom(), rarity, player, sLevel);
    }

    public static ItemStack createRandomLootItem(Player player) {
        return createRandomLootItem(player, null);
    }

    /**
     * 在指定位置生成一只神话 Boss（bossId 为 null 时按维度权重随机挑选），并加入世界返回该实体。
     */
    @Nullable
    public static Mob spawnBoss(ServerLevel level, BlockPos pos, @Nullable String bossId, float luck) {
        if (level == null || pos == null) {
            return null;
        }
        ApothBoss bossDef;
        if (bossId != null && !bossId.isBlank()) {
            bossDef = BossRegistry.INSTANCE.getValue(parseApothId(bossId.trim()));
        } else {
            bossDef = BossRegistry.INSTANCE.getRandomItem(level.getRandom(), luck, IDimensional.matches(level));
        }
        if (bossDef == null) {
            return null;
        }
        Mob boss = bossDef.createBoss(level, pos, level.getRandom(), luck);
        level.addFreshEntityWithPassengers(boss);
        return boss;
    }

    @Nullable
    public static Mob spawnBoss(ServerLevel level, BlockPos pos, @Nullable String bossId) {
        return spawnBoss(level, pos, bossId, 0F);
    }

    @Nullable
    public static Mob spawnBoss(ServerLevel level, BlockPos pos) {
        return spawnBoss(level, pos, null, 0F);
    }

    /**
     * 列出全部已加载的 Boss 与 Miniboss ID。
     */
    public static List<String> getAllBosses() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : BossRegistry.INSTANCE.getKeys()) {
            out.add(id.toString());
        }
        out.sort(String::compareTo);
        return out;
    }

    public static List<String> getAllMinibosses() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : MinibossRegistry.INSTANCE.getKeys()) {
            out.add(id.toString());
        }
        out.sort(String::compareTo);
        return out;
    }
}
