package com.hp.apotheosisjs.kubejs.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.latvian.mods.kubejs.item.InputItem;
import dev.latvian.mods.kubejs.recipe.InputReplacement;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.ReplacementMatch;
import dev.latvian.mods.kubejs.recipe.component.ComponentRole;
import dev.latvian.mods.kubejs.recipe.component.ItemComponents;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;

import java.util.Map;

/**
 * 兼容 Apotheosis 自定义 Forge Ingredient（如 apotheosis:affix_item、apotheosis:gem）的输入组件：
 * 遇到带 "type" 字段的自定义 Ingredient 时无损保留原 JSON，避免 KubeJS 报 "Ingredient can't be empty" 警告；
 * 普通物品/标签仍完全委托标准 ItemComponents.INPUT 处理。
 */
public final class ApothIngredientComponent implements RecipeComponent<Object> {
    public static final ApothIngredientComponent INSTANCE = new ApothIngredientComponent();

    private ApothIngredientComponent() {
    }

    @Override
    public ComponentRole role() {
        return ComponentRole.INPUT;
    }

    @Override
    public String componentType() {
        return "apotheosis:ingredient";
    }

    @Override
    public Class<?> componentClass() {
        return Object.class;
    }

    @Override
    public JsonElement write(RecipeJS recipe, Object value) {
        if (value instanceof JsonObject json) {
            return json;
        }
        if (value instanceof InputItem input) {
            return ItemComponents.INPUT.write(recipe, input);
        }
        return ItemComponents.INPUT.write(recipe, InputItem.EMPTY);
    }

    @Override
    public Object read(RecipeJS recipe, Object from) {
        if (from instanceof JsonObject json && json.has("type")) {
            return json.deepCopy();
        }
        if (from instanceof Map<?, ?> map && map.containsKey("type")) {
            return ApothJsonObjectComponent.mapToJson(map);
        }
        return ItemComponents.INPUT.read(recipe, from);
    }

    @Override
    public boolean isInput(RecipeJS recipe, Object value, ReplacementMatch match) {
        return value instanceof InputItem input && ItemComponents.INPUT.isInput(recipe, input, match);
    }

    @Override
    public Object replaceInput(RecipeJS recipe, Object original, ReplacementMatch match, InputReplacement with) {
        if (original instanceof InputItem input) {
            return ItemComponents.INPUT.replaceInput(recipe, input, match, with);
        }
        return original;
    }

    @Override
    public String toString() {
        return "apotheosis:ingredient";
    }
}
