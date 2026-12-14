package com.hp.apotheosisjs.kubejs;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.affix.ScriptedAffix;
import com.hp.apotheosisjs.hook.ApothMixinHooks;
import com.hp.apotheosisjs.kubejs.event.EnchantingStatsDataEventJS;
import com.hp.apotheosisjs.kubejs.event.LootCategoryEventJS;
import com.hp.apotheosisjs.kubejs.event.ScriptedAffixEventJS;
import com.hp.apotheosisjs.kubejs.event.SpawnerStatEventJS;
import com.hp.apotheosisjs.kubejs.recipe.ApothRecipeSchemas;
import com.hp.apotheosisjs.kubejs.wrapper.ApothAffixWrapper;
import com.hp.apotheosisjs.kubejs.wrapper.ApothAttributesWrapper;
import com.hp.apotheosisjs.kubejs.wrapper.ApothEnchantWrapper;
import com.hp.apotheosisjs.kubejs.wrapper.ApothGemWrapper;
import com.hp.apotheosisjs.kubejs.wrapper.ApothSpawnerWrapper;
import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.schema.RegisterRecipeSchemasEvent;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.script.data.DataPackEventJS;

/**
 * ApotheosisJS 的 KubeJS 6 核心插件入口（1.20.1 Forge）：
 * 注册全局绑定工具类、ApothEvents 统一事件组、7 种配方 Schema、自定义脚本词条与附魔台方块属性数据生成。
 */
public class ApotheosisJSPlugin extends KubeJSPlugin {
    @Override
    public void registerEvents() {
        ApothEvents.GROUP.register();
    }

    @Override
    public void registerBindings(BindingsEvent event) {
        event.add("ApothAffix", ApothAffixWrapper.class);
        event.add("ApothGem", ApothGemWrapper.class);
        event.add("ApothEnchant", ApothEnchantWrapper.class);
        event.add("ApothSpawner", ApothSpawnerWrapper.class);
        event.add("ApothAttributes", ApothAttributesWrapper.class);
    }

    @Override
    public void registerRecipeSchemas(RegisterRecipeSchemasEvent event) {
        ApothRecipeSchemas.register(event);
    }

    @Override
    public void afterInit() {
        // 启动期注册自定义 LootCategory
        if (ApothEvents.REGISTER_LOOT_CATEGORIES.hasListeners()) {
            try {
                ApothEvents.REGISTER_LOOT_CATEGORIES.post(ScriptType.STARTUP, new LootCategoryEventJS.Register());
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.registerLootCategories", t);
            }
        }
        // 启动期注册自定义 SpawnerStat
        if (ApothEvents.REGISTER_SPAWNER_STATS.hasListeners()) {
            try {
                ApothEvents.REGISTER_SPAWNER_STATS.post(ScriptType.STARTUP, new SpawnerStatEventJS());
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.registerSpawnerStats", t);
            }
        }
        // 启动期加载静态 LootCategory 覆盖规则
        if (ApothEvents.LOOT_CATEGORY_OVERRIDE.hasListeners()) {
            try {
                ApothEvents.LOOT_CATEGORY_OVERRIDE.post(ScriptType.STARTUP, new LootCategoryEventJS.Override(false));
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.lootCategoryOverride (startup)", t);
            }
        }
        // 启动期加载自定义脚本词条的客户端/通用处理器（用于 Tooltip 描述等）
        if (ApothEvents.SCRIPTED_AFFIXES.hasListeners()) {
            try {
                ApothEvents.SCRIPTED_AFFIXES.post(ScriptType.STARTUP, new ScriptedAffixEventJS(false));
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.scriptedAffixes (startup)", t);
            }
        }
        // 启动期应用附魔等级与功耗覆盖
        ApothMixinHooks.fireEnchantmentInfo();
    }

    @Override
    public void onServerReload() {
        reloadServerRuntimeRules();
    }

    public static void emitHighPriorityData(DataPackEventJS dataEvent) {
        reloadServerRuntimeRules();

        ScriptedAffix.clearServerHandlers();
        if (ApothEvents.SCRIPTED_AFFIXES.hasListeners()) {
            try {
                ScriptedAffixEventJS ev = new ScriptedAffixEventJS(true);
                ApothEvents.SCRIPTED_AFFIXES.post(ScriptType.SERVER, ev);
                ev.emitToDataPack(dataEvent);
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.scriptedAffixes (highData)", t);
            }
        }

        if (ApothEvents.ENCHANTING_STATS.hasListeners()) {
            try {
                EnchantingStatsDataEventJS ev = new EnchantingStatsDataEventJS();
                ApothEvents.ENCHANTING_STATS.post(ScriptType.SERVER, ev);
                ev.emitToDataPack(dataEvent);
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.enchantingStats (highData)", t);
            }
        }
    }

    private static void reloadServerRuntimeRules() {
        LootCategoryEventJS.clearServerOverrides();
        if (ApothEvents.LOOT_CATEGORY_OVERRIDE.hasListeners()) {
            try {
                ApothEvents.LOOT_CATEGORY_OVERRIDE.post(ScriptType.SERVER, new LootCategoryEventJS.Override(true));
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.lootCategoryOverride (server)", t);
            }
        }

        ApothMixinHooks.fireEnchantmentInfo();
    }
}
