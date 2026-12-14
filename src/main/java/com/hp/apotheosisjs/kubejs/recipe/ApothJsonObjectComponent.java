package com.hp.apotheosisjs.kubejs.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hp.apotheosisjs.ApotheosisJS;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.SimpleRecipeComponent;
import dev.latvian.mods.kubejs.util.JsonUtils;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/**
 * 通用 JSON 对象配方组件（组件 ID：apotheosisjs:json_object）：
 * 用于透传附魔注魔条件（requirements/max_requirements）和刷怪笼改造项（stat_changes）等复杂嵌套 JSON 结构。
 */
public final class ApothJsonObjectComponent extends SimpleRecipeComponent<JsonObject> {
    public static final Codec<JsonObject> CODEC = Codec.PASSTHROUGH.comapFlatMap(
            dynamic -> {
                JsonElement el = dynamic.convert(JsonOps.INSTANCE).getValue();
                if (el != null && el.isJsonObject()) {
                    return DataResult.success(el.getAsJsonObject());
                }
                return DataResult.error(() -> "Expected a JSON object, got: " + el);
            },
            obj -> new Dynamic<>(JsonOps.INSTANCE, obj)
    );

    public static final TypeInfo TYPE_INFO = TypeInfo.of(JsonObject.class);

    public static final ResourceKey<RecipeComponentType<?>> TYPE = RecipeComponentType.key(
            Identifier.fromNamespaceAndPath(ApotheosisJS.MOD_ID, "json_object")
    );

    public static final ApothJsonObjectComponent INSTANCE = new ApothJsonObjectComponent();

    public ApothJsonObjectComponent() {
        super(TYPE, CODEC, TYPE_INFO);
    }

    @Override
    public JsonObject wrap(RecipeScriptContext cx, Object from) {
        if (from instanceof JsonObject obj) {
            return obj.deepCopy();
        }
        JsonElement el = JsonUtils.of(cx.cx(), from);
        if (el != null && el.isJsonObject()) {
            return el.getAsJsonObject();
        }
        return new JsonObject();
    }

    @Override
    public boolean allowEmpty() {
        return true;
    }

    @Override
    public boolean isEmpty(JsonObject value) {
        return value == null || value.isEmpty();
    }
}
