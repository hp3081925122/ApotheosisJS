package com.hp.apotheosisjs.hook;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.EnchantSpawnerAttrEventJS;
import com.hp.apotheosisjs.kubejs.wrapper.ApothSpawnerWrapper;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.shadowsoffire.apothic_spawners.block.ApothSpawnerTile;
import dev.shadowsoffire.apothic_spawners.modifiers.SpawnerModifier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jspecify.annotations.Nullable;

/**
 * Apothic Spawners 模块 Mixin 运行时回调容器（严禁放入 mixin 包）。
 */
public final class SpawnersHooks {
    private SpawnersHooks() {
    }

    public static EnchantSpawnerAttrEventJS.@Nullable SpawnerModify fireSpawnerModify(Player player, Level level, BlockPos pos,
                                                                            ApothSpawnerTile tile, SpawnerModifier modifier,
                                                                            ItemStack mainHand, ItemStack offHand) {
        if (!ApothEvents.SPAWNER_MODIFY.hasListeners()) {
            return null;
        }
        try {
            EnchantSpawnerAttrEventJS.SpawnerModify ev = new EnchantSpawnerAttrEventJS.SpawnerModify(
                    player, level, pos, tile,
                    ApothSpawnerWrapper.getEntityId(tile),
                    ApothSpawnerWrapper.readTileStats(tile),
                    mainHand, offHand, modifier.consumesOffhand()
            );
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
                    new EnchantSpawnerAttrEventJS.SpawnerSpawn(
                            level, pos, spawner, entity,
                            ApothSpawnerWrapper.readTileStats(spawner)
                    ));
            return !res.interruptFalse();
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.spawnerSpawn", t);
            return true;
        }
    }
}
