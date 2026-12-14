package com.hp.apotheosisjs.kubejs.event;

import dev.latvian.mods.kubejs.event.EventJS;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 神话重铸台、强化台与拆解台运行时拦截事件。
 */
public final class WorkbenchEventJS {
    private WorkbenchEventJS() {
    }

    /**
     * 重铸资格校验事件（cancel() 可禁止本次重铸，例如禁止已带词条装备再次重铸）。
     */
    public static class CanReforge extends EventJS {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack input;
        private final LootRarity targetRarity;
        private final int slotIndex;

        public CanReforge(Player player, Level level, BlockPos pos, ItemStack input, LootRarity targetRarity, int slotIndex) {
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
            return targetRarity != null ? RarityRegistry.INSTANCE.getKey(targetRarity).toString() : null;
        }

        public int getSlotIndex() {
            return slotIndex;
        }
    }

    /**
     * 重铸消耗动态修改事件（实时同步 GUI 显示与实际扣除的材料、符印与经验等级）。
     */
    public static class ReforgeCost extends EventJS {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack input;
        private final LootRarity targetRarity;
        private int sigilCost;
        private int materialCost;
        private int levelCost;

        public ReforgeCost(Player player, Level level, BlockPos pos, ItemStack input, LootRarity targetRarity,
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
            return targetRarity != null ? RarityRegistry.INSTANCE.getKey(targetRarity).toString() : null;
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

    /**
     * 重铸预览生成事件（可修改即将呈现给玩家的候选产物）。
     */
    public static class ReforgePreview extends EventJS {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack input;
        private final LootRarity targetRarity;
        private final int slotIndex;
        private ItemStack output;

        public ReforgePreview(Player player, Level level, BlockPos pos, ItemStack input, LootRarity targetRarity, int slotIndex, ItemStack output) {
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
            return targetRarity != null ? RarityRegistry.INSTANCE.getKey(targetRarity).toString() : null;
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

    /**
     * 重铸完成回调事件（玩家取走重铸产物后触发）。
     */
    public static class ReforgeComplete extends EventJS {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack originalInput;
        private final ItemStack result;
        private final LootRarity targetRarity;
        private final int slotIndex;

        public ReforgeComplete(Player player, Level level, BlockPos pos, ItemStack originalInput, ItemStack result, LootRarity targetRarity, int slotIndex) {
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
            return targetRarity != null ? RarityRegistry.INSTANCE.getKey(targetRarity).toString() : null;
        }

        public int getSlotIndex() {
            return slotIndex;
        }
    }

    /**
     * 强化台词条升级/重随拦截与参数改写事件：
     * cancel() 可阻止操作；可动态调整符印消耗、升级步长、最高等级上限（支持突破 1.0）以及重随目标词条。
     */
    public static class Augment extends EventJS {
        private final Player player;
        private final Level level;
        private final BlockPos pos;
        private final ItemStack stack;
        private final AffixInstance selectedAffix;
        private final boolean reroll;
        private int sigilCost;
        private float upgradeStep = 0.25F;
        private float maxLevel = 1.0F;
        @Nullable
        private String overrideAffixId;
        private float overrideLevel = -1F;

        public Augment(Player player, Level level, BlockPos pos, ItemStack stack, AffixInstance selectedAffix, boolean reroll) {
            this.player = player;
            this.level = level;
            this.pos = pos;
            this.stack = stack;
            this.selectedAffix = selectedAffix;
            this.reroll = reroll;
            this.sigilCost = reroll ? 1 : 2;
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
            return selectedAffix.affix().getId().toString();
        }

        public String getRarity() {
            return selectedAffix.rarity().getId().toString();
        }

        public float getAffixLevel() {
            return selectedAffix.level();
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
            this.maxLevel = Math.max(0F, maxLevel);
        }

        @Nullable
        public String getOverrideAffixId() {
            return overrideAffixId;
        }

        public float getOverrideLevel() {
            return overrideLevel;
        }

        /**
         * 在重随模式下强制指定产出词条与等级（level < 0 表示随机等级）。
         */
        public void setResultAffix(String affixId, float level) {
            this.overrideAffixId = affixId;
            this.overrideLevel = level;
        }

        public void setResultAffix(String affixId) {
            setResultAffix(affixId, -1F);
        }
    }

    /**
     * 拆解台单件物品拆解前拦截事件：
     * cancel() 可保护该装备不被拆解；也可直接增删或替换 outputs 列表。
     */
    public static class Salvage extends EventJS {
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
