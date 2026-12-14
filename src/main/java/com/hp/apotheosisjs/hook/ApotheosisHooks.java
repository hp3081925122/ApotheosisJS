package com.hp.apotheosisjs.hook;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.BossSpawnEventJS;
import com.hp.apotheosisjs.kubejs.event.LootCategoryEventJS;
import com.hp.apotheosisjs.kubejs.event.WorkbenchEventJS;
import com.hp.apotheosisjs.kubejs.event.WorldTierEventJS;
import com.hp.apotheosisjs.kubejs.wrapper.ApothAffixWrapper;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.shadowsoffire.apotheosis.AdventureConfig;
import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.apotheosis.loot.RarityRegistry;
import dev.shadowsoffire.apotheosis.mobs.registries.EliteRegistry;
import dev.shadowsoffire.apotheosis.mobs.registries.InvaderRegistry;
import dev.shadowsoffire.apotheosis.mobs.types.Elite;
import dev.shadowsoffire.apotheosis.mobs.types.Invader;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Apotheosis 主模块 Mixin 运行时回调容器（严禁放入 mixin 包）：
 * 仅在 apotheosis 存在且对应 Mixin 织入时才会被加载。
 */
public final class ApotheosisHooks {
    public static final class BossSpawnContext {
        public boolean cancelled;
        public boolean announce = true;
        public int cooldownTicks = AdventureConfig.bossSpawnCooldown;
    }

    private static final ThreadLocal<BossSpawnContext> BOSS_CTX = new ThreadLocal<>();
    private static final ThreadLocal<ItemStack> REFORGE_TAKEN_INPUT = new ThreadLocal<>();

    private ApotheosisHooks() {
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

    @Nullable
    public static LootCategory resolveLootCategoryOverride(ItemStack stack) {
        String catId = LootCategoryEventJS.resolveOverrideId(stack);
        if (catId == null) {
            return null;
        }
        return ApothAffixWrapper.resolveCategory(catId);
    }

    @Nullable
    public static WorldTier fireWorldTierChange(Player player, WorldTier fromTier, WorldTier toTier) {
        if (!ApothEvents.WORLD_TIER_CHANGE.hasListeners()) {
            return toTier;
        }
        try {
            WorldTierEventJS.Change ev = new WorldTierEventJS.Change(
                    player,
                    fromTier.getSerializedName(),
                    toTier.getSerializedName()
            );
            EventResult res = ApothEvents.WORLD_TIER_CHANGE.post(ScriptType.SERVER, ev);
            if (res.interruptFalse()) {
                return null;
            }
            WorldTier resolved = ApothAffixWrapper.resolveWorldTier(ev.getToTier());
            return resolved != null ? resolved : toTier;
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.worldTierChange", t);
            return toTier;
        }
    }

    public static boolean fireWorldTierUnlock(Player player, WorldTier tier, boolean defaultUnlocked) {
        if (!ApothEvents.WORLD_TIER_UNLOCK.hasListeners()) {
            return defaultUnlocked;
        }
        try {
            WorldTierEventJS.Unlock ev = new WorldTierEventJS.Unlock(player, tier.getSerializedName(), defaultUnlocked);
            ApothEvents.WORLD_TIER_UNLOCK.post(ScriptType.SERVER, ev);
            return ev.isUnlocked();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.worldTierUnlock", t);
            return defaultUnlocked;
        }
    }

    @Nullable
    private static String rarityId(@Nullable LootRarity rarity) {
        if (rarity == null) {
            return null;
        }
        ResourceLocation key = RarityRegistry.INSTANCE.getKey(rarity);
        return key != null ? key.toString() : null;
    }

    public static boolean fireCanReforge(Player player, Level level, BlockPos pos, ItemStack input, @Nullable LootRarity rarity, int slotIndex) {
        if (!ApothEvents.CAN_REFORGE.hasListeners()) {
            return true;
        }
        try {
            EventResult res = ApothEvents.CAN_REFORGE.post(ScriptType.SERVER,
                    new WorkbenchEventJS.CanReforge(player, level, pos, input, rarityId(rarity), slotIndex));
            return !res.interruptFalse();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.canReforge", t);
            return true;
        }
    }

    @Nullable
    public static WorkbenchEventJS.ReforgeCost fireReforgeCost(Player player, Level level, BlockPos pos, ItemStack input,
                                                             @Nullable LootRarity rarity, int sigilCost, int matCost, int levelCost) {
        if (!ApothEvents.REFORGE_COST.hasListeners()) {
            return null;
        }
        try {
            WorkbenchEventJS.ReforgeCost ev = new WorkbenchEventJS.ReforgeCost(player, level, pos, input, rarityId(rarity), sigilCost, matCost, levelCost);
            ApothEvents.REFORGE_COST.post(ScriptType.SERVER, ev);
            return ev;
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.reforgeCost", t);
            return null;
        }
    }

    public static ItemStack fireReforgePreview(Player player, Level level, BlockPos pos, ItemStack input, @Nullable LootRarity rarity, int slotIndex, ItemStack output) {
        if (!ApothEvents.REFORGE_PREVIEW.hasListeners()) {
            return output;
        }
        try {
            WorkbenchEventJS.ReforgePreview ev = new WorkbenchEventJS.ReforgePreview(player, level, pos, input, rarityId(rarity), slotIndex, output);
            ApothEvents.REFORGE_PREVIEW.post(ScriptType.SERVER, ev);
            return ev.getOutput();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.reforgePreview", t);
            return output;
        }
    }

    public static void fireReforgeComplete(Player player, Level level, BlockPos pos, ItemStack originalInput, ItemStack result, @Nullable LootRarity rarity, int slotIndex) {
        if (!ApothEvents.REFORGE_COMPLETE.hasListeners()) {
            return;
        }
        try {
            ApothEvents.REFORGE_COMPLETE.post(ScriptType.SERVER,
                    new WorkbenchEventJS.ReforgeComplete(player, level, pos, originalInput, result, rarityId(rarity), slotIndex));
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
            int defaultSigil = reroll ? AdventureConfig.rerollSigilCost : AdventureConfig.upgradeSigilCost;
            int defaultLevel = reroll ? AdventureConfig.rerollLevelCost : AdventureConfig.upgradeLevelCost;
            WorkbenchEventJS.Augment ev = new WorkbenchEventJS.Augment(
                    player, level, pos, stack,
                    selected.affix().getId().toString(),
                    selected.rarity().getId().toString(),
                    selected.level(),
                    reroll,
                    defaultSigil,
                    defaultLevel
            );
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

    public static BossSpawnContext fireBossSpawn(ServerLevel level, BlockPos pos, Player nearestPlayer, Invader def, WorldTier tier, Mob boss, int defaultCooldown) {
        BossSpawnContext ctx = new BossSpawnContext();
        ctx.cooldownTicks = defaultCooldown;
        if (!ApothEvents.BOSS_SPAWN.hasListeners()) {
            return ctx;
        }
        try {
            ResourceLocation key = InvaderRegistry.INSTANCE.getKey(def);
            BossSpawnEventJS.Boss ev = new BossSpawnEventJS.Boss(
                    level, pos, nearestPlayer,
                    key != null ? key.toString() : null,
                    tier.getSerializedName(),
                    boss,
                    defaultCooldown
            );
            EventResult res = ApothEvents.BOSS_SPAWN.post(ScriptType.SERVER, ev);
            ctx.cancelled = res.interruptFalse();
            ctx.announce = ev.isAnnounce();
            ctx.cooldownTicks = ev.getCooldownTicks();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.bossSpawn", t);
        }
        return ctx;
    }

    public static boolean fireMinibossSpawn(ServerLevel level, BlockPos pos, Player nearestPlayer, Elite def, WorldTier tier, Mob entity) {
        if (!ApothEvents.MINIBOSS_SPAWN.hasListeners()) {
            return true;
        }
        try {
            ResourceLocation key = EliteRegistry.INSTANCE.getKey(def);
            EventResult res = ApothEvents.MINIBOSS_SPAWN.post(ScriptType.SERVER,
                    new BossSpawnEventJS.Miniboss(
                            level, pos, nearestPlayer,
                            key != null ? key.toString() : null,
                            tier.getSerializedName(),
                            entity
                    ));
            return !res.interruptFalse();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.minibossSpawn", t);
            return true;
        }
    }
}
