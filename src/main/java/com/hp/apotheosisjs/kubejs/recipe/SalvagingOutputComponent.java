package com.hp.apotheosisjs.kubejs.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.latvian.mods.kubejs.item.OutputItem;
import dev.latvian.mods.kubejs.recipe.ItemMatch;
import dev.latvian.mods.kubejs.recipe.OutputReplacement;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.ReplacementMatch;
import dev.latvian.mods.kubejs.recipe.component.ComponentRole;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * 拆解台输出项组件（对应 SalvagingRecipe.OutputData）：
 * 支持对象格式 {stack/item, min_count/min, max_count/max} 以及 "2x minecraft:iron_ingot" 等 KubeJS 产物简写。
 */
public final class SalvagingOutputComponent implements RecipeComponent<SalvagingOutputComponent.SalvageOutput> {
    public static final SalvagingOutputComponent INSTANCE = new SalvagingOutputComponent();

    public record SalvageOutput(OutputItem output, int minCount, int maxCount) {
    }

    private SalvagingOutputComponent() {
    }

    @Override
    public ComponentRole role() {
        return ComponentRole.OUTPUT;
    }

    @Override
    public String componentType() {
        return "apotheosis:salvaging_output";
    }

    @Override
    public Class<?> componentClass() {
        return SalvageOutput.class;
    }

    @Override
    public JsonElement write(RecipeJS recipe, SalvageOutput value) {
        JsonObject root = new JsonObject();
        if (value == null || value.output() == null || value.output().isEmpty()) {
            return root;
        }
        ItemStack stack = value.output().item;
        JsonObject stackObj = new JsonObject();
        stackObj.addProperty("item", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        if (stack.getCount() > 1) {
            stackObj.addProperty("count", stack.getCount());
        }
        if (stack.hasTag() && stack.getTag() != null) {
            stackObj.addProperty("nbt", stack.getTag().toString());
        }
        root.add("stack", stackObj);
        root.addProperty("min_count", Math.max(0, Math.min(64, value.minCount())));
        root.addProperty("max_count", Math.max(value.minCount(), Math.min(64, value.maxCount())));
        return root;
    }

    @Override
    public SalvageOutput read(RecipeJS recipe, Object from) {
        if (from instanceof SalvageOutput so) {
            return so;
        }
        if (from instanceof JsonObject json && (json.has("stack") || json.has("min_count") || json.has("max_count") || json.has("min") || json.has("max"))) {
            JsonElement stackEl = json.has("stack") ? json.get("stack") : json;
            OutputItem out = OutputItem.of(stackEl);
            int baseCount = Math.max(1, out.item.getCount());
            int min = json.has("min_count") ? json.get("min_count").getAsInt() : (json.has("min") ? json.get("min").getAsInt() : baseCount);
            int max = json.has("max_count") ? json.get("max_count").getAsInt() : (json.has("max") ? json.get("max").getAsInt() : Math.max(min, baseCount));
            ItemStack single = out.item.copy();
            single.setCount(1);
            return new SalvageOutput(OutputItem.of(single, Double.NaN), Math.max(0, min), Math.max(min, max));
        }
        if (from instanceof Map<?, ?> map && (map.containsKey("stack") || map.containsKey("min_count") || map.containsKey("max_count") || map.containsKey("min") || map.containsKey("max"))) {
            Object rawStack = map.containsKey("stack") ? map.get("stack") : map.get("item");
            OutputItem out = OutputItem.of(rawStack);
            int baseCount = Math.max(1, out.item.getCount());
            int min = getInt(map, "min_count", getInt(map, "min", baseCount));
            int max = getInt(map, "max_count", getInt(map, "max", Math.max(min, baseCount)));
            ItemStack single = out.item.copy();
            single.setCount(1);
            return new SalvageOutput(OutputItem.of(single, Double.NaN), Math.max(0, min), Math.max(min, max));
        }
        OutputItem out = OutputItem.of(from);
        int count = Math.max(1, out.item.getCount());
        ItemStack single = out.item.copy();
        single.setCount(1);
        return new SalvageOutput(OutputItem.of(single, Double.NaN), count, count);
    }

    @Override
    public boolean isOutput(RecipeJS recipe, SalvageOutput value, ReplacementMatch match) {
        return value != null && value.output() != null && !value.output().isEmpty()
                && match instanceof ItemMatch itemMatch && itemMatch.contains(value.output().item);
    }

    @Override
    public SalvageOutput replaceOutput(RecipeJS recipe, SalvageOutput original, ReplacementMatch match, OutputReplacement with) {
        if (!isOutput(recipe, original, match)) {
            return original;
        }
        OutputItem replaced = OutputItem.of(with.replaceOutput(recipe, match, with));
        if (replaced.isEmpty()) {
            return original;
        }
        ItemStack single = replaced.item.copy();
        single.setCount(1);
        return new SalvageOutput(OutputItem.of(single, Double.NaN), original.minCount(), original.maxCount());
    }

    private static int getInt(Map<?, ?> map, String key, int fallback) {
        Object v = map.get(key);
        if (v instanceof Number n) {
            return n.intValue();
        }
        if (v != null) {
            try {
                return Integer.parseInt(String.valueOf(v));
            } catch (NumberFormatException ignored) {
            }
        }
        return fallback;
    }

    @Override
    public String toString() {
        return "apotheosis:salvaging_output";
    }
}
