package com.hp.apotheosisjs.kubejs.event;

import com.hp.apotheosisjs.ApotheosisJS;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.shadowsoffire.apotheosis.ench.EnchModule;
import dev.shadowsoffire.apotheosis.ench.EnchantmentInfo;
import dev.shadowsoffire.apotheosis.ench.EnchantmentInfo.ExpressionPowerFunc;
import dev.shadowsoffire.apotheosis.ench.EnchantmentInfo.PowerFunc;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;

/**
 * 附魔信息与等级上限覆盖事件（事件名：ApothEvents.enchantmentInfo）：
 * 在启动完成与每次 Apotheosis 配置重载后自动触发，动态覆盖 EnchModule.ENCHANTMENT_INFO。
 */
public class EnchantmentInfoEventJS extends EventJS {
    /**
     * 修改指定附魔在神话附魔体系中的等级上限、宝藏/可发现/战利品/交易标记及功耗公式。
     */
    public void modify(String enchantmentId, Consumer<InfoBuilder> consumer) {
        if (enchantmentId == null || enchantmentId.isBlank() || consumer == null) {
            return;
        }
        Enchantment ench = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(enchantmentId.trim()));
        if (ench == null) {
            ApotheosisJS.LOGGER.warn("[ApotheosisJS] Unknown enchantment '{}' in ApothEvents.enchantmentInfo.", enchantmentId);
            return;
        }
        EnchantmentInfo existing = EnchModule.ENCHANTMENT_INFO.getOrDefault(ench, new EnchantmentInfo(ench));
        InfoBuilder builder = new InfoBuilder(ench, existing);
        consumer.accept(builder);
        EnchModule.ENCHANTMENT_INFO.put(ench, builder.build());
    }

    /**
     * 设置指定附魔的硬上限（对应 EnchModule.ENCH_HARD_CAPS，最高 127）。
     */
    public void setHardCap(String enchantmentId, int hardCap) {
        if (enchantmentId == null || enchantmentId.isBlank()) {
            return;
        }
        Enchantment ench = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(enchantmentId.trim()));
        if (ench != null) {
            EnchModule.ENCH_HARD_CAPS.put(ench, Math.max(1, Math.min(127, hardCap)));
        }
    }

    public static class InfoBuilder {
        private final Enchantment ench;
        private int maxLevel;
        private int maxLootLevel;
        private PowerFunc maxPower;
        private PowerFunc minPower;
        private boolean treasure;
        private boolean discoverable;
        private boolean lootable;
        private boolean tradeable;

        InfoBuilder(Enchantment ench, EnchantmentInfo base) {
            this.ench = ench;
            this.maxLevel = base.getMaxLevel();
            this.maxLootLevel = base.getMaxLootLevel();
            this.maxPower = base::getMaxPower;
            this.minPower = base::getMinPower;
            this.treasure = base.isTreasure();
            this.discoverable = base.isDiscoverable();
            this.lootable = base.isLootable();
            this.tradeable = base.isTradeable();
        }

        public InfoBuilder maxLevel(int maxLevel) {
            this.maxLevel = Math.max(1, Math.min(127, maxLevel));
            return this;
        }

        public InfoBuilder maxLootLevel(int maxLootLevel) {
            this.maxLootLevel = Math.max(1, Math.min(127, maxLootLevel));
            return this;
        }

        public InfoBuilder treasure(boolean treasure) {
            this.treasure = treasure;
            return this;
        }

        public InfoBuilder discoverable(boolean discoverable) {
            this.discoverable = discoverable;
            return this;
        }

        public InfoBuilder lootable(boolean lootable) {
            this.lootable = lootable;
            return this;
        }

        public InfoBuilder tradeable(boolean tradeable) {
            this.tradeable = tradeable;
            return this;
        }

        /**
         * 使用表达式字符串设置最小功耗公式（变量名为 x，例如 "10 * x"）。
         */
        public InfoBuilder minPowerExpr(String expression) {
            if (expression != null && !expression.isBlank()) {
                this.minPower = new ExpressionPowerFunc(expression.trim());
            }
            return this;
        }

        /**
         * 使用表达式字符串设置最大功耗公式（变量名为 x，例如 "10 * x + 50"）。
         */
        public InfoBuilder maxPowerExpr(String expression) {
            if (expression != null && !expression.isBlank()) {
                this.maxPower = new ExpressionPowerFunc(expression.trim());
            }
            return this;
        }

        /**
         * 使用 JS 回调函数动态计算最小功耗。
         */
        public InfoBuilder minPowerFn(IntUnaryOperator fn) {
            if (fn != null) {
                this.minPower = fn::applyAsInt;
            }
            return this;
        }

        /**
         * 使用 JS 回调函数动态计算最大功耗。
         */
        public InfoBuilder maxPowerFn(IntUnaryOperator fn) {
            if (fn != null) {
                this.maxPower = fn::applyAsInt;
            }
            return this;
        }

        EnchantmentInfo build() {
            return new EnchantmentInfo(ench, maxLevel, maxLootLevel, maxPower, minPower, treasure, discoverable, lootable, tradeable);
        }
    }
}
