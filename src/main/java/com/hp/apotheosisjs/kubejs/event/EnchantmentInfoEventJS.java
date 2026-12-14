package com.hp.apotheosisjs.kubejs.event;

import com.google.gson.JsonObject;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 附魔信息与等级上限覆盖事件（事件名：ApothEvents.enchantmentInfo）：
 * 在 26.1.2 中，Apothic Enchanting 将 EnchantmentInfo 迁移为 NeoForge 同步 DataMap（apothic_enchanting:enchantment_info），
 * 本事件在服务端数据生成阶段将脚本覆写条目输出为 DataMap JSON（apothic_enchanting:data_maps/enchantment/enchantment_info），
 * 自动与原版/数据包合并并同步到客户端。
 */
public class EnchantmentInfoEventJS implements KubeEvent {

    public record Modification(Identifier enchantmentId, Consumer<InfoBuilder> consumer) {
    }

    private final List<Modification> modifications = new ArrayList<>();
    private final Map<Identifier, Integer> hardCaps = new LinkedHashMap<>();

    public void modify(String enchantmentId, Consumer<InfoBuilder> consumer) {
        if (enchantmentId == null || enchantmentId.isBlank() || consumer == null) {
            return;
        }
        modifications.add(new Modification(Identifier.parse(enchantmentId.trim()), consumer));
    }

    /**
     * 设置指定附魔的绝对等级硬上限（对应 26.1.2 EnchantmentInfo.level_cap 字段）。
     */
    public void setHardCap(String enchantmentId, int hardCap) {
        if (enchantmentId == null || enchantmentId.isBlank()) {
            return;
        }
        hardCaps.put(Identifier.parse(enchantmentId.trim()), Math.max(1, Math.min(127, hardCap)));
    }

    public List<Modification> getModifications() {
        return modifications;
    }

    public Map<Identifier, Integer> getHardCaps() {
        return hardCaps;
    }

    /**
     * 将本事件收集到的附魔上限与功耗覆写合成为 NeoForge DataMap JSON 写入虚拟数据包。
     */
    public void emitData(KubeDataGenerator generator) {
        if (modifications.isEmpty() && hardCaps.isEmpty()) {
            return;
        }
        Map<Identifier, InfoBuilder> merged = new LinkedHashMap<>();
        for (Map.Entry<Identifier, Integer> cap : hardCaps.entrySet()) {
            InfoBuilder b = merged.computeIfAbsent(cap.getKey(), k -> new InfoBuilder());
            b.levelCap(cap.getValue());
        }
        for (Modification mod : modifications) {
            InfoBuilder b = merged.computeIfAbsent(mod.enchantmentId(), k -> new InfoBuilder());
            mod.consumer().accept(b);
        }

        JsonObject values = new JsonObject();
        for (Map.Entry<Identifier, InfoBuilder> entry : merged.entrySet()) {
            JsonObject infoObj = entry.getValue().toJson();
            if (!infoObj.isEmpty()) {
                values.add(entry.getKey().toString(), infoObj);
            }
        }
        if (values.isEmpty()) {
            return;
        }

        JsonObject root = new JsonObject();
        root.add("values", values);
        generator.json(
                Identifier.fromNamespaceAndPath("apothic_enchanting", "data_maps/enchantment/enchantment_info"),
                root
        );
    }

    public static class InfoBuilder {
        @Nullable
        private Integer maxLevel;
        @Nullable
        private Integer maxLootLevel;
        @Nullable
        private Integer maxAnvilCombineLevel;
        @Nullable
        private Integer levelCap;
        @Nullable
        private String minPowerExpr;
        @Nullable
        private String maxPowerExpr;

        public InfoBuilder() {
        }

        public int getMaxLevel() {
            return maxLevel != null ? maxLevel : -1;
        }

        public InfoBuilder maxLevel(int maxLevel) {
            this.maxLevel = Math.max(1, Math.min(127, maxLevel));
            return this;
        }

        public int getMaxLootLevel() {
            return maxLootLevel != null ? maxLootLevel : -1;
        }

        public InfoBuilder maxLootLevel(int maxLootLevel) {
            this.maxLootLevel = Math.max(1, Math.min(127, maxLootLevel));
            return this;
        }

        /**
         * 26.1.2 新增：获取铁砧合成允许达到的最大等级（未覆写时返回 -1）。
         */
        public int getMaxAnvilCombineLevel() {
            return maxAnvilCombineLevel != null ? maxAnvilCombineLevel : -1;
        }

        /**
         * 26.1.2 新增：设置铁砧合成允许达到的最大等级。
         */
        public InfoBuilder maxAnvilCombineLevel(int maxAnvilCombineLevel) {
            this.maxAnvilCombineLevel = Math.max(1, Math.min(127, maxAnvilCombineLevel));
            return this;
        }

        public int getLevelCap() {
            return levelCap != null ? levelCap : -1;
        }

        public InfoBuilder levelCap(int levelCap) {
            this.levelCap = Math.max(-1, Math.min(127, levelCap));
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

        JsonObject toJson() {
            JsonObject obj = new JsonObject();
            if (maxLevel != null) {
                obj.addProperty("max_level", maxLevel);
            }
            if (maxLootLevel != null) {
                obj.addProperty("max_loot_level", maxLootLevel);
            }
            if (maxAnvilCombineLevel != null) {
                obj.addProperty("max_anvil_combine_level", maxAnvilCombineLevel);
            }
            if (levelCap != null) {
                obj.addProperty("level_cap", levelCap);
            }
            if (minPowerExpr != null) {
                JsonObject fn = new JsonObject();
                fn.addProperty("type", "expression");
                fn.addProperty("expression", minPowerExpr);
                obj.add("min_power", fn);
            }
            if (maxPowerExpr != null) {
                JsonObject fn = new JsonObject();
                fn.addProperty("type", "expression");
                fn.addProperty("expression", maxPowerExpr);
                obj.add("max_power", fn);
            }
            return obj;
        }
    }
}
