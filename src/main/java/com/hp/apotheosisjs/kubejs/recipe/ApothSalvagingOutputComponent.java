package com.hp.apotheosisjs.kubejs.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hp.apotheosisjs.ApotheosisJS;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.latvian.mods.kubejs.plugin.builtin.wrapper.ItemWrapper;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.SimpleRecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.UniqueIdBuilder;
import dev.latvian.mods.kubejs.recipe.filter.RecipeMatchContext;
import dev.latvian.mods.kubejs.recipe.match.ItemMatch;
import dev.latvian.mods.kubejs.recipe.match.ReplacementMatchInfo;
import dev.latvian.mods.kubejs.util.JsonUtils;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * 神话拆解台单条输出配方组件（组件 ID：apotheosisjs:salvaging_output）：
 * 对应 SalvagingRecipe.OutputData（stack + min_count + max_count），支持 JS 简写字符串/ItemStack 或 {stack, min_count, max_count} 对象，并支持 replaceOutput。
 */
public final class ApothSalvagingOutputComponent extends SimpleRecipeComponent<ApothSalvagingOutputComponent.Entry> {

    public record Entry(ItemStack stack, int minCount, int maxCount) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                ItemStack.CODEC.fieldOf("stack").forGetter(Entry::stack),
                Codec.intRange(0, 99).fieldOf("min_count").forGetter(Entry::minCount),
                Codec.intRange(1, 99).fieldOf("max_count").forGetter(Entry::maxCount)
        ).apply(inst, Entry::new));
    }

    public static final TypeInfo TYPE_INFO = TypeInfo.of(Entry.class);

    public static final ResourceKey<RecipeComponentType<?>> TYPE = RecipeComponentType.key(
            Identifier.fromNamespaceAndPath(ApotheosisJS.MOD_ID, "salvaging_output")
    );

    public static final ApothSalvagingOutputComponent INSTANCE = new ApothSalvagingOutputComponent();

    public ApothSalvagingOutputComponent() {
        super(TYPE, Entry.CODEC, TYPE_INFO);
    }

    @Override
    public boolean hasPriority(RecipeMatchContext cx, Object from) {
        return from instanceof Entry || ItemWrapper.isItemStackLike(from);
    }

    @Override
    public Entry wrap(RecipeScriptContext cx, Object from) {
        if (from instanceof Entry entry) {
            return entry;
        }
        if (from instanceof Map<?, ?> map) {
            Object rawStack = map.containsKey("stack") ? map.get("stack") : map.get("item");
            ItemStack stack = ItemWrapper.wrap(cx.cx(), rawStack);
            int count = Math.max(1, stack.getCount());
            int min = toInt(map.containsKey("min_count") ? map.get("min_count") : map.get("min"), 0);
            int max = toInt(map.containsKey("max_count") ? map.get("max_count") : map.get("max"), Math.max(1, count));
            ItemStack single = stack.copy();
            single.setCount(1);
            return new Entry(single, Math.max(0, min), Math.max(Math.max(1, min), max));
        }
        if (from instanceof JsonObject obj) {
            JsonElement rawStack = obj.has("stack") ? obj.get("stack") : obj.get("item");
            ItemStack stack = ItemWrapper.wrap(cx.cx(), rawStack);
            int min = obj.has("min_count") ? obj.get("min_count").getAsInt() : (obj.has("min") ? obj.get("min").getAsInt() : 0);
            int max = obj.has("max_count") ? obj.get("max_count").getAsInt() : (obj.has("max") ? obj.get("max").getAsInt() : Math.max(1, stack.getCount()));
            ItemStack single = stack.copy();
            single.setCount(1);
            return new Entry(single, Math.max(0, min), Math.max(Math.max(1, min), max));
        }
        // 直接传物品字符串或 ItemStack（例如 '2x minecraft:iron_ingot'）时自动按 count 生成 min=0, max=count
        ItemStack stack = ItemWrapper.wrap(cx.cx(), from);
        if (stack.isEmpty()) {
            JsonElement el = JsonUtils.of(cx.cx(), from);
            if (el != null && el.isJsonObject()) {
                return wrap(cx, el.getAsJsonObject());
            }
        }
        int max = Math.max(1, stack.getCount());
        ItemStack single = stack.copy();
        single.setCount(1);
        return new Entry(single, 0, max);
    }

    @Override
    public boolean matches(RecipeMatchContext cx, Entry value, ReplacementMatchInfo match) {
        return match.match() instanceof ItemMatch itemMatch && itemMatch.matches(cx, value.stack(), match.exact());
    }

    @Override
    public Entry replace(RecipeScriptContext cx, Entry original, ReplacementMatchInfo match, Object with) {
        if (!matches(cx, original, match)) {
            return original;
        }
        if (with instanceof Entry replacement) {
            return replacement;
        }
        ItemStack newStack = ItemWrapper.wrap(cx.cx(), with);
        if (newStack.isEmpty()) {
            return original;
        }
        ItemStack single = newStack.copy();
        single.setCount(1);
        return new Entry(single, original.minCount(), original.maxCount());
    }

    @Override
    public boolean isEmpty(Entry value) {
        return value == null || value.stack().isEmpty();
    }

    @Override
    public void buildUniqueId(UniqueIdBuilder builder, Entry value) {
        if (!isEmpty(value)) {
            builder.append(BuiltInRegistries.ITEM.getKey(value.stack().getItem()));
        }
    }

    private static int toInt(Object obj, int def) {
        if (obj instanceof Number n) {
            return n.intValue();
        }
        if (obj != null) {
            try {
                return Integer.parseInt(String.valueOf(obj).trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return def;
    }
}
