package com.hp.apotheosisjs.hook;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.EnchantSpawnerAttrEventJS;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.shadowsoffire.apothic_enchanting.library.EnchLibraryTile;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;

/**
 * Apothic Enchanting 模块 Mixin 运行时回调容器（严禁放入 mixin 包）。
 */
public final class EnchantingHooks {
    private EnchantingHooks() {
    }

    public static EnchantmentTableStats fireTableStats(Player player, Level level, BlockPos pos, ItemStack toEnchant, EnchantmentTableStats base) {
        if (!ApothEvents.ENCHANTING_TABLE_STATS.hasListeners()) {
            return base;
        }
        try {
            Set<ResourceLocation> blacklistIds = new HashSet<>();
            for (Holder<Enchantment> h : base.blacklist()) {
                h.unwrapKey().ifPresent(k -> blacklistIds.add(k.location()));
            }
            EnchantSpawnerAttrEventJS.TableStats ev = new EnchantSpawnerAttrEventJS.TableStats(
                    player, level, pos, toEnchant,
                    base.eterna(), base.quanta(), base.arcana(), base.clues(),
                    blacklistIds, base.treasure(), base.stable()
            );
            ApothEvents.ENCHANTING_TABLE_STATS.post(ScriptType.SERVER, ev);

            Set<Holder<Enchantment>> rebuiltBlacklist = new HashSet<>();
            HolderLookup.RegistryLookup<Enchantment> lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            for (ResourceLocation id : ev.getBlacklistIds()) {
                lookup.get(ResourceKey.create(Registries.ENCHANTMENT, id)).ifPresent(rebuiltBlacklist::add);
            }
            return new EnchantmentTableStats(
                    ev.getEterna(),
                    ev.getQuanta(),
                    ev.getArcana(),
                    ev.getClues(),
                    rebuiltBlacklist,
                    ev.isAllowsTreasure(),
                    ev.isStable()
            );
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.enchantingTableStats", t);
            return base;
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

    public static boolean fireLibraryExtract(EnchLibraryTile library, Holder<Enchantment> ench, int targetLevel, int currentLevel) {
        if (!ApothEvents.LIBRARY_EXTRACT.hasListeners()) {
            return true;
        }
        try {
            String enchId = ench != null ? ench.unwrapKey().map(k -> k.location().toString()).orElse(null) : null;
            EventResult res = ApothEvents.LIBRARY_EXTRACT.post(ScriptType.SERVER,
                    new EnchantSpawnerAttrEventJS.LibraryExtract(library, enchId, targetLevel, currentLevel));
            return !res.interruptFalse();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.libraryExtract", t);
            return true;
        }
    }
}
