package com.hp.apotheosisjs.kubejs.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.component.ComponentRole;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;

import java.util.Map;

/**
 * 通用 JsonObject 配方组件：
 * 用于附魔台灌注属性要求（requirements / max_requirements）与刷怪笼属性修改项（stat_changes）。
 */
public final class ApothJsonObjectComponent implements RecipeComponent<JsonObject> {
    public static final ApothJsonObjectComponent INSTANCE = new ApothJsonObjectComponent();

    private ApothJsonObjectComponent() {
    }

    @Override
    public ComponentRole role() {
        return ComponentRole.OTHER;
    }

    @Override
    public String componentType() {
        return "apotheosis:json_object";
    }

    @Override
    public Class<?> componentClass() {
        return JsonObject.class;
    }

    @Override
    public JsonElement write(RecipeJS recipe, JsonObject value) {
        return value == null ? new JsonObject() : value;
    }

    @Override
    public JsonObject read(RecipeJS recipe, Object from) {
        if (from == null) {
            return new JsonObject();
        }
        if (from instanceof JsonObject obj) {
            return obj.deepCopy();
        }
        if (from instanceof Map<?, ?> map) {
            return mapToJson(map);
        }
        return new JsonObject();
    }

    public static JsonObject mapToJson(Map<?, ?> map) {
        JsonObject obj = new JsonObject();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            obj.add(String.valueOf(entry.getKey()), toJsonElement(entry.getValue()));
        }
        return obj;
    }

    public static JsonElement toJsonElement(Object val) {
        if (val == null) {
            return JsonNull.INSTANCE;
        }
        if (val instanceof JsonElement je) {
            return je;
        }
        if (val instanceof Boolean b) {
            return new JsonPrimitive(b);
        }
        if (val instanceof Number n) {
            return new JsonPrimitive(n);
        }
        if (val instanceof CharSequence cs) {
            return new JsonPrimitive(cs.toString());
        }
        if (val instanceof Map<?, ?> map) {
            return mapToJson(map);
        }
        if (val instanceof Iterable<?> it) {
            JsonArray arr = new JsonArray();
            for (Object e : it) {
                arr.add(toJsonElement(e));
            }
            return arr;
        }
        return new JsonPrimitive(String.valueOf(val));
    }

    @Override
    public String toString() {
        return "apotheosis:json_object";
    }
}
