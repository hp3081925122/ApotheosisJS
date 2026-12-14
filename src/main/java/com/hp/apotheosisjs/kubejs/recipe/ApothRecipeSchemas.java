package com.hp.apotheosisjs.kubejs.recipe;

import com.google.gson.JsonObject;
import dev.latvian.mods.kubejs.item.InputItem;
import dev.latvian.mods.kubejs.item.OutputItem;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.BooleanComponent;
import dev.latvian.mods.kubejs.recipe.component.ItemComponents;
import dev.latvian.mods.kubejs.recipe.component.NumberComponent;
import dev.latvian.mods.kubejs.recipe.component.StringComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeNamespace;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RegisterRecipeSchemasEvent;

import java.util.Arrays;
import java.util.Map;

/**
 * Apotheosis 1.20.1 全套 7 种配方 KubeJS 6 Schema 注册表：
 * 覆盖 enchanting、keep_nbt_enchanting、fletching、salvaging、reforging、spawner_modifier、add_sockets。
 */
public final class ApothRecipeSchemas {
    // 附魔台灌注配方键
    private static final RecipeKey<OutputItem> ENCH_RESULT = ItemComponents.OUTPUT.key("result");
    private static final RecipeKey<InputItem> ENCH_INPUT = ItemComponents.INPUT.key("input");
    private static final RecipeKey<JsonObject> ENCH_REQUIREMENTS = ApothJsonObjectComponent.INSTANCE.key("requirements")
            .optional(new JsonObject()).alwaysWrite();
    private static final RecipeKey<JsonObject> ENCH_MAX_REQUIREMENTS = ApothJsonObjectComponent.INSTANCE.key("max_requirements")
            .optional((JsonObject) null).exclude();

    // 制箭台配方键
    private static final RecipeKey<OutputItem> FLETCH_RESULT = ItemComponents.OUTPUT.key("result");
    private static final RecipeKey<InputItem[]> FLETCH_INGREDIENTS = ItemComponents.INPUT_ARRAY.key("ingredients");

    // 拆解台配方键（输入兼容 apotheosis:affix_item / apotheosis:gem 等自定义 Forge Ingredient）
    private static final RecipeKey<SalvagingOutputComponent.SalvageOutput[]> SALVAGE_OUTPUTS =
            SalvagingOutputComponent.INSTANCE.asArray().key("outputs");
    private static final RecipeKey<Object> SALVAGE_INPUT = ApothIngredientComponent.INSTANCE.key("input");

    // 重铸台配方键
    private static final RecipeKey<String> REFORGE_RARITY = StringComponent.ANY.key("rarity");
    private static final RecipeKey<Integer> REFORGE_MAT_COST = NumberComponent.intRange(0, Integer.MAX_VALUE).key("material_cost");
    private static final RecipeKey<Integer> REFORGE_SIGIL_COST = NumberComponent.intRange(0, Integer.MAX_VALUE).key("sigil_cost");
    private static final RecipeKey<Integer> REFORGE_LEVEL_COST = NumberComponent.intRange(0, Integer.MAX_VALUE).key("level_cost");

    // 刷怪笼改造配方键
    private static final RecipeKey<InputItem> SPAWNER_MAINHAND = ItemComponents.INPUT.key("mainhand");
    private static final RecipeKey<JsonObject[]> SPAWNER_STAT_CHANGES = ApothJsonObjectComponent.INSTANCE.asArray().key("stat_changes");
    private static final RecipeKey<InputItem> SPAWNER_OFFHAND = ItemComponents.INPUT.key("offhand").optional(InputItem.EMPTY).exclude();
    private static final RecipeKey<Boolean> SPAWNER_CONSUMES_OFFHAND = BooleanComponent.BOOLEAN.key("consumes_offhand").optional(false).alwaysWrite();

    // 锻造台开孔配方键
    private static final RecipeKey<InputItem> SOCKET_INPUT = ItemComponents.INPUT.key("input");
    private static final RecipeKey<Integer> SOCKET_MAX_SOCKETS = NumberComponent.intRange(1, 64).key("max_sockets");

    /**
     * 附魔台灌注配方扩展 JS 对象（支持链式设置各项面板属性下限与上限）。
     */
    public static class EnchantingRecipeJS extends RecipeJS {
        public EnchantingRecipeJS eterna(float min) {
            getOrCreateReq().addProperty("eterna", min);
            save();
            return this;
        }

        public EnchantingRecipeJS eterna(float min, float max) {
            getOrCreateReq().addProperty("eterna", min);
            getOrCreateMaxReq().addProperty("eterna", max);
            save();
            return this;
        }

        public EnchantingRecipeJS quanta(float min) {
            getOrCreateReq().addProperty("quanta", min);
            save();
            return this;
        }

        public EnchantingRecipeJS quanta(float min, float max) {
            getOrCreateReq().addProperty("quanta", min);
            getOrCreateMaxReq().addProperty("quanta", max);
            save();
            return this;
        }

        public EnchantingRecipeJS arcana(float min) {
            getOrCreateReq().addProperty("arcana", min);
            save();
            return this;
        }

        public EnchantingRecipeJS arcana(float min, float max) {
            getOrCreateReq().addProperty("arcana", min);
            getOrCreateMaxReq().addProperty("arcana", max);
            save();
            return this;
        }

        public EnchantingRecipeJS rectification(float min) {
            getOrCreateReq().addProperty("rectification", min);
            save();
            return this;
        }

        public EnchantingRecipeJS clues(int min) {
            getOrCreateReq().addProperty("clues", min);
            save();
            return this;
        }

        public EnchantingRecipeJS requirements(Map<String, Object> req) {
            setValue(ENCH_REQUIREMENTS, ApothJsonObjectComponent.mapToJson(req));
            return this;
        }

        public EnchantingRecipeJS maxRequirements(Map<String, Object> maxReq) {
            setValue(ENCH_MAX_REQUIREMENTS, ApothJsonObjectComponent.mapToJson(maxReq));
            return this;
        }

        private JsonObject getOrCreateReq() {
            JsonObject obj = getValue(ENCH_REQUIREMENTS);
            if (obj == null) {
                obj = new JsonObject();
                setValue(ENCH_REQUIREMENTS, obj);
            }
            return obj;
        }

        private JsonObject getOrCreateMaxReq() {
            JsonObject obj = getValue(ENCH_MAX_REQUIREMENTS);
            if (obj == null) {
                obj = new JsonObject();
                obj.addProperty("eterna", -1F);
                obj.addProperty("quanta", -1F);
                obj.addProperty("arcana", -1F);
                setValue(ENCH_MAX_REQUIREMENTS, obj);
            }
            return obj;
        }
    }

    /**
     * 刷怪笼改造配方扩展 JS 对象（支持链式追加副手物品与单项属性变更）。
     */
    public static class SpawnerModifierRecipeJS extends RecipeJS {
        public SpawnerModifierRecipeJS offhand(InputItem offhand) {
            setValue(SPAWNER_OFFHAND, offhand);
            return this;
        }

        public SpawnerModifierRecipeJS consumesOffhand(boolean consumes) {
            setValue(SPAWNER_CONSUMES_OFFHAND, consumes);
            return this;
        }

        public SpawnerModifierRecipeJS stat(String statId, Object value) {
            return stat(statId, value, null, null);
        }

        public SpawnerModifierRecipeJS stat(String statId, Object value, Object min, Object max) {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", statId);
            entry.add("value", ApothJsonObjectComponent.toJsonElement(value));
            if (min != null) {
                entry.add("min", ApothJsonObjectComponent.toJsonElement(min));
            }
            if (max != null) {
                entry.add("max", ApothJsonObjectComponent.toJsonElement(max));
            }
            JsonObject[] cur = getValue(SPAWNER_STAT_CHANGES);
            JsonObject[] next = cur == null ? new JsonObject[]{entry} : Arrays.copyOf(cur, cur.length + 1);
            next[next.length - 1] = entry;
            setValue(SPAWNER_STAT_CHANGES, next);
            return this;
        }
    }

    private static final RecipeSchema ENCHANTING = new RecipeSchema(
            EnchantingRecipeJS.class,
            EnchantingRecipeJS::new,
            ENCH_RESULT,
            ENCH_INPUT,
            ENCH_REQUIREMENTS,
            ENCH_MAX_REQUIREMENTS
    );

    private static final RecipeSchema FLETCHING = new RecipeSchema(
            FLETCH_RESULT,
            FLETCH_INGREDIENTS
    );

    private static final RecipeSchema SALVAGING = new RecipeSchema(
            SALVAGE_OUTPUTS,
            SALVAGE_INPUT
    );

    private static final RecipeSchema REFORGING = new RecipeSchema(
            REFORGE_RARITY,
            REFORGE_MAT_COST,
            REFORGE_SIGIL_COST,
            REFORGE_LEVEL_COST
    );

    private static final RecipeSchema SPAWNER_MODIFIER = new RecipeSchema(
            SpawnerModifierRecipeJS.class,
            SpawnerModifierRecipeJS::new,
            SPAWNER_MAINHAND,
            SPAWNER_STAT_CHANGES,
            SPAWNER_OFFHAND,
            SPAWNER_CONSUMES_OFFHAND
    );

    private static final RecipeSchema ADD_SOCKETS = new RecipeSchema(
            SOCKET_INPUT,
            SOCKET_MAX_SOCKETS
    );

    private ApothRecipeSchemas() {
    }

    public static void register(RegisterRecipeSchemasEvent event) {
        RecipeNamespace apoth = event.namespace("apotheosis");
        apoth.register("enchanting", ENCHANTING);
        apoth.register("keep_nbt_enchanting", ENCHANTING);
        apoth.register("fletching", FLETCHING);
        apoth.register("salvaging", SALVAGING);
        apoth.register("reforging", REFORGING);
        apoth.register("spawner_modifier", SPAWNER_MODIFIER);
        apoth.register("add_sockets", ADD_SOCKETS);
    }
}
