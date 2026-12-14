package com.hp.apotheosisjs.kubejs.event;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hp.apotheosisjs.ApotheosisJS;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * 自定义 JS 驱动词条注册事件（事件名：ApothEvents.scriptedAffixes）：
 * 自动生成 1.21.1 格式的 apotheosis:affixes/<path>.json（含 definition.affix_type 与 TieredWeights）并绑定运行时 JS 回调。
 */
public class ScriptedAffixEventJS implements KubeEvent {
    private static final String[] ALL_TIERS = { "haven", "frontier", "ascent", "summit", "pinnacle" };

    private final boolean serverSide;
    private final List<Entry> dataEntries = new ArrayList<>();

    private record Entry(Identifier fileId, JsonObject json) {
    }

    public ScriptedAffixEventJS(boolean serverSide) {
        this.serverSide = serverSide;
    }

    public void create(String id, Consumer<Builder> consumer) {
        if (id == null || id.isBlank() || consumer == null) {
            return;
        }
        String trimmed = id.trim();
        Identifier rl = trimmed.contains(":")
                ? Identifier.parse(trimmed)
                : Identifier.fromNamespaceAndPath(ApotheosisJS.MOD_ID, trimmed);
        Builder builder = new Builder(rl);
        consumer.accept(builder);
        ScriptedAffixCallbacks.putHandler(rl.toString(), builder.handler, serverSide);
        if (serverSide) {
            // Placebo 10.0.2 动态注册表使用 <namespace>/<path> 二级目录：apotheosis/affixes
            Identifier fileId = Identifier.fromNamespaceAndPath(rl.getNamespace(), "apotheosis/affixes/" + rl.getPath());
            dataEntries.add(new Entry(fileId, builder.toJson()));
        }
    }

    public void bindHandler(String handlerId, Consumer<HandlerBuilder> consumer) {
        if (handlerId == null || handlerId.isBlank() || consumer == null) {
            return;
        }
        ScriptedAffixCallbacks.ScriptedHandler handler = new ScriptedAffixCallbacks.ScriptedHandler();
        consumer.accept(new HandlerBuilder(handler));
        ScriptedAffixCallbacks.putHandler(handlerId.trim(), handler, serverSide);
    }

    public void emitData(KubeDataGenerator generator) {
        for (Entry entry : dataEntries) {
            generator.json(entry.fileId(), entry.json());
        }
    }

    public static class HandlerBuilder {
        final ScriptedAffixCallbacks.ScriptedHandler handler;

        HandlerBuilder(ScriptedAffixCallbacks.ScriptedHandler handler) {
            this.handler = handler;
        }

        public HandlerBuilder descriptionFn(Function<ScriptedAffixCallbacks.Context, Component> fn) {
            this.handler.descriptionFn = fn;
            return this;
        }

        public HandlerBuilder onPostAttack(Consumer<ScriptedAffixCallbacks.Context> fn) {
            this.handler.onPostAttack = fn;
            return this;
        }

        public HandlerBuilder onPostHurt(Consumer<ScriptedAffixCallbacks.Context> fn) {
            this.handler.onPostHurt = fn;
            return this;
        }

        public HandlerBuilder onHurt(Consumer<ScriptedAffixCallbacks.Context> fn) {
            this.handler.onHurt = fn;
            return this;
        }

        public HandlerBuilder onBlockBreak(Consumer<ScriptedAffixCallbacks.Context> fn) {
            this.handler.onBlockBreak = fn;
            return this;
        }

        public HandlerBuilder onProjectileFired(Consumer<ScriptedAffixCallbacks.Context> fn) {
            this.handler.onProjectileFired = fn;
            return this;
        }

        public HandlerBuilder onArrowFired(Consumer<ScriptedAffixCallbacks.Context> fn) {
            return onProjectileFired(fn);
        }

        public HandlerBuilder onProjectileImpact(Consumer<ScriptedAffixCallbacks.Context> fn) {
            this.handler.onProjectileImpact = fn;
            return this;
        }

        public HandlerBuilder onArrowImpact(Consumer<ScriptedAffixCallbacks.Context> fn) {
            return onProjectileImpact(fn);
        }

        public HandlerBuilder onShieldBlock(Consumer<ScriptedAffixCallbacks.Context> fn) {
            this.handler.onShieldBlock = fn;
            return this;
        }

        public HandlerBuilder onItemUse(Consumer<ScriptedAffixCallbacks.Context> fn) {
            this.handler.onItemUse = fn;
            return this;
        }

        public HandlerBuilder damageBonus(ToDoubleFunction<ScriptedAffixCallbacks.Context> fn) {
            this.handler.damageBonusFn = fn;
            return this;
        }

        public HandlerBuilder damageProtection(ToDoubleFunction<ScriptedAffixCallbacks.Context> fn) {
            this.handler.damageProtectionFn = fn;
            return this;
        }

        public HandlerBuilder durabilityBonus(ToDoubleFunction<ScriptedAffixCallbacks.Context> fn) {
            this.handler.durabilityBonusFn = fn;
            return this;
        }
    }

    public static class Builder extends HandlerBuilder {
        private final Identifier id;
        private String affixType = "ability";
        private final List<String> exclusiveSet = new ArrayList<>();
        private final List<String> categories = new ArrayList<>();
        private final Map<String, int[]> tierWeights = new LinkedHashMap<>();
        private int defaultWeight = 25;
        private float defaultQuality = 0F;
        private String minRarity = "apotheosis:common";
        private String maxRarity = "apotheosis:mythic";
        private String description = "";
        private String prefix = "";
        private String suffix = "";
        private boolean telepathy = false;

        Builder(Identifier id) {
            super(new ScriptedAffixCallbacks.ScriptedHandler());
            this.id = id;
        }

        public Builder affixType(String type) {
            if (type != null && !type.isBlank()) {
                this.affixType = type.trim().toLowerCase(Locale.ROOT);
            }
            return this;
        }

        public Builder exclusiveSet(List<String> affixes) {
            if (affixes != null) {
                for (String a : affixes) {
                    if (a != null && !a.isBlank()) {
                        this.exclusiveSet.add(a.trim());
                    }
                }
            }
            return this;
        }

        public Builder exclusive(String affixId) {
            if (affixId != null && !affixId.isBlank()) {
                this.exclusiveSet.add(affixId.trim());
            }
            return this;
        }

        public Builder categories(List<String> categories) {
            if (categories != null) {
                for (String c : categories) {
                    if (c != null && !c.isBlank()) {
                        this.categories.add(normalizeCategory(c));
                    }
                }
            }
            return this;
        }

        public Builder category(String category) {
            if (category != null && !category.isBlank()) {
                this.categories.add(normalizeCategory(category));
            }
            return this;
        }

        /**
         * 设置所有世界等级的默认抽取权重与幸运质量系数。
         */
        public Builder weight(int weight, float quality) {
            this.defaultWeight = Math.max(0, weight);
            this.defaultQuality = quality;
            return this;
        }

        public Builder weight(int weight) {
            return weight(weight, 0F);
        }

        /**
         * 为指定世界等级（haven / frontier / ascent / summit / pinnacle）单独指定权重与质量。
         */
        public Builder tierWeight(String tier, int weight, float quality) {
            if (tier != null && !tier.isBlank()) {
                this.tierWeights.put(tier.trim().toLowerCase(Locale.ROOT), new int[] { Math.max(0, weight), Float.floatToRawIntBits(quality) });
            }
            return this;
        }

        public Builder minRarity(String rarityId) {
            if (rarityId != null && !rarityId.isBlank()) {
                this.minRarity = rarityId.contains(":") ? rarityId.trim() : "apotheosis:" + rarityId.trim();
            }
            return this;
        }

        public Builder maxRarity(String rarityId) {
            if (rarityId != null && !rarityId.isBlank()) {
                this.maxRarity = rarityId.contains(":") ? rarityId.trim() : "apotheosis:" + rarityId.trim();
            }
            return this;
        }

        public Builder description(String desc) {
            this.description = desc == null ? "" : desc;
            return this;
        }

        public Builder prefix(String prefix) {
            this.prefix = prefix == null ? "" : prefix;
            return this;
        }

        public Builder suffix(String suffix) {
            this.suffix = suffix == null ? "" : suffix;
            return this;
        }

        public Builder telepathy(boolean telepathy) {
            this.telepathy = telepathy;
            return this;
        }

        private static String normalizeCategory(String raw) {
            String trimmed = raw.trim().toLowerCase(Locale.ROOT);
            // 1.20.1 的 "sword" / "heavy_weapon" 在 1.21.1 已合并为 "apotheosis:melee_weapon"
            if ("sword".equals(trimmed) || "apotheosis:sword".equals(trimmed)
                    || "heavy_weapon".equals(trimmed) || "apotheosis:heavy_weapon".equals(trimmed)) {
                return "apotheosis:melee_weapon";
            }
            if ("pickaxe".equals(trimmed) || "shovel".equals(trimmed)) {
                return "apotheosis:breaker";
            }
            if ("crossbow".equals(trimmed)) {
                return "apotheosis:bow";
            }
            return trimmed.contains(":") ? trimmed : "apotheosis:" + trimmed;
        }

        JsonObject toJson() {
            JsonObject obj = new JsonObject();
            obj.addProperty("type", ApotheosisJS.MOD_ID + ":scripted");

            // 1.21.1 AffixDefinition 字段：affix_type + exclusive_set + weights
            JsonObject def = new JsonObject();
            def.addProperty("affix_type", affixType);
            JsonArray excl = new JsonArray();
            for (String e : exclusiveSet) {
                excl.add(e);
            }
            def.add("exclusive_set", excl);
            JsonObject weights = new JsonObject();
            if (tierWeights.isEmpty()) {
                for (String tier : ALL_TIERS) {
                    JsonObject w = new JsonObject();
                    w.addProperty("weight", defaultWeight);
                    w.addProperty("quality", defaultQuality);
                    weights.add(tier, w);
                }
            } else {
                for (Map.Entry<String, int[]> entry : tierWeights.entrySet()) {
                    JsonObject w = new JsonObject();
                    w.addProperty("weight", entry.getValue()[0]);
                    w.addProperty("quality", Float.intBitsToFloat(entry.getValue()[1]));
                    weights.add(entry.getKey(), w);
                }
            }
            def.add("weights", weights);
            obj.add("definition", def);

            JsonArray arr = new JsonArray();
            if (categories.isEmpty()) {
                arr.add("apotheosis:melee_weapon");
            } else {
                for (String c : categories) {
                    arr.add(c);
                }
            }
            obj.add("categories", arr);
            obj.addProperty("min_rarity", minRarity);
            obj.addProperty("max_rarity", maxRarity);
            obj.addProperty("handler", id.toString());
            if (!description.isEmpty()) {
                obj.addProperty("description", description);
            }
            if (!prefix.isEmpty()) {
                obj.addProperty("prefix", prefix);
            }
            if (!suffix.isEmpty()) {
                obj.addProperty("suffix", suffix);
            }
            if (telepathy) {
                obj.addProperty("telepathy", true);
            }
            return obj;
        }
    }
}
