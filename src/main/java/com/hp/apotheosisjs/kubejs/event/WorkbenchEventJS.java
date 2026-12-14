package com.hp.apotheosisjs.kubejs.event;

import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jspecify.annotations.Nullable;
import java.util.List;

/**
 * 神话重铸台、强化台与拆解台运行时拦截事件（不直接引用 apotheosis 类）。
 */
public final class WorkbenchEventJS {
    private WorkbenchEventJS() {
    }

    public static class CanReforge implements KubeEvent {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack input;
        @Nullable
        private final String targetRarity;
        private final int slotIndex;

        public CanReforge(Player player, Level level, BlockPos pos, ItemStack input, @Nullable String targetRarity, int slotIndex) {
            this.player = player;
            this.level = level;
            this.pos = pos;
            this.input = input;
            this.targetRarity = targetRarity;
            this.slotIndex = slotIndex;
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

        public ItemStack getInput() {
            return input;
        }

        @Nullable
        public String getTargetRarity() {
            return targetRarity;
        }

        public int getSlotIndex() {
            return slotIndex;
        }
    }

    public static class ReforgeCost implements KubeEvent {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack input;
        @Nullable
        private final String targetRarity;
        private int sigilCost;
        private int materialCost;
        private int levelCost;

        public ReforgeCost(Player player, Level level, BlockPos pos, ItemStack input, @Nullable String targetRarity,
                           int sigilCost, int materialCost, int levelCost) {
            this.player = player;
            this.level = level;
            this.pos = pos;
            this.input = input;
            this.targetRarity = targetRarity;
            this.sigilCost = sigilCost;
            this.materialCost = materialCost;
            this.levelCost = levelCost;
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

        public ItemStack getInput() {
            return input;
        }

        @Nullable
        public String getTargetRarity() {
            return targetRarity;
        }

        public int getSigilCost() {
            return sigilCost;
        }

        public void setSigilCost(int sigilCost) {
            this.sigilCost = Math.max(0, sigilCost);
        }

        public int getMaterialCost() {
            return materialCost;
        }

        public void setMaterialCost(int materialCost) {
            this.materialCost = Math.max(0, materialCost);
        }

        public int getLevelCost() {
            return levelCost;
        }

        public void setLevelCost(int levelCost) {
            this.levelCost = Math.max(0, levelCost);
        }
    }

    public static class ReforgePreview implements KubeEvent {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack input;
        @Nullable
        private final String targetRarity;
        private final int slotIndex;
        private ItemStack output;

        public ReforgePreview(Player player, Level level, BlockPos pos, ItemStack input, @Nullable String targetRarity, int slotIndex, ItemStack output) {
            this.player = player;
            this.level = level;
            this.pos = pos;
            this.input = input;
            this.targetRarity = targetRarity;
            this.slotIndex = slotIndex;
            this.output = output;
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

        public ItemStack getInput() {
            return input;
        }

        @Nullable
        public String getTargetRarity() {
            return targetRarity;
        }

        public int getSlotIndex() {
            return slotIndex;
        }

        public ItemStack getOutput() {
            return output;
        }

        public void setOutput(ItemStack output) {
            if (output != null) {
                this.output = output;
            }
        }
    }

    public static class ReforgeComplete implements KubeEvent {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack originalInput;
        private final ItemStack result;
        @Nullable
        private final String targetRarity;
        private final int slotIndex;

        public ReforgeComplete(Player player, Level level, BlockPos pos, ItemStack originalInput, ItemStack result, @Nullable String targetRarity, int slotIndex) {
            this.player = player;
            this.level = level;
            this.pos = pos;
            this.originalInput = originalInput;
            this.result = result;
            this.targetRarity = targetRarity;
            this.slotIndex = slotIndex;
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

        public ItemStack getOriginalInput() {
            return originalInput;
        }

        public ItemStack getResult() {
            return result;
        }

        @Nullable
        public String getTargetRarity() {
            return targetRarity;
        }

        public int getSlotIndex() {
            return slotIndex;
        }
    }

    /**
     * 强化台词条升级/重随拦截与参数改写事件：
     * cancel() 阻止操作；支持动态调整符印消耗、经验等级消耗、升级步长、最高等级上限（支持突破 1.0 至 2.0）以及强制指定重随目标词条。
     */
    public static class Augment implements KubeEvent {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack stack;
        private final String affixId;
        private final String rarity;
        private final float affixLevel;
        private final boolean reroll;
        private int sigilCost;
        private int levelCost;
        private float upgradeStep = 0.25F;
        private float maxLevel = 1.0F;
        @Nullable
        private String overrideAffixId;
        private float overrideLevel = -1F;

        public Augment(Player player, Level level, BlockPos pos, ItemStack stack, String affixId, String rarity,
                       float affixLevel, boolean reroll, int defaultSigilCost, int defaultLevelCost) {
            this.player = player;
            this.level = level;
            this.pos = pos;
            this.stack = stack;
            this.affixId = affixId;
            this.rarity = rarity;
            this.affixLevel = affixLevel;
            this.reroll = reroll;
            this.sigilCost = defaultSigilCost;
            this.levelCost = defaultLevelCost;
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

        public ItemStack getStack() {
            return stack;
        }

        public String getAffixId() {
            return affixId;
        }

        public String getRarity() {
            return rarity;
        }

        public float getAffixLevel() {
            return affixLevel;
        }

        public boolean isReroll() {
            return reroll;
        }

        public boolean isUpgrade() {
            return !reroll;
        }

        public int getSigilCost() {
            return sigilCost;
        }

        public void setSigilCost(int sigilCost) {
            this.sigilCost = Math.max(0, sigilCost);
        }

        public int getLevelCost() {
            return levelCost;
        }

        public void setLevelCost(int levelCost) {
            this.levelCost = Math.max(0, levelCost);
        }

        public float getUpgradeStep() {
            return upgradeStep;
        }

        public void setUpgradeStep(float upgradeStep) {
            this.upgradeStep = Math.max(0F, upgradeStep);
        }

        public float getMaxLevel() {
            return maxLevel;
        }

        public void setMaxLevel(float maxLevel) {
            this.maxLevel = Math.max(0F, Math.min(2.0F, maxLevel));
        }

        @Nullable
        public String getOverrideAffixId() {
            return overrideAffixId;
        }

        public float getOverrideLevel() {
            return overrideLevel;
        }

        public void setResultAffix(String affixId, float level) {
            this.overrideAffixId = affixId;
            this.overrideLevel = level;
        }

        public void setResultAffix(String affixId) {
            setResultAffix(affixId, -1F);
        }
    }

    public static class Salvage implements KubeEvent {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack input;
        private final List<ItemStack> outputs;

        public Salvage(Player player, Level level, BlockPos pos, ItemStack input, List<ItemStack> outputs) {
            this.player = player;
            this.level = level;
            this.pos = pos;
            this.input = input;
            this.outputs = outputs;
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

        public ItemStack getInput() {
            return input;
        }

        public List<ItemStack> getOutputs() {
            return outputs;
        }

        public void addOutput(ItemStack stack) {
            if (stack != null && !stack.isEmpty()) {
                outputs.add(stack.copy());
            }
        }

        public void clearOutputs() {
            outputs.clear();
        }
    }
}
