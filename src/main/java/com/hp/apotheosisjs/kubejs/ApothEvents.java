package com.hp.apotheosisjs.kubejs;

import com.hp.apotheosisjs.kubejs.event.BossSpawnEventJS;
import com.hp.apotheosisjs.kubejs.event.CombatEventJS;
import com.hp.apotheosisjs.kubejs.event.EnchantSpawnerAttrEventJS;
import com.hp.apotheosisjs.kubejs.event.EnchantingStatsDataEventJS;
import com.hp.apotheosisjs.kubejs.event.EnchantmentInfoEventJS;
import com.hp.apotheosisjs.kubejs.event.LootCategoryEventJS;
import com.hp.apotheosisjs.kubejs.event.ScriptedAffixEventJS;
import com.hp.apotheosisjs.kubejs.event.SocketingEventJS;
import com.hp.apotheosisjs.kubejs.event.SpawnerStatEventJS;
import com.hp.apotheosisjs.kubejs.event.WorkbenchEventJS;
import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.event.Extra;
import dev.latvian.mods.kubejs.script.ScriptTypePredicate;

/**
 * ApotheosisJS 统一事件组（全局名：ApothEvents）：
 * 覆盖分类注册/覆盖、自定义词条、宝石镶嵌、工作台拦截、Boss 生成、附魔台/附魔库/附魔信息、刷怪笼与属性战斗判定。
 */
public interface ApothEvents {
    EventGroup GROUP = EventGroup.of("ApothEvents");

    // 启动期注册：自定义 LootCategory 与自定义 SpawnerStat
    EventHandler REGISTER_LOOT_CATEGORIES = GROUP.startup("registerLootCategories", () -> LootCategoryEventJS.Register.class);
    EventHandler REGISTER_SPAWNER_STATS = GROUP.startup("registerSpawnerStats", () -> SpawnerStatEventJS.class);

    // 启动期/服务端热重载：LootCategory 覆盖、附魔等级上限覆盖、自定义 JS 驱动词条
    EventHandler LOOT_CATEGORY_OVERRIDE = GROUP.add("lootCategoryOverride", ScriptTypePredicate.STARTUP_OR_SERVER, () -> LootCategoryEventJS.Override.class);
    EventHandler ENCHANTMENT_INFO = GROUP.add("enchantmentInfo", ScriptTypePredicate.STARTUP_OR_SERVER, () -> EnchantmentInfoEventJS.class);
    EventHandler SCRIPTED_AFFIXES = GROUP.add("scriptedAffixes", ScriptTypePredicate.STARTUP_OR_SERVER, () -> ScriptedAffixEventJS.class);

    // 服务端数据生成：便捷生成方块附魔台属性（apotheosis:enchanting_stats）
    EventHandler ENCHANTING_STATS = GROUP.server("enchantingStats", () -> EnchantingStatsDataEventJS.class);

    // 宝石与孔位事件
    EventHandler CAN_SOCKET_GEM = GROUP.server("canSocketGem", () -> SocketingEventJS.CanSocket.class).hasResult();
    EventHandler SOCKET_GEM = GROUP.server("socketGem", () -> SocketingEventJS.ModifyResult.class);
    EventHandler GET_ITEM_SOCKETS = GROUP.add("getItemSockets", ScriptTypePredicate.STARTUP_OR_SERVER, () -> SocketingEventJS.GetSockets.class).extra(Extra.ID);

    // 重铸台、强化台、拆解台运行时拦截与参数改写
    EventHandler CAN_REFORGE = GROUP.server("canReforge", () -> WorkbenchEventJS.CanReforge.class).hasResult();
    EventHandler REFORGE_COST = GROUP.server("reforgeCost", () -> WorkbenchEventJS.ReforgeCost.class);
    EventHandler REFORGE_PREVIEW = GROUP.server("reforgePreview", () -> WorkbenchEventJS.ReforgePreview.class);
    EventHandler REFORGE_COMPLETE = GROUP.server("reforgeComplete", () -> WorkbenchEventJS.ReforgeComplete.class);
    EventHandler AUGMENT_ITEM = GROUP.server("augmentItem", () -> WorkbenchEventJS.Augment.class).hasResult();
    EventHandler SALVAGE_ITEM = GROUP.server("salvageItem", () -> WorkbenchEventJS.Salvage.class).hasResult();

    // Boss 与精英怪自然生成拦截
    EventHandler BOSS_SPAWN = GROUP.server("bossSpawn", () -> BossSpawnEventJS.Boss.class).hasResult();
    EventHandler MINIBOSS_SPAWN = GROUP.server("minibossSpawn", () -> BossSpawnEventJS.Miniboss.class).hasResult();

    // 附魔台面板属性动态修正与附魔库存取拦截
    EventHandler ENCHANTING_TABLE_STATS = GROUP.server("enchantingTableStats", () -> EnchantSpawnerAttrEventJS.TableStats.class);
    EventHandler LIBRARY_DEPOSIT = GROUP.server("libraryDeposit", () -> EnchantSpawnerAttrEventJS.LibraryDeposit.class).hasResult();
    EventHandler LIBRARY_EXTRACT = GROUP.server("libraryExtract", () -> EnchantSpawnerAttrEventJS.LibraryExtract.class).hasResult();

    // 刷怪笼右键改造与出怪拦截
    EventHandler SPAWNER_MODIFY = GROUP.server("spawnerModify", () -> EnchantSpawnerAttrEventJS.SpawnerModify.class).hasResult();
    EventHandler SPAWNER_SPAWN = GROUP.server("spawnerSpawn", () -> EnchantSpawnerAttrEventJS.SpawnerSpawn.class).hasResult();

    // AttributesLib 属性变化、暴击与闪避拦截
    EventHandler ATTRIBUTE_CHANGED = GROUP.server("attributeChanged", () -> EnchantSpawnerAttrEventJS.AttributeChanged.class).extra(Extra.ID);
    EventHandler CRITICAL_STRIKE = GROUP.server("criticalStrike", () -> CombatEventJS.CriticalStrike.class).hasResult();
    EventHandler DODGE = GROUP.server("dodge", () -> CombatEventJS.Dodge.class).hasResult();
}
