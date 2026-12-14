package com.hp.apotheosisjs.kubejs.wrapper;

import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.Apotheosis;
import dev.shadowsoffire.apotheosis.affix.Affix;
import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.affix.AffixRegistry;
import dev.shadowsoffire.apotheosis.affix.AffixType;
import dev.shadowsoffire.apotheosis.affix.ItemAffixes;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.LootController;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.apotheosis.loot.RarityRegistry;
import dev.shadowsoffire.apotheosis.mobs.registries.EliteRegistry;
import dev.shadowsoffire.apotheosis.mobs.registries.InvaderRegistry;
import dev.shadowsoffire.apotheosis.mobs.types.Invader;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * 神话冒险模块核心 JS 工具类（绑定名：ApothAffix，1.21.1 完整版）：
 * 提供物品稀有度/词条/名称/LootCategory/随机词条装/投射物继承/Boss 生成、世界等级（WorldTier）、
 * 恶意/至高印记（Malice/Supremacy）以及药水护符（PotionCharm）读写接口。
 */
public final class ApothAffixWrapper {
    private ApothAffixWrapper() {
    }

    public static ResourceLocation parseApothId(String id) {
        String trimmed = id.trim();
        return trimmed.contains(":") ? ResourceLocation.parse(trimmed) : Apotheosis.loc(trimmed);
    }

    @Nullable
    public static LootRarity resolveRarity(@Nullable String rarityId) {
        if (rarityId == null || rarityId.isBlank()) {
            return null;
        }
        return RarityRegistry.INSTANCE.getValue(parseApothId(rarityId));
    }

    @Nullable
    public static LootCategory resolveCategory(@Nullable String categoryId) {
        if (categoryId == null || categoryId.isBlank()) {
            return null;
        }
        String norm = categoryId.trim().toLowerCase(Locale.ROOT);
        if ("sword".equals(norm) || "heavy_weapon".equals(norm)) {
            return Apoth.LootCategories.MELEE_WEAPON;
        }
        if ("pickaxe".equals(norm) || "shovel".equals(norm)) {
            return Apoth.LootCategories.BREAKER;
        }
        if ("crossbow".equals(norm)) {
            return Apoth.LootCategories.BOW;
        }
        ResourceLocation id = norm.contains(":") ? ResourceLocation.parse(norm) : Apotheosis.loc(norm);
        return Apoth.BuiltInRegs.LOOT_CATEGORY.get(id);
    }

    @Nullable
    public static WorldTier resolveWorldTier(@Nullable String tierName) {
        if (tierName == null || tierName.isBlank()) {
            return null;
        }
        String norm = tierName.trim().toLowerCase(Locale.ROOT);
        if (norm.contains(":")) {
            norm = norm.substring(norm.indexOf(':') + 1);
        }
        for (WorldTier tier : WorldTier.values()) {
            if (tier.getSerializedName().equalsIgnoreCase(norm) || tier.name().equalsIgnoreCase(norm)) {
                return tier;
            }
        }
        return null;
    }

    // ==================== 稀有度与词条 ====================

    @Nullable
    public static String getRarity(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        DynamicHolder<LootRarity> holder = AffixHelper.getRarity(stack);
        return holder.isBound() ? holder.getId().toString() : null;
    }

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

    public static List<String> getAllRarities() {
        List<String> out = new ArrayList<>();
        for (LootRarity rarity : RarityRegistry.getSortedRarities()) {
            ResourceLocation key = RarityRegistry.INSTANCE.getKey(rarity);
            if (key != null) {
                out.add(key.toString());
            }
        }
        return out;
    }

    @Nullable
    public static Item getRarityMaterial(String rarityId) {
        LootRarity rarity = resolveRarity(rarityId);
        return rarity != null ? rarity.getMaterial() : null;
    }

    @Nullable
    public static String getMaterialRarity(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        DynamicHolder<LootRarity> holder = RarityRegistry.getMaterialRarity(stack.getItem());
        return holder.isBound() ? holder.getId().toString() : null;
    }

    public static boolean hasAffixes(ItemStack stack) {
        return stack != null && !stack.isEmpty() && AffixHelper.hasAffixes(stack);
    }

    public static Map<String, Float> getAffixes(ItemStack stack) {
        Map<String, Float> result = new LinkedHashMap<>();
        if (stack == null || stack.isEmpty()) {
            return result;
        }
        for (Map.Entry<DynamicHolder<Affix>, AffixInstance> entry : AffixHelper.getAffixes(stack).entrySet()) {
            if (entry.getKey().isBound()) {
                result.put(entry.getKey().getId().toString(), entry.getValue().level());
            }
        }
        return result;
    }

    public static float getAffixLevel(ItemStack stack, String affixId) {
        if (stack == null || stack.isEmpty() || affixId == null || affixId.isBlank()) {
            return -1F;
        }
        ResourceLocation rl = parseApothId(affixId);
        for (Map.Entry<DynamicHolder<Affix>, AffixInstance> entry : AffixHelper.getAffixes(stack).entrySet()) {
            if (entry.getKey().getId().equals(rl)) {
                return entry.getValue().level();
            }
        }
        return -1F;
    }

    public static boolean applyAffix(ItemStack stack, String affixId, float level) {
        if (stack == null || stack.isEmpty() || affixId == null || affixId.isBlank()) {
            return false;
        }
        DynamicHolder<Affix> affix = AffixRegistry.INSTANCE.holder(parseApothId(affixId));
        if (!affix.isBound()) {
            return false;
        }
        DynamicHolder<LootRarity> rarity = AffixHelper.getRarity(stack);
        if (!rarity.isBound()) {
            List<LootRarity> sorted = RarityRegistry.getSortedRarities();
            if (sorted.isEmpty()) {
                return false;
            }
            LootRarity min = sorted.getFirst();
            AffixHelper.setRarity(stack, min);
            rarity = RarityRegistry.INSTANCE.holder(min);
        }
        AffixInstance inst = new AffixInstance(affix, Mth.clamp(level, 0F, Affix.MAX_LEVEL), rarity, stack);
        AffixHelper.applyAffix(stack, inst);
        return true;
    }

    public static boolean removeAffix(ItemStack stack, String affixId) {
        if (stack == null || stack.isEmpty() || affixId == null || affixId.isBlank()) {
            return false;
        }
        ResourceLocation rl = parseApothId(affixId);
        ItemAffixes current = stack.getOrDefault(Apoth.Components.AFFIXES, ItemAffixes.EMPTY);
        DynamicHolder<Affix> target = AffixRegistry.INSTANCE.holder(rl);
        if (!current.keySet().contains(target)) {
            return false;
        }
        AffixHelper.setAffixes(stack, current.toBuilder().remove(target).build());
        return true;
    }

    public static void clearAffixes(ItemStack stack, boolean clearRarity) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        AffixHelper.setAffixes(stack, ItemAffixes.EMPTY);
        if (clearRarity) {
            stack.remove(Apoth.Components.RARITY);
            stack.remove(Apoth.Components.AFFIX_NAME);
        }
    }

    public static void clearAffixes(ItemStack stack) {
        clearAffixes(stack, false);
    }

    public static List<String> getAllAffixes() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : AffixRegistry.INSTANCE.getKeys()) {
            out.add(id.toString());
        }
        out.sort(String::compareTo);
        return out;
    }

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

    public static Component getName(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Component.empty();
        }
        Component name = AffixHelper.getName(stack);
        return name != null ? name : Component.empty();
    }

    public static void setName(ItemStack stack, Component name) {
        if (stack != null && !stack.isEmpty() && name != null) {
            AffixHelper.setName(stack, name);
        }
    }

    public static void copyToProjectile(ItemStack weaponStack, Entity projectile) {
        if (weaponStack != null && !weaponStack.isEmpty() && projectile != null) {
            AffixHelper.copyToProjectile(weaponStack, projectile);
        }
    }

    // ==================== 1.21.1 新增：恶意印记与至高印记 ====================

    public static boolean canApplyMalice(ItemStack stack) {
        return stack != null && !stack.isEmpty() && AffixHelper.canApplyMalice(stack);
    }

    public static boolean isExtremelyMalicious(ItemStack stack) {
        return stack != null && !stack.isEmpty() && AffixHelper.isExtremelyMalicious(stack);
    }

    public static boolean applyMalice(Player player, ItemStack stack) {
        if (player == null || stack == null || stack.isEmpty() || !AffixHelper.canApplyMalice(stack)) {
            return false;
        }
        AffixHelper.applyMalice(player, stack);
        return true;
    }

    public static void applySupremacy(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            AffixHelper.applySupremacy(stack);
        }
    }

    // ==================== 1.21.1 新增：世界等级（WorldTier） ====================

    public static String getWorldTier(Player player) {
        return player != null ? WorldTier.getTier(player).getSerializedName() : WorldTier.HAVEN.getSerializedName();
    }

    public static boolean setWorldTier(Player player, String tierName) {
        WorldTier tier = resolveWorldTier(tierName);
        if (player == null || tier == null) {
            return false;
        }
        WorldTier.setTier(player, tier);
        return true;
    }

    public static boolean isWorldTierUnlocked(Player player, String tierName) {
        WorldTier tier = resolveWorldTier(tierName);
        return player != null && tier != null && WorldTier.isUnlocked(player, tier);
    }

    /**
     * 为玩家授予指定世界等级对应的解锁进度，使其立即解锁该世界等级。
     */
    public static boolean unlockWorldTier(Player player, String tierName) {
        WorldTier tier = resolveWorldTier(tierName);
        if (!(player instanceof ServerPlayer sp) || tier == null || sp.getServer() == null) {
            return false;
        }
        AdvancementHolder adv = sp.getServer().getAdvancements().get(tier.getUnlockAdvancement());
        if (adv == null) {
            return false;
        }
        AdvancementProgress progress = sp.getAdvancements().getOrStartProgress(adv);
        for (String criterion : progress.getRemainingCriteria()) {
            sp.getAdvancements().award(adv, criterion);
        }
        return true;
    }

    public static List<String> getAllWorldTiers() {
        List<String> out = new ArrayList<>();
        for (WorldTier tier : WorldTier.values()) {
            out.add(tier.getSerializedName());
        }
        return out;
    }

    // ==================== LootCategory 与词条装备生成 ====================

    public static LootCategory getCategory(ItemStack stack) {
        return stack == null || stack.isEmpty() ? Apoth.LootCategories.NONE : LootCategory.forItem(stack);
    }

    public static String getCategoryName(ItemStack stack) {
        ResourceLocation key = getCategory(stack).getKey();
        return key != null ? key.toString() : "apotheosis:none";
    }

    public static List<String> getAllCategories() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation key : Apoth.BuiltInRegs.LOOT_CATEGORY.keySet()) {
            out.add(key.toString());
        }
        out.sort(String::compareTo);
        return out;
    }

    public static ItemStack createLootItem(ItemStack stack, String rarityId, @Nullable RandomSource random) {
        if (stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        LootRarity rarity = resolveRarity(rarityId);
        if (rarity == null) {
            return stack.copy();
        }
        RandomSource rand = random != null ? random : RandomSource.create();
        return LootController.createLootItem(stack.copy(), rarity, GenContext.dummy(rand));
    }

    public static ItemStack createLootItem(ItemStack stack, String rarityId) {
        return createLootItem(stack, rarityId, null);
    }

    public static ItemStack createLootItemWithCategory(ItemStack stack, String categoryId, String rarityId, @Nullable RandomSource random) {
        if (stack == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        LootCategory cat = resolveCategory(categoryId);
        LootRarity rarity = resolveRarity(rarityId);
        if (cat == null || cat.isNone() || rarity == null) {
            return stack.copy();
        }
        RandomSource rand = random != null ? random : RandomSource.create();
        return LootController.createLootItem(stack.copy(), cat, rarity, GenContext.dummy(rand));
    }

    public static ItemStack createLootItemWithCategory(ItemStack stack, String categoryId, String rarityId) {
        return createLootItemWithCategory(stack, categoryId, rarityId, null);
    }

    public static ItemStack createRandomLootItem(Player player, @Nullable String rarityId) {
        if (player == null || player.level().isClientSide) {
            return ItemStack.EMPTY;
        }
        LootRarity rarity = resolveRarity(rarityId);
        return LootController.createRandomLootItem(GenContext.forPlayer(player), rarity);
    }

    public static ItemStack createRandomLootItem(Player player) {
        return createRandomLootItem(player, null);
    }

    // ==================== Boss（Invader）与精英怪（Elite） ====================

    @Nullable
    public static Mob spawnBoss(ServerLevel level, BlockPos pos, @Nullable String bossId, float luck, @Nullable String tierName) {
        if (level == null || pos == null) {
            return null;
        }
        WorldTier tier = resolveWorldTier(tierName);
        if (tier == null) {
            tier = WorldTier.HAVEN;
        }
        GenContext ctx = GenContext.standalone(level.getRandom(), tier, luck, level, pos);
        Invader def;
        if (bossId != null && !bossId.isBlank()) {
            def = InvaderRegistry.INSTANCE.getValue(parseApothId(bossId));
        } else {
            def = InvaderRegistry.INSTANCE.getRandomItem(ctx);
        }
        if (def == null) {
            return null;
        }
        Mob boss = def.createBoss(level, pos, ctx);
        level.addFreshEntityWithPassengers(boss);
        return boss;
    }

    @Nullable
    public static Mob spawnBoss(ServerLevel level, BlockPos pos, @Nullable String bossId, float luck) {
        return spawnBoss(level, pos, bossId, luck, null);
    }

    @Nullable
    public static Mob spawnBoss(ServerLevel level, BlockPos pos, @Nullable String bossId) {
        return spawnBoss(level, pos, bossId, 0F, null);
    }

    @Nullable
    public static Mob spawnBoss(ServerLevel level, BlockPos pos) {
        return spawnBoss(level, pos, null, 0F, null);
    }

    public static List<String> getAllBosses() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : InvaderRegistry.INSTANCE.getKeys()) {
            out.add(id.toString());
        }
        out.sort(String::compareTo);
        return out;
    }

    public static List<String> getAllMinibosses() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : EliteRegistry.INSTANCE.getKeys()) {
            out.add(id.toString());
        }
        out.sort(String::compareTo);
        return out;
    }

    // ==================== 药水护符（1.21.1 位于 apotheosis 模组内） ====================

    public static ItemStack createPotionCharm(String potionId, boolean enabled) {
        if (potionId == null || potionId.isBlank()) {
            return ItemStack.EMPTY;
        }
        Optional<Holder.Reference<Potion>> potion = BuiltInRegistries.POTION.getHolder(ResourceLocation.parse(potionId.trim()));
        if (potion.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = PotionContents.createItemStack(Apoth.Items.POTION_CHARM.value(), potion.get());
        stack.set(Apoth.Components.CHARM_ENABLED, enabled);
        return stack;
    }

    public static ItemStack createPotionCharm(String potionId) {
        return createPotionCharm(potionId, false);
    }

    public static ItemStack createCustomPotionCharm(String effectId, int durationTicks, int amplifier, boolean enabled) {
        if (effectId == null || effectId.isBlank()) {
            return ItemStack.EMPTY;
        }
        Optional<Holder.Reference<MobEffect>> effect = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(effectId.trim()));
        if (effect.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(Apoth.Items.POTION_CHARM.value());
        MobEffectInstance inst = new MobEffectInstance(effect.get(), Math.max(20, durationTicks), Math.max(0, amplifier));
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.empty(), List.of(inst)));
        stack.set(Apoth.Components.CHARM_ENABLED, enabled);
        return stack;
    }

    public static boolean isCharmEnabled(ItemStack stack) {
        return stack != null && !stack.isEmpty() && Boolean.TRUE.equals(stack.get(Apoth.Components.CHARM_ENABLED));
    }

    public static void setCharmEnabled(ItemStack stack, boolean enabled) {
        if (stack != null && !stack.isEmpty()) {
            stack.set(Apoth.Components.CHARM_ENABLED, enabled);
        }
    }
}
