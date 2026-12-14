package com.hp.apotheosisjs.kubejs.event;

import com.hp.apotheosisjs.ApotheosisJS;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.shadowsoffire.apotheosis.adventure.loot.LootCategory;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * LootCategory 启动期注册与热重载覆盖事件：
 * 允许整合包作者用 KubeJS 注册新的神话词条分类或覆盖外部模组装备的分类判定。
 */
public final class LootCategoryEventJS {
    private static final Map<ResourceLocation, LootCategory> STARTUP_ITEM_OVERRIDES = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, LootCategory> SERVER_ITEM_OVERRIDES = new ConcurrentHashMap<>();
    private static final List<TagRule> STARTUP_TAG_OVERRIDES = new CopyOnWriteArrayList<>();
    private static final List<TagRule> SERVER_TAG_OVERRIDES = new CopyOnWriteArrayList<>();
    private static final List<PredicateRule> STARTUP_PREDICATE_OVERRIDES = new CopyOnWriteArrayList<>();
    private static final List<PredicateRule> SERVER_PREDICATE_OVERRIDES = new CopyOnWriteArrayList<>();

    private record TagRule(TagKey<Item> tag, LootCategory category) {
    }

    private record PredicateRule(Predicate<ItemStack> predicate, LootCategory category) {
    }

    private LootCategoryEventJS() {
    }

    public static void clearServerOverrides() {
        SERVER_ITEM_OVERRIDES.clear();
        SERVER_TAG_OVERRIDES.clear();
        SERVER_PREDICATE_OVERRIDES.clear();
    }

    /**
     * 在 LootCategory.forItem 头部由 Mixin 调用的高速覆盖查询。
     */
    @Nullable
    public static LootCategory resolveOverride(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (itemId != null) {
            LootCategory cat = SERVER_ITEM_OVERRIDES.get(itemId);
            if (cat != null) {
                return cat;
            }
            cat = STARTUP_ITEM_OVERRIDES.get(itemId);
            if (cat != null) {
                return cat;
            }
        }
        for (TagRule rule : SERVER_TAG_OVERRIDES) {
            if (stack.is(rule.tag())) {
                return rule.category();
            }
        }
        for (TagRule rule : STARTUP_TAG_OVERRIDES) {
            if (stack.is(rule.tag())) {
                return rule.category();
            }
        }
        for (PredicateRule rule : SERVER_PREDICATE_OVERRIDES) {
            if (safeTest(rule.predicate(), stack)) {
                return rule.category();
            }
        }
        for (PredicateRule rule : STARTUP_PREDICATE_OVERRIDES) {
            if (safeTest(rule.predicate(), stack)) {
                return rule.category();
            }
        }
        return null;
    }

    private static boolean safeTest(Predicate<ItemStack> predicate, ItemStack stack) {
        try {
            return predicate.test(stack);
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] LootCategory predicate threw an exception", t);
            return false;
        }
    }

    private static EquipmentSlot[] parseSlots(List<String> slotNames) {
        List<EquipmentSlot> out = new ArrayList<>();
        if (slotNames != null) {
            for (String raw : slotNames) {
                if (raw == null || raw.isBlank()) {
                    continue;
                }
                String norm = raw.trim().toLowerCase(Locale.ROOT);
                switch (norm) {
                    case "mainhand", "main_hand" -> out.add(EquipmentSlot.MAINHAND);
                    case "offhand", "off_hand" -> out.add(EquipmentSlot.OFFHAND);
                    case "head", "helmet" -> out.add(EquipmentSlot.HEAD);
                    case "chest", "chestplate" -> out.add(EquipmentSlot.CHEST);
                    case "legs", "leggings" -> out.add(EquipmentSlot.LEGS);
                    case "feet", "boots" -> out.add(EquipmentSlot.FEET);
                    default -> ApotheosisJS.LOGGER.warn("[ApotheosisJS] Unknown EquipmentSlot '{}' in LootCategory registration", raw);
                }
            }
        }
        return out.toArray(EquipmentSlot[]::new);
    }

    /**
     * 启动期事件：注册新的 LootCategory。
     */
    public static class Register extends EventJS {
        /**
         * 注册新分类并插在指定参考分类之前（beforeCategoryId 为 null 时自动插在 NONE 之前）。
         */
        @Nullable
        public LootCategory register(String name, List<String> slots, Predicate<ItemStack> validator, @Nullable String beforeCategoryId) {
            if (name == null || name.isBlank() || validator == null) {
                return null;
            }
            String cleanName = name.trim();
            LootCategory existing = LootCategory.byId(cleanName);
            if (existing != null) {
                ApotheosisJS.LOGGER.warn("[ApotheosisJS] LootCategory '{}' is already registered, skipping duplicate.", cleanName);
                return existing;
            }
            LootCategory orderRef = beforeCategoryId != null && !beforeCategoryId.isBlank()
                    ? LootCategory.byId(beforeCategoryId.trim())
                    : LootCategory.NONE;
            if (orderRef == null) {
                orderRef = LootCategory.NONE;
            }
            Predicate<ItemStack> safePred = stack -> safeTest(validator, stack);
            return LootCategory.register(orderRef, cleanName, safePred, parseSlots(slots));
        }

        @Nullable
        public LootCategory register(String name, List<String> slots, Predicate<ItemStack> validator) {
            return register(name, slots, validator, null);
        }
    }

    /**
     * 启动期或服务端重载期事件：按物品 ID、物品标签或自定义谓词覆盖 LootCategory.forItem 判定。
     */
    public static class Override extends EventJS {
        private final boolean serverSide;

        public Override(boolean serverSide) {
            this.serverSide = serverSide;
        }

        /**
         * 按物品 ID 指定分类（传 "none" 可显式禁用某物品获得神话词条与孔位）。
         */
        public void setItem(String itemId, String categoryId) {
            LootCategory cat = resolveCategory(categoryId);
            if (itemId == null || itemId.isBlank() || cat == null) {
                return;
            }
            ResourceLocation rl = new ResourceLocation(itemId.trim());
            (serverSide ? SERVER_ITEM_OVERRIDES : STARTUP_ITEM_OVERRIDES).put(rl, cat);
        }

        /**
         * 禁止某物品被识别为任何词条装备（等价于 setItem(itemId, "none")）。
         */
        public void disableItem(String itemId) {
            setItem(itemId, "none");
        }

        /**
         * 按物品标签指定分类（标签字符串允许带或不带 '#' 前缀）。
         */
        public void setTag(String tagId, String categoryId) {
            LootCategory cat = resolveCategory(categoryId);
            if (tagId == null || tagId.isBlank() || cat == null) {
                return;
            }
            String clean = tagId.trim();
            if (clean.startsWith("#")) {
                clean = clean.substring(1);
            }
            TagKey<Item> key = TagKey.create(Registries.ITEM, new ResourceLocation(clean));
            (serverSide ? SERVER_TAG_OVERRIDES : STARTUP_TAG_OVERRIDES).add(new TagRule(key, cat));
        }

        /**
         * 通过自定义谓词动态判定物品分类（适合按攻击力/攻速/NBT 自动归类）。
         */
        public void setPredicate(Predicate<ItemStack> predicate, String categoryId) {
            LootCategory cat = resolveCategory(categoryId);
            if (predicate == null || cat == null) {
                return;
            }
            (serverSide ? SERVER_PREDICATE_OVERRIDES : STARTUP_PREDICATE_OVERRIDES).add(new PredicateRule(predicate, cat));
        }

        @Nullable
        private static LootCategory resolveCategory(@Nullable String categoryId) {
            if (categoryId == null || categoryId.isBlank()) {
                return null;
            }
            LootCategory cat = LootCategory.byId(categoryId.trim());
            if (cat == null) {
                ApotheosisJS.LOGGER.warn("[ApotheosisJS] Unknown LootCategory '{}' in lootCategoryOverride.", categoryId);
            }
            return cat;
        }
    }
}
