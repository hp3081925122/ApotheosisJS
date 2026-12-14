package com.hp.apotheosisjs.kubejs.event;

import com.hp.apotheosisjs.kubejs.wrapper.ApothSpawnerWrapper;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.shadowsoffire.apotheosis.ench.library.EnchLibraryTile;
import dev.shadowsoffire.apotheosis.ench.table.ApothEnchantmentMenu;
import dev.shadowsoffire.apotheosis.spawn.modifiers.SpawnerModifier;
import dev.shadowsoffire.apotheosis.spawn.spawner.ApothSpawnerTile;
import dev.shadowsoffire.attributeslib.api.AttributeChangedValueEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 附魔台、附魔库、刷怪笼改造与 AttributesLib 属性变化事件集合。
 */
public final class EnchantSpawnerAttrEventJS {
    private EnchantSpawnerAttrEventJS() {
    }

    /**
     * 附魔台面板属性动态修正事件（可按玩家、位置、待附魔物品动态修改 6 项面板属性与附魔黑名单）。
     */
    public static class TableStats extends EventJS {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack toEnchant;
        private float eterna;
        private float quanta;
        private float arcana;
        private float rectification;
        private int clues;
        private final Set<Enchantment> blacklist;
        private boolean treasure;

        public TableStats(Player player, Level level, BlockPos pos, ItemStack toEnchant, ApothEnchantmentMenu.TableStats base) {
            this.player = player;
            this.level = level;
            this.pos = pos;
            this.toEnchant = toEnchant;
            this.eterna = base.eterna();
            this.quanta = base.quanta();
            this.arcana = base.arcana();
            this.rectification = base.rectification();
            this.clues = base.clues();
            this.blacklist = new HashSet<>(base.blacklist());
            this.treasure = base.treasure();
        }

        public Player getPlayer() {
            return player;
        }

        public Level getLevel() {
            return level;
        }

        public BlockPos getPos() {
            return pos;
        }

        public ItemStack getItem() {
            return toEnchant;
        }

        public float getEterna() {
            return eterna;
        }

        public void setEterna(float eterna) {
            this.eterna = Math.max(0F, eterna);
        }

        public float getQuanta() {
            return quanta;
        }

        public void setQuanta(float quanta) {
            this.quanta = Math.max(0F, Math.min(100F, quanta));
        }

        public float getArcana() {
            return arcana;
        }

        public void setArcana(float arcana) {
            this.arcana = Math.max(0F, Math.min(100F, arcana));
        }

        public float getRectification() {
            return rectification;
        }

        public void setRectification(float rectification) {
            this.rectification = Math.max(-100F, Math.min(100F, rectification));
        }

        public int getClues() {
            return clues;
        }

        public void setClues(int clues) {
            this.clues = Math.max(0, clues);
        }

        public boolean isAllowsTreasure() {
            return treasure;
        }

        public void setAllowsTreasure(boolean treasure) {
            this.treasure = treasure;
        }

        public void blacklistEnchantment(String enchId) {
            if (enchId == null || enchId.isBlank()) {
                return;
            }
            Enchantment ench = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(enchId.trim()));
            if (ench != null) {
                blacklist.add(ench);
            }
        }

        public void allowEnchantment(String enchId) {
            if (enchId == null || enchId.isBlank()) {
                return;
            }
            Enchantment ench = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(enchId.trim()));
            if (ench != null) {
                blacklist.remove(ench);
            }
        }

        public ApothEnchantmentMenu.TableStats build() {
            return new ApothEnchantmentMenu.TableStats(eterna, quanta, arcana, rectification, clues, blacklist, treasure);
        }
    }

    /**
     * 附魔库存入附魔书拦截事件（cancel() 阻止存入）。
     */
    public static class LibraryDeposit extends EventJS {
        private final EnchLibraryTile library;
        private final ItemStack book;

        public LibraryDeposit(EnchLibraryTile library, ItemStack book) {
            this.library = library;
            this.book = book;
        }

        public Level getLevel() {
            return library.getLevel();
        }

        public BlockPos getPos() {
            return library.getBlockPos();
        }

        public EnchLibraryTile getLibrary() {
            return library;
        }

        public ItemStack getBook() {
            return book;
        }
    }

    /**
     * 附魔库提取附魔拦截事件（cancel() 阻止提取指定附魔或指定等级）。
     */
    public static class LibraryExtract extends EventJS {
        private final EnchLibraryTile library;
        private final Enchantment enchantment;
        private final int targetLevel;
        private final int currentLevel;

        public LibraryExtract(EnchLibraryTile library, Enchantment enchantment, int targetLevel, int currentLevel) {
            this.library = library;
            this.enchantment = enchantment;
            this.targetLevel = targetLevel;
            this.currentLevel = currentLevel;
        }

        public Level getLevel() {
            return library.getLevel();
        }

        public BlockPos getPos() {
            return library.getBlockPos();
        }

        public EnchLibraryTile getLibrary() {
            return library;
        }

        @Nullable
        public String getEnchantmentId() {
            ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(enchantment);
            return id != null ? id.toString() : null;
        }

        public Enchantment getEnchantment() {
            return enchantment;
        }

        public int getTargetLevel() {
            return targetLevel;
        }

        public int getCurrentLevel() {
            return currentLevel;
        }
    }

    /**
     * 刷怪笼右键改造拦截事件（cancel() 阻止本次改造；可改写是否消耗主副手物品）。
     */
    public static class SpawnerModify extends EventJS {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ApothSpawnerTile tile;
        private final SpawnerModifier modifier;
        private final ItemStack mainHand;
        private final ItemStack offHand;
        private boolean consumesMainHand = true;
        private boolean consumesOffHand;

        public SpawnerModify(Player player, Level level, BlockPos pos, ApothSpawnerTile tile, SpawnerModifier modifier, ItemStack mainHand, ItemStack offHand) {
            this.player = player;
            this.level = level;
            this.pos = pos;
            this.tile = tile;
            this.modifier = modifier;
            this.mainHand = mainHand;
            this.offHand = offHand;
            this.consumesOffHand = modifier.consumesOffhand();
        }

        public Player getPlayer() {
            return player;
        }

        public Level getLevel() {
            return level;
        }

        public BlockPos getPos() {
            return pos;
        }

        public ApothSpawnerTile getSpawner() {
            return tile;
        }

        @Nullable
        public String getEntityId() {
            return ApothSpawnerWrapper.getEntityId(tile);
        }

        public Map<String, Object> getStats() {
            return ApothSpawnerWrapper.readTileStats(tile);
        }

        public String getRecipeId() {
            return modifier.getId().toString();
        }

        public ItemStack getMainHand() {
            return mainHand;
        }

        public ItemStack getOffHand() {
            return offHand;
        }

        public boolean isConsumesMainHand() {
            return consumesMainHand;
        }

        public void setConsumesMainHand(boolean consumesMainHand) {
            this.consumesMainHand = consumesMainHand;
        }

        public boolean isConsumesOffHand() {
            return consumesOffHand;
        }

        public void setConsumesOffHand(boolean consumesOffHand) {
            this.consumesOffHand = consumesOffHand;
        }
    }

    /**
     * 刷怪笼生成实体前拦截事件（cancel() 阻止本次生成，也可直接修改 entity 装备/属性/NBT）。
     */
    public static class SpawnerSpawn extends EventJS {
        private final ServerLevel level;
        private final BlockPos pos;
        private final ApothSpawnerTile spawner;
        private final Entity entity;

        public SpawnerSpawn(ServerLevel level, BlockPos pos, ApothSpawnerTile spawner, Entity entity) {
            this.level = level;
            this.pos = pos;
            this.spawner = spawner;
            this.entity = entity;
        }

        public ServerLevel getLevel() {
            return level;
        }

        public BlockPos getPos() {
            return pos;
        }

        public ApothSpawnerTile getSpawner() {
            return spawner;
        }

        public Entity getEntity() {
            return entity;
        }

        @Nullable
        public String getEntityId() {
            ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
            return key != null ? key.toString() : null;
        }

        public Map<String, Object> getStats() {
            return ApothSpawnerWrapper.readTileStats(spawner);
        }

        @Nullable
        public Object getStat(String statId) {
            return ApothSpawnerWrapper.readTileStats(spawner).get(statId);
        }
    }

    /**
     * AttributesLib 属性数值变更事件（支持按属性 ID 过滤订阅）。
     */
    public static class AttributeChanged extends EventJS {
        private final AttributeChangedValueEvent forgeEvent;
        private final String attributeId;

        public AttributeChanged(AttributeChangedValueEvent forgeEvent, String attributeId) {
            this.forgeEvent = forgeEvent;
            this.attributeId = attributeId;
        }

        public LivingEntity getEntity() {
            return forgeEvent.getEntity();
        }

        public AttributeInstance getAttributeInstance() {
            return forgeEvent.getAttributeInstance();
        }

        public String getAttributeId() {
            return attributeId;
        }

        public double getOldValue() {
            return forgeEvent.getOldValue();
        }

        public double getNewValue() {
            return forgeEvent.getNewValue();
        }
    }
}
