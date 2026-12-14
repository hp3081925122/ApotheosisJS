package com.hp.apotheosisjs.kubejs.event;

import com.hp.apotheosisjs.ApotheosisJS;
import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * LootCategory 启动期注册与热重载覆盖事件（不直接引用 apotheosis 类，确保软依赖隔离）：
 * 启动期收集待注册分类，由 ApotheosisBridge 在 NeoForge RegisterEvent 中写入 Apoth.BuiltInRegs.LOOT_CATEGORY。
 */
public final class LootCategoryEventJS {

    public record PendingCategory(ResourceLocation id, List<String> slots, Predicate<ItemStack> validator, int priority) {
    }

    public record TagRule(TagKey<Item> tag, String categoryId) {
    }

    public record PredicateRule(Predicate<ItemStack> predicate, String categoryId) {
    }

    private static final List<PendingCategory> PENDING_CATEGORIES = new CopyOnWriteArrayList<>();

    private static final Map<ResourceLocation, String> STARTUP_ITEM_OVERRIDES = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, String> SERVER_ITEM_OVERRIDES = new ConcurrentHashMap<>();
    private static final List<TagRule> STARTUP_TAG_OVERRIDES = new CopyOnWriteArrayList<>();
    private static final List<TagRule> SERVER_TAG_OVERRIDES = new CopyOnWriteArrayList<>();
    private static final List<PredicateRule> STARTUP_PREDICATE_OVERRIDES = new CopyOnWriteArrayList<>();
    private static final List<PredicateRule> SERVER_PREDICATE_OVERRIDES = new CopyOnWriteArrayList<>();

    private LootCategoryEventJS() {
    }

    public static List<PendingCategory> getPendingCategories() {
        return Collections.unmodifiableList(PENDING_CATEGORIES);
    }

    public static void clearServerOverrides() {
        SERVER_ITEM_OVERRIDES.clear();
        SERVER_TAG_OVERRIDES.clear();
        SERVER_PREDICATE_OVERRIDES.clear();
    }

    /**
     * 高速查询物品是否命中脚本覆盖规则，返回目标分类 ID 字符串（未命中返回 null）。
     */
    @Nullable
    public static String resolveOverrideId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (itemId != null) {
            String cat = SERVER_ITEM_OVERRIDES.get(itemId);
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
                return rule.categoryId();
            }
        }
        for (TagRule rule : STARTUP_TAG_OVERRIDES) {
            if (stack.is(rule.tag())) {
                return rule.categoryId();
            }
        }
        for (PredicateRule rule : SERVER_PREDICATE_OVERRIDES) {
            if (safeTest(rule.predicate(), stack)) {
                return rule.categoryId();
            }
        }
        for (PredicateRule rule : STARTUP_PREDICATE_OVERRIDES) {
            if (safeTest(rule.predicate(), stack)) {
                return rule.categoryId();
            }
        }
        return null;
    }

    public static boolean safeTest(Predicate<ItemStack> predicate, ItemStack stack) {
        try {
            return predicate.test(stack);
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] LootCategory predicate threw an exception", t);
            return false;
        }
    }

    /**
     * 启动期事件：注册新的 LootCategory（优先级越小越靠前，原版分类默认 1000，NONE 为 Integer.MAX_VALUE）。
     */
    public static class Register implements KubeEvent {
        public void register(String name, List<String> slots, Predicate<ItemStack> validator, int priority) {
            if (name == null || name.isBlank() || validator == null) {
                return;
            }
            String trimmed = name.trim();
            ResourceLocation id = trimmed.contains(":")
                    ? ResourceLocation.parse(trimmed)
                    : ResourceLocation.fromNamespaceAndPath("apotheosis", trimmed);
            List<String> slotCopy = slots != null ? new ArrayList<>(slots) : List.of("mainhand");
            PENDING_CATEGORIES.add(new PendingCategory(id, slotCopy, stack -> safeTest(validator, stack), priority));
        }

        public void register(String name, List<String> slots, Predicate<ItemStack> validator) {
            register(name, slots, validator, 500);
        }

        /**
         * 兼容 1.20.1 签名：第四个参数传参考分类名时默认以高优先级（500）插入原版分类之前。
         */
        public void register(String name, List<String> slots, Predicate<ItemStack> validator, @Nullable String beforeCategoryId) {
            register(name, slots, validator, beforeCategoryId != null && !beforeCategoryId.isBlank() ? 400 : 500);
        }
    }

    /**
     * 启动期或服务端重载期事件：按物品 ID、物品标签或自定义谓词覆盖 LootCategory.forItem 判定。
     */
    public static class Override implements KubeEvent {
        private final boolean serverSide;

        public Override(boolean serverSide) {
            this.serverSide = serverSide;
        }

        public void setItem(String itemId, String categoryId) {
            if (itemId == null || itemId.isBlank() || categoryId == null || categoryId.isBlank()) {
                return;
            }
            ResourceLocation rl = ResourceLocation.parse(itemId.trim());
            (serverSide ? SERVER_ITEM_OVERRIDES : STARTUP_ITEM_OVERRIDES).put(rl, categoryId.trim());
        }

        public void disableItem(String itemId) {
            setItem(itemId, "apotheosis:none");
        }

        public void setTag(String tagId, String categoryId) {
            if (tagId == null || tagId.isBlank() || categoryId == null || categoryId.isBlank()) {
                return;
            }
            String clean = tagId.trim();
            if (clean.startsWith("#")) {
                clean = clean.substring(1);
            }
            TagKey<Item> key = TagKey.create(Registries.ITEM, ResourceLocation.parse(clean));
            (serverSide ? SERVER_TAG_OVERRIDES : STARTUP_TAG_OVERRIDES).add(new TagRule(key, categoryId.trim()));
        }

        public void setPredicate(Predicate<ItemStack> predicate, String categoryId) {
            if (predicate == null || categoryId == null || categoryId.isBlank()) {
                return;
            }
            (serverSide ? SERVER_PREDICATE_OVERRIDES : STARTUP_PREDICATE_OVERRIDES).add(new PredicateRule(predicate, categoryId.trim()));
        }
    }
}
