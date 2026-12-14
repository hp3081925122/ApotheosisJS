package com.hp.apotheosisjs.kubejs.event;

import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 附魔台、附魔库、刷怪笼改造与属性变化事件集合（纯原版类型签名，保证软依赖隔离）。
 */
public final class EnchantSpawnerAttrEventJS {
    private EnchantSpawnerAttrEventJS() {
    }

    /**
     * 附魔台面板属性动态修正事件（1.21.1：eterna / quanta / arcana / clues / treasure / stable / blacklist）。
     */
    public static class TableStats implements KubeEvent {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack toEnchant;
        private float eterna;
        private float quanta;
        private float arcana;
        private int clues;
        private final Set<ResourceLocation> blacklist;
        private boolean treasure;
        private boolean stable;

        public TableStats(Player player, Level level, BlockPos pos, ItemStack toEnchant,
                          float eterna, float quanta, float arcana, int clues,
                          Set<ResourceLocation> blacklist, boolean treasure, boolean stable) {
            this.player = player;
            this.level = level;
            this.pos = pos;
            this.toEnchant = toEnchant;
            this.eterna = eterna;
            this.quanta = quanta;
            this.arcana = arcana;
            this.clues = clues;
            this.blacklist = new HashSet<>(blacklist);
            this.treasure = treasure;
            this.stable = stable;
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

        public boolean isStable() {
            return stable;
        }

        public void setStable(boolean stable) {
            this.stable = stable;
        }

        /**
         * 1.20.1 兼容方法：1.21.1 Apothic Enchanting 用 stable 替代了 rectification。
         */
        public float getRectification() {
            return stable ? 100F : 0F;
        }

        public void setRectification(float rectification) {
            this.stable = rectification > 0F;
        }

        public Set<ResourceLocation> getBlacklistIds() {
            return blacklist;
        }

        public void blacklistEnchantment(String enchId) {
            if (enchId != null && !enchId.isBlank()) {
                blacklist.add(ResourceLocation.parse(enchId.trim()));
            }
        }

        public void allowEnchantment(String enchId) {
            if (enchId != null && !enchId.isBlank()) {
                blacklist.remove(ResourceLocation.parse(enchId.trim()));
            }
        }
    }

    public static class LibraryDeposit implements KubeEvent {
        private final BlockEntity library;
        private final ItemStack book;

        public LibraryDeposit(BlockEntity library, ItemStack book) {
            this.library = library;
            this.book = book;
        }

        public Level getLevel() {
            return library.getLevel();
        }

        public BlockPos getPos() {
            return library.getBlockPos();
        }

        public BlockEntity getLibrary() {
            return library;
        }

        public ItemStack getBook() {
            return book;
        }
    }

    public static class LibraryExtract implements KubeEvent {
        private final BlockEntity library;
        @Nullable
        private final String enchantmentId;
        private final int targetLevel;
        private final int currentLevel;

        public LibraryExtract(BlockEntity library, @Nullable String enchantmentId, int targetLevel, int currentLevel) {
            this.library = library;
            this.enchantmentId = enchantmentId;
            this.targetLevel = targetLevel;
            this.currentLevel = currentLevel;
        }

        public Level getLevel() {
            return library.getLevel();
        }

        public BlockPos getPos() {
            return library.getBlockPos();
        }

        public BlockEntity getLibrary() {
            return library;
        }

        @Nullable
        public String getEnchantmentId() {
            return enchantmentId;
        }

        public int getTargetLevel() {
            return targetLevel;
        }

        public int getCurrentLevel() {
            return currentLevel;
        }
    }

    public static class SpawnerModify implements KubeEvent {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final BlockEntity tile;
        @Nullable
        private final String entityId;
        private final Map<String, Object> stats;
        private final ItemStack mainHand;
        private final ItemStack offHand;
        private boolean consumesMainHand = true;
        private boolean consumesOffHand;

        public SpawnerModify(Player player, Level level, BlockPos pos, BlockEntity tile, @Nullable String entityId,
                             Map<String, Object> stats, ItemStack mainHand, ItemStack offHand, boolean defaultConsumesOffHand) {
            this.player = player;
            this.level = level;
            this.pos = pos;
            this.tile = tile;
            this.entityId = entityId;
            this.stats = stats;
            this.mainHand = mainHand;
            this.offHand = offHand;
            this.consumesOffHand = defaultConsumesOffHand;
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

        public BlockEntity getSpawner() {
            return tile;
        }

        @Nullable
        public String getEntityId() {
            return entityId;
        }

        public Map<String, Object> getStats() {
            return stats;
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

    public static class SpawnerSpawn implements KubeEvent {
        private final ServerLevel level;
        private final BlockPos pos;
        private final BlockEntity spawner;
        private final Entity entity;
        private final Map<String, Object> stats;

        public SpawnerSpawn(ServerLevel level, BlockPos pos, BlockEntity spawner, Entity entity, Map<String, Object> stats) {
            this.level = level;
            this.pos = pos;
            this.spawner = spawner;
            this.entity = entity;
            this.stats = stats;
        }

        public ServerLevel getLevel() {
            return level;
        }

        public BlockPos getPos() {
            return pos;
        }

        public BlockEntity getSpawner() {
            return spawner;
        }

        public Entity getEntity() {
            return entity;
        }

        @Nullable
        public String getEntityId() {
            ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
            return key != null ? key.toString() : null;
        }

        public Map<String, Object> getStats() {
            return stats;
        }

        @Nullable
        public Object getStat(String statId) {
            if (statId == null) {
                return null;
            }
            Object direct = stats.get(statId);
            if (direct != null) {
                return direct;
            }
            return stats.get("apothic_spawners:" + statId);
        }
    }

    /**
     * 1.20.1 保留声明：Apothic Attributes 1.21.1 上游已移除 AttributeChangedValueEvent。
     */
    public static class AttributeChanged implements KubeEvent {
        private final LivingEntity entity;
        private final AttributeInstance instance;
        private final String attributeId;
        private final double oldValue;
        private final double newValue;

        public AttributeChanged(LivingEntity entity, AttributeInstance instance, String attributeId, double oldValue, double newValue) {
            this.entity = entity;
            this.instance = instance;
            this.attributeId = attributeId;
            this.oldValue = oldValue;
            this.newValue = newValue;
        }

        public LivingEntity getEntity() {
            return entity;
        }

        public AttributeInstance getAttributeInstance() {
            return instance;
        }

        public String getAttributeId() {
            return attributeId;
        }

        public double getOldValue() {
            return oldValue;
        }

        public double getNewValue() {
            return newValue;
        }
    }
}
