package com.hp.apotheosisjs.hook;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.BossSpawnEventJS;
import com.hp.apotheosisjs.kubejs.event.CombatEventJS;
import com.hp.apotheosisjs.kubejs.event.EnchantSpawnerAttrEventJS;
import com.hp.apotheosisjs.kubejs.event.EnchantmentInfoEventJS;
import com.hp.apotheosisjs.kubejs.event.WorkbenchEventJS;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.shadowsoffire.apotheosis.adventure.AdventureConfig;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.adventure.boss.ApothBoss;
import dev.shadowsoffire.apotheosis.adventure.boss.ApothMiniboss;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.apotheosis.ench.library.EnchLibraryTile;
import dev.shadowsoffire.apotheosis.ench.table.ApothEnchantmentMenu;
import dev.shadowsoffire.apotheosis.spawn.modifiers.SpawnerModifier;
import dev.shadowsoffire.apotheosis.spawn.spawner.ApothSpawnerTile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 存放于普通包中的 Mixin 运行时回调与上下文容器（严禁放入 mixin 包，避免类加载冲突）。
 */
public final class ApothMixinHooks {
    public static final class BossSpawnContext {
        public boolean cancelled;
        public boolean announce = true;
        public int cooldownTicks = AdventureConfig.bossSpawnCooldown;
    }

    private static final ThreadLocal<BossSpawnContext> BOSS_CTX = new ThreadLocal<>();
    private static final ThreadLocal<ItemStack> REFORGE_TAKEN_INPUT = new ThreadLocal<>();

    private ApothMixinHooks() {
    }

    public static void setBossContext(@Nullable BossSpawnContext ctx) {
        if (ctx == null) {
            BOSS_CTX.remove();
        } else {
            BOSS_CTX.set(ctx);
        }
    }

    @Nullable
    public static BossSpawnContext getBossContext() {
        return BOSS_CTX.get();
    }

    public static void clearBossContext() {
        BOSS_CTX.remove();
    }

    public static void setReforgeTakenInput(@Nullable ItemStack stack) {
        if (stack == null) {
            REFORGE_TAKEN_INPUT.remove();
        } else {
            REFORGE_TAKEN_INPUT.set(stack);
        }
    }

    @Nullable
    public static ItemStack consumeReforgeTakenInput() {
        ItemStack s = REFORGE_TAKEN_INPUT.get();
        REFORGE_TAKEN_INPUT.remove();
        return s;
    }

    public static boolean fireCanReforge(Player player, Level level, BlockPos pos, ItemStack input, LootRarity rarity, int slotIndex) {
        if (!ApothEvents.CAN_REFORGE.hasListeners()) {
            return true;
        }
        try {
            EventResult res = ApothEvents.CAN_REFORGE.post(ScriptType.SERVER,
                    new WorkbenchEventJS.CanReforge(player, level, pos, input, rarity, slotIndex));
            return !res.interruptFalse();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.canReforge", t);
            return true;
        }
    }

    @Nullable
    public static WorkbenchEventJS.ReforgeCost fireReforgeCost(Player player, Level level, BlockPos pos, ItemStack input,
                                                             LootRarity rarity, int sigilCost, int matCost, int levelCost) {
        if (!ApothEvents.REFORGE_COST.hasListeners()) {
            return null;
        }
        try {
            WorkbenchEventJS.ReforgeCost ev = new WorkbenchEventJS.ReforgeCost(player, level, pos, input, rarity, sigilCost, matCost, levelCost);
            ApothEvents.REFORGE_COST.post(ScriptType.SERVER, ev);
            return ev;
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.reforgeCost", t);
            return null;
        }
    }

    public static ItemStack fireReforgePreview(Player player, Level level, BlockPos pos, ItemStack input, LootRarity rarity, int slotIndex, ItemStack output) {
        if (!ApothEvents.REFORGE_PREVIEW.hasListeners()) {
            return output;
        }
        try {
            WorkbenchEventJS.ReforgePreview ev = new WorkbenchEventJS.ReforgePreview(player, level, pos, input, rarity, slotIndex, output);
            ApothEvents.REFORGE_PREVIEW.post(ScriptType.SERVER, ev);
            return ev.getOutput();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.reforgePreview", t);
            return output;
        }
    }

    public static void fireReforgeComplete(Player player, Level level, BlockPos pos, ItemStack originalInput, ItemStack result, LootRarity rarity, int slotIndex) {
        if (!ApothEvents.REFORGE_COMPLETE.hasListeners()) {
            return;
        }
        try {
            ApothEvents.REFORGE_COMPLETE.post(ScriptType.SERVER,
                    new WorkbenchEventJS.ReforgeComplete(player, level, pos, originalInput, result, rarity, slotIndex));
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.reforgeComplete", t);
        }
    }

    @Nullable
    public static WorkbenchEventJS.Augment fireAugment(Player player, Level level, BlockPos pos, ItemStack stack, AffixInstance selected, boolean reroll) {
        if (!ApothEvents.AUGMENT_ITEM.hasListeners()) {
            return null;
        }
        try {
            WorkbenchEventJS.Augment ev = new WorkbenchEventJS.Augment(player, level, pos, stack, selected, reroll);
            EventResult res = ApothEvents.AUGMENT_ITEM.post(ScriptType.SERVER, ev);
            return res.interruptFalse() ? null : ev;
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.augmentItem", t);
            return null;
        }
    }

    public static boolean fireSalvage(Player player, Level level, BlockPos pos, ItemStack input, List<ItemStack> outputs) {
        if (!ApothEvents.SALVAGE_ITEM.hasListeners()) {
            return true;
        }
        try {
            EventResult res = ApothEvents.SALVAGE_ITEM.post(ScriptType.SERVER,
                    new WorkbenchEventJS.Salvage(player, level, pos, input, outputs));
            return !res.interruptFalse();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.salvageItem", t);
            return true;
        }
    }

    public static BossSpawnContext fireBossSpawn(ServerLevel level, BlockPos pos, Player nearestPlayer, ApothBoss def, Mob boss) {
        BossSpawnContext ctx = new BossSpawnContext();
        if (!ApothEvents.BOSS_SPAWN.hasListeners()) {
            return ctx;
        }
        try {
            BossSpawnEventJS.Boss ev = new BossSpawnEventJS.Boss(level, pos, nearestPlayer, def, boss, AdventureConfig.bossSpawnCooldown);
            EventResult res = ApothEvents.BOSS_SPAWN.post(ScriptType.SERVER, ev);
            ctx.cancelled = res.interruptFalse();
            ctx.announce = ev.isAnnounce();
            ctx.cooldownTicks = ev.getCooldownTicks();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.bossSpawn", t);
        }
        return ctx;
    }

    public static boolean fireMinibossSpawn(ServerLevel level, BlockPos pos, Player nearestPlayer, ApothMiniboss def, Mob entity) {
        if (!ApothEvents.MINIBOSS_SPAWN.hasListeners()) {
            return true;
        }
        try {
            EventResult res = ApothEvents.MINIBOSS_SPAWN.post(ScriptType.SERVER,
                    new BossSpawnEventJS.Miniboss(level, pos, nearestPlayer, def, entity));
            return !res.interruptFalse();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.minibossSpawn", t);
            return true;
        }
    }

    public static ApothEnchantmentMenu.TableStats fireTableStats(Player player, Level level, BlockPos pos, ItemStack toEnchant, ApothEnchantmentMenu.TableStats base) {
        if (!ApothEvents.ENCHANTING_TABLE_STATS.hasListeners()) {
            return base;
        }
        try {
            EnchantSpawnerAttrEventJS.TableStats ev = new EnchantSpawnerAttrEventJS.TableStats(player, level, pos, toEnchant, base);
            ApothEvents.ENCHANTING_TABLE_STATS.post(ScriptType.SERVER, ev);
            return ev.build();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.enchantingTableStats", t);
            return base;
        }
    }

    public static void fireEnchantmentInfo() {
        if (!ApothEvents.ENCHANTMENT_INFO.hasListeners()) {
            return;
        }
        try {
            // post(ScriptType.SERVER, ...) 在 KubeJS 6 中会自动依次派发 SERVER 与 STARTUP 监听器
            ApothEvents.ENCHANTMENT_INFO.post(ScriptType.SERVER, new EnchantmentInfoEventJS());
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.enchantmentInfo", t);
        }
    }

    public static boolean fireLibraryDeposit(EnchLibraryTile library, ItemStack book) {
        if (!ApothEvents.LIBRARY_DEPOSIT.hasListeners()) {
            return true;
        }
        try {
            EventResult res = ApothEvents.LIBRARY_DEPOSIT.post(ScriptType.SERVER,
                    new EnchantSpawnerAttrEventJS.LibraryDeposit(library, book));
            return !res.interruptFalse();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.libraryDeposit", t);
            return true;
        }
    }

    public static boolean fireLibraryExtract(EnchLibraryTile library, Enchantment ench, int targetLevel, int currentLevel) {
        if (!ApothEvents.LIBRARY_EXTRACT.hasListeners()) {
            return true;
        }
        try {
            EventResult res = ApothEvents.LIBRARY_EXTRACT.post(ScriptType.SERVER,
                    new EnchantSpawnerAttrEventJS.LibraryExtract(library, ench, targetLevel, currentLevel));
            return !res.interruptFalse();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.libraryExtract", t);
            return true;
        }
    }

    @Nullable
    public static EnchantSpawnerAttrEventJS.SpawnerModify fireSpawnerModify(Player player, Level level, BlockPos pos, ApothSpawnerTile tile, SpawnerModifier modifier, ItemStack mainHand, ItemStack offHand) {
        if (!ApothEvents.SPAWNER_MODIFY.hasListeners()) {
            return null;
        }
        try {
            EnchantSpawnerAttrEventJS.SpawnerModify ev = new EnchantSpawnerAttrEventJS.SpawnerModify(player, level, pos, tile, modifier, mainHand, offHand);
            EventResult res = ApothEvents.SPAWNER_MODIFY.post(ScriptType.SERVER, ev);
            return res.interruptFalse() ? null : ev;
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.spawnerModify", t);
            return null;
        }
    }

    public static boolean fireSpawnerSpawn(ServerLevel level, BlockPos pos, ApothSpawnerTile spawner, Entity entity) {
        if (!ApothEvents.SPAWNER_SPAWN.hasListeners()) {
            return true;
        }
        try {
            EventResult res = ApothEvents.SPAWNER_SPAWN.post(ScriptType.SERVER,
                    new EnchantSpawnerAttrEventJS.SpawnerSpawn(level, pos, spawner, entity));
            return !res.interruptFalse();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.spawnerSpawn", t);
            return true;
        }
    }

    @Nullable
    public static CombatEventJS.CriticalStrike fireCriticalStrike(LivingEntity attacker, LivingEntity target, DamageSource source,
                                                                  float baseDamage, double critChance, float critDamage,
                                                                  int critCount, float critMultiplier) {
        try {
            CombatEventJS.CriticalStrike ev = new CombatEventJS.CriticalStrike(
                    attacker, target, source, baseDamage, critChance, critDamage, critCount, critMultiplier
            );
            EventResult res = ApothEvents.CRITICAL_STRIKE.post(ScriptType.SERVER, ev);
            return res.interruptFalse() ? null : ev;
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.criticalStrike", t);
            return null;
        }
    }

    public static boolean fireDodge(LivingEntity target, @Nullable Entity attacker, @Nullable DamageSource source,
                                    @Nullable Projectile projectile, boolean isProjectile) {
        if (!ApothEvents.DODGE.hasListeners()) {
            return true;
        }
        try {
            EventResult res = ApothEvents.DODGE.post(ScriptType.SERVER,
                    new CombatEventJS.Dodge(target, attacker, source, projectile, isProjectile));
            return !res.interruptFalse();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.dodge", t);
            return true;
        }
    }
}
