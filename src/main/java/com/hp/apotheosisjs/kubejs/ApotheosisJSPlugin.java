package com.hp.apotheosisjs.kubejs;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.ModCompat;
import com.hp.apotheosisjs.bridge.ApotheosisBridge;
import com.hp.apotheosisjs.bridge.AttributesBridge;
import com.hp.apotheosisjs.bridge.EnchantingBridge;
import com.hp.apotheosisjs.bridge.SpawnersBridge;
import com.hp.apotheosisjs.kubejs.event.EnchantingStatsDataEventJS;
import com.hp.apotheosisjs.kubejs.event.EnchantmentInfoEventJS;
import com.hp.apotheosisjs.kubejs.event.LootCategoryEventJS;
import com.hp.apotheosisjs.kubejs.event.ScriptedAffixEventJS;
import com.hp.apotheosisjs.kubejs.recipe.ApothJsonObjectComponent;
import com.hp.apotheosisjs.kubejs.recipe.ApothSafeIngredientComponent;
import com.hp.apotheosisjs.kubejs.recipe.ApothSalvagingOutputComponent;
import com.hp.apotheosisjs.kubejs.wrapper.ApothAffixWrapper;
import com.hp.apotheosisjs.kubejs.wrapper.ApothAttributesWrapper;
import com.hp.apotheosisjs.kubejs.wrapper.ApothEnchantWrapper;
import com.hp.apotheosisjs.kubejs.wrapper.ApothGemWrapper;
import com.hp.apotheosisjs.kubejs.wrapper.ApothSpawnerWrapper;
import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.plugin.builtin.event.ServerEvents;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentTypeRegistry;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import dev.latvian.mods.kubejs.script.ScriptManager;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.script.data.GeneratedDataStage;

/**
 * ApotheosisJS 26.1.2 KubeJS 8 核心插件入口：
 * 按软依赖检测条件绑定五大 Helper、注册通用配方组件、协调启动期注册与服务端热重载数据生成（含 EnchantmentInfo DataMap）。
 */
public class ApotheosisJSPlugin implements KubeJSPlugin {

    @Override
    public void registerEvents(EventGroupRegistry registry) {
        registry.register(ApothEvents.GROUP);
    }

    @Override
    public void registerBindings(BindingRegistry bindings) {
        if (ModCompat.isApotheosisLoaded()) {
            bindings.add("ApothAffix", ApothAffixWrapper.class);
            bindings.add("ApothGem", ApothGemWrapper.class);
        }
        if (ModCompat.isEnchantingLoaded()) {
            bindings.add("ApothEnchant", ApothEnchantWrapper.class);
        }
        if (ModCompat.isSpawnersLoaded()) {
            bindings.add("ApothSpawner", ApothSpawnerWrapper.class);
        }
        if (ModCompat.isAttributesLoaded()) {
            bindings.add("ApothAttributes", ApothAttributesWrapper.class);
        }
    }

    @Override
    public void registerRecipeComponents(RecipeComponentTypeRegistry registry) {
        registry.unit(ApothJsonObjectComponent.INSTANCE);
        registry.unit(ApothSafeIngredientComponent.INSTANCE);
        registry.unit(ApothSalvagingOutputComponent.INSTANCE);
    }

    @Override
    public void afterScriptsLoaded(ScriptManager manager) {
        if (manager.scriptType == ScriptType.STARTUP) {
            // 在 NeoForge RegisterEvent 之前提前收集启动期自定义分类与自定义刷怪笼属性
            if (ModCompat.isApotheosisLoaded()) {
                ApotheosisBridge.collectStartupLootCategories();
            }
            if (ModCompat.isSpawnersLoaded()) {
                SpawnersBridge.collectStartupSpawnerStats();
            }
        } else if (manager.scriptType == ScriptType.SERVER) {
            // 服务端脚本重载时刷新热重载规则与数据包生成器
            if (ModCompat.isApotheosisLoaded()) {
                ApotheosisBridge.reloadServerRules();
            }
            ServerEvents.GENERATE_DATA.listenJava(ScriptType.SERVER, GeneratedDataStage.LAST, event -> {
                if (event instanceof KubeDataGenerator generator) {
                    emitServerGeneratedData(generator);
                }
                return null;
            });
        }
    }

    @Override
    public void afterInit() {
        // 启动期覆盖型事件在注册表就绪后触发（保证所有物品、方块、分类已注册完毕）
        if (ModCompat.isApotheosisLoaded()) {
            if (ApothEvents.LOOT_CATEGORY_OVERRIDE.hasListeners()) {
                try {
                    ApothEvents.LOOT_CATEGORY_OVERRIDE.post(ScriptType.STARTUP, new LootCategoryEventJS.Override(false));
                } catch (Throwable t) {
                    ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.lootCategoryOverride (startup)", t);
                }
            }
            if (ApothEvents.SCRIPTED_AFFIXES.hasListeners()) {
                try {
                    ApothEvents.SCRIPTED_AFFIXES.post(ScriptType.STARTUP, new ScriptedAffixEventJS(false));
                } catch (Throwable t) {
                    ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.scriptedAffixes (startup)", t);
                }
            }
        }
        if (ModCompat.isAttributesLoaded()) {
            AttributesBridge.onAfterInit();
        }
        if (ModCompat.isEnchantingLoaded()) {
            EnchantingBridge.onAfterInit();
        }
    }

    private static void emitServerGeneratedData(KubeDataGenerator generator) {
        if (ModCompat.isEnchantingLoaded()) {
            if (ApothEvents.ENCHANTING_STATS.hasListeners()) {
                try {
                    EnchantingStatsDataEventJS statsEvent = new EnchantingStatsDataEventJS();
                    ApothEvents.ENCHANTING_STATS.post(ScriptType.SERVER, statsEvent);
                    statsEvent.emitData(generator);
                } catch (Throwable t) {
                    ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.enchantingStats", t);
                }
            }
            if (ApothEvents.ENCHANTMENT_INFO.hasListeners()) {
                try {
                    EnchantmentInfoEventJS enchInfoEvent = new EnchantmentInfoEventJS();
                    ApothEvents.ENCHANTMENT_INFO.post(ScriptType.SERVER, enchInfoEvent);
                    enchInfoEvent.emitData(generator);
                } catch (Throwable t) {
                    ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.enchantmentInfo", t);
                }
            }
        }

        if (ModCompat.isApotheosisLoaded()) {
            ApotheosisBridge.clearServerScriptedHandlers();
            if (ApothEvents.SCRIPTED_AFFIXES.hasListeners()) {
                try {
                    ScriptedAffixEventJS affixEvent = new ScriptedAffixEventJS(true);
                    ApothEvents.SCRIPTED_AFFIXES.post(ScriptType.SERVER, affixEvent);
                    affixEvent.emitData(generator);
                } catch (Throwable t) {
                    ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.scriptedAffixes (server)", t);
                }
            }
        }
    }
}
