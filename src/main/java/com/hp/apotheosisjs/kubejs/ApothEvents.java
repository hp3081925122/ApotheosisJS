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
import com.hp.apotheosisjs.kubejs.event.WorldTierEventJS;
import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.event.EventTargetType;
import dev.latvian.mods.kubejs.event.TargetedEventHandler;
import dev.latvian.mods.kubejs.script.ScriptTypePredicate;
import net.minecraft.resources.ResourceLocation;

/**
 * ApotheosisJS 1.21.1 统一事件组（全局名：ApothEvents）：
 * 所有事件类均只暴露原版/NeoForge 类型，确保缺失任意 Apothic 子模组时事件组注册不会触发 NoClassDefFoundError。
 */
public interface ApothEvents {
    EventGroup GROUP = EventGroup.of("ApothEvents");

    // 启动期注册：自定义 LootCategory 与自定义 SpawnerStat（底层通过 NeoForge RegisterEvent 写入注册表）
    EventHandler REGISTER_LOOT_CATEGORIES = GROUP.startup("registerLootCategories", () -> LootCategoryEventJS.Register.class);
    EventHandler REGISTER_SPAWNER_STATS = GROUP.startup("registerSpawnerStats", () -> SpawnerStatEventJS.class);

    // 启动期/服务端热重载：LootCategory 覆盖、附魔等级上限覆盖、自定义 JS 驱动词条
    EventHandler LOOT_CATEGORY_OVERRIDE = GROUP.add("lootCategoryOverride", ScriptTypePredicate.STARTUP_OR_SERVER, () -> LootCategoryEventJS.Override.class);
    EventHandler ENCHANTMENT_INFO = GROUP.add("enchantmentInfo", ScriptTypePredicate.STARTUP_OR_SERVER, () -> EnchantmentInfoEventJS.class);
    EventHandler SCRIPTED_AFFIXES = GROUP.add("scriptedAffixes", ScriptTypePredicate.STARTUP_OR_SERVER, () -> ScriptedAffixEventJS.class);

    // 服务端数据生成：便捷生成方块附魔台属性（apothic_enchanting:enchanting_stats）
    EventHandler ENCHANTING_STATS = GROUP.server("enchantingStats", () -> EnchantingStatsDataEventJS.class);

    // 1.21.1 世界等级（World Tier）切换与解锁拦截
    EventHandler WORLD_TIER_CHANGE = GROUP.server("worldTierChange", () -> WorldTierEventJS.Change.class).hasResult();
    EventHandler WORLD_TIER_UNLOCK = GROUP.add("worldTierUnlock", ScriptTypePredicate.STARTUP_OR_SERVER, () -> WorldTierEventJS.Unlock.class);

    // 宝石与孔位事件
    EventHandler CAN_SOCKET_GEM = GROUP.server("canSocketGem", () -> SocketingEventJS.CanSocket.class).hasResult();
    EventHandler SOCKET_GEM = GROUP.server("socketGem", () -> SocketingEventJS.ModifyResult.class);
    TargetedEventHandler<ResourceLocation> GET_ITEM_SOCKETS = GROUP.add("getItemSockets", ScriptTypePredicate.STARTUP_OR_SERVER, () -> SocketingEventJS.GetSockets.class)
            .supportsTarget(EventTargetType.ID);

    // 重铸台、强化台、拆解台运行时拦截与参数改写
    EventHandler CAN_REFORGE = GROUP.server("canReforge", () -> WorkbenchEventJS.CanReforge.class).hasResult();
    EventHandler REFORGE_COST = GROUP.server("reforgeCost", () -> WorkbenchEventJS.ReforgeCost.class);
    EventHandler REFORGE_PREVIEW = GROUP.server("reforgePreview", () -> WorkbenchEventJS.ReforgePreview.class);
    EventHandler REFORGE_COMPLETE = GROUP.server("reforgeComplete", () -> WorkbenchEventJS.ReforgeComplete.class);
    EventHandler AUGMENT_ITEM = GROUP.server("augmentItem", () -> WorkbenchEventJS.Augment.class).hasResult();
    EventHandler SALVAGE_ITEM = GROUP.server("salvageItem", () -> WorkbenchEventJS.Salvage.class).hasResult();

    // Boss（Invader）与精英怪（Elite）自然生成拦截
    EventHandler BOSS_SPAWN = GROUP.server("bossSpawn", () -> BossSpawnEventJS.Boss.class).hasResult();
    EventHandler MINIBOSS_SPAWN = GROUP.server("minibossSpawn", () -> BossSpawnEventJS.Miniboss.class).hasResult();

    // 附魔台面板属性动态修正与附魔库存取拦截
    EventHandler ENCHANTING_TABLE_STATS = GROUP.server("enchantingTableStats", () -> EnchantSpawnerAttrEventJS.TableStats.class);
    EventHandler LIBRARY_DEPOSIT = GROUP.server("libraryDeposit", () -> EnchantSpawnerAttrEventJS.LibraryDeposit.class).hasResult();
    EventHandler LIBRARY_EXTRACT = GROUP.server("libraryExtract", () -> EnchantSpawnerAttrEventJS.LibraryExtract.class).hasResult();

    // 刷怪笼右键改造与出怪拦截
    EventHandler SPAWNER_MODIFY = GROUP.server("spawnerModify", () -> EnchantSpawnerAttrEventJS.SpawnerModify.class).hasResult();
    EventHandler SPAWNER_SPAWN = GROUP.server("spawnerSpawn", () -> EnchantSpawnerAttrEventJS.SpawnerSpawn.class).hasResult();

    // Apothic Attributes 暴击、闪避、物品属性修饰符（含 Curios 槽位）以及 1.20.1 保留声明
    TargetedEventHandler<ResourceLocation> ATTRIBUTE_CHANGED = GROUP.server("attributeChanged", () -> EnchantSpawnerAttrEventJS.AttributeChanged.class)
            .supportsTarget(EventTargetType.ID);
    EventHandler CRITICAL_STRIKE = GROUP.server("criticalStrike", () -> CombatEventJS.CriticalStrike.class).hasResult();
    EventHandler DODGE = GROUP.server("dodge", () -> CombatEventJS.Dodge.class).hasResult();
    TargetedEventHandler<ResourceLocation> ITEM_ATTRIBUTE_MODIFIERS = GROUP.add("itemAttributeModifiers", ScriptTypePredicate.STARTUP_OR_SERVER, () -> CombatEventJS.ItemAttributeModifiers.class)
            .supportsTarget(EventTargetType.ID);
}
