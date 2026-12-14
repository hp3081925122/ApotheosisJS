package com.hp.apotheosisjs.kubejs.event;

import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 附魔信息与等级上限覆盖事件（事件名：ApothEvents.enchantmentInfo）：
 * 在 1.21.1 每次服务端数据包重载时收集脚本修改，并由 EnchantingBridge 写入 ApothicEnchanting.ENCHANTMENT_INFO 与 ENCH_HARD_CAPS。
 */
public class EnchantmentInfoEventJS implements KubeEvent {

    public record Modification(ResourceLocation enchantmentId, Consumer<InfoBuilder> consumer) {
    }

    private final List<Modification> modifications = new ArrayList<>();
    private final Map<ResourceLocation, Integer> hardCaps = new LinkedHashMap<>();

    public void modify(String enchantmentId, Consumer<InfoBuilder> consumer) {
        if (enchantmentId == null || enchantmentId.isBlank() || consumer == null) {
            return;
        }
        modifications.add(new Modification(ResourceLocation.parse(enchantmentId.trim()), consumer));
    }

    public void setHardCap(String enchantmentId, int hardCap) {
        if (enchantmentId == null || enchantmentId.isBlank()) {
            return;
        }
        hardCaps.put(ResourceLocation.parse(enchantmentId.trim()), Math.max(1, Math.min(127, hardCap)));
    }

    public List<Modification> getModifications() {
        return modifications;
    }

    public Map<ResourceLocation, Integer> getHardCaps() {
        return hardCaps;
    }

    public static class InfoBuilder {
        private int maxLevel;
        private int maxLootLevel;
        private int levelCap;
        @Nullable
        private String minPowerExpr;
        @Nullable
        private String maxPowerExpr;

        public InfoBuilder(int maxLevel, int maxLootLevel, int levelCap) {
            this.maxLevel = maxLevel;
            this.maxLootLevel = maxLootLevel;
            this.levelCap = levelCap;
        }

        public int getMaxLevel() {
            return maxLevel;
        }

        public InfoBuilder maxLevel(int maxLevel) {
            this.maxLevel = Math.max(1, Math.min(127, maxLevel));
            return this;
        }

        public int getMaxLootLevel() {
            return maxLootLevel;
        }

        public InfoBuilder maxLootLevel(int maxLootLevel) {
            this.maxLootLevel = Math.max(1, Math.min(127, maxLootLevel));
            return this;
        }

        public int getLevelCap() {
            return levelCap;
        }

        public InfoBuilder levelCap(int levelCap) {
            this.levelCap = Math.max(1, Math.min(127, levelCap));
            return this;
        }

        @Nullable
        public String getMinPowerExpr() {
            return minPowerExpr;
        }

        /**
         * 使用表达式字符串设置最小功耗公式（变量名为 x，例如 "10 * x"），自动支持网络同步。
         */
        public InfoBuilder minPowerExpr(String expression) {
            if (expression != null && !expression.isBlank()) {
                this.minPowerExpr = expression.trim();
            }
            return this;
        }

        @Nullable
        public String getMaxPowerExpr() {
            return maxPowerExpr;
        }

        /**
         * 使用表达式字符串设置最大功耗公式（变量名为 x，例如 "10 * x + 50"），自动支持网络同步。
         */
        public InfoBuilder maxPowerExpr(String expression) {
            if (expression != null && !expression.isBlank()) {
                this.maxPowerExpr = expression.trim();
            }
            return this;
        }
    }
}
