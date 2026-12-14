package com.hp.apotheosisjs.kubejs.event;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hp.apotheosisjs.affix.ScriptedAffix;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.latvian.mods.kubejs.generator.DataJsonGenerator;
import dev.latvian.mods.kubejs.script.data.DataPackEventJS;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * 自定义 JS 驱动词条注册事件（事件名：ApothEvents.scriptedAffixes）：
 * 自动生成 apotheosis:affixes/<path>.json（type=apotheosisjs:scripted）并绑定运行时 JS 回调。
 */
public class ScriptedAffixEventJS extends EventJS {
    private final boolean serverSide;
    private final List<Entry> dataEntries = new ArrayList<>();

    private record Entry(ResourceLocation fileId, JsonObject json) {
    }

    public ScriptedAffixEventJS(boolean serverSide) {
        this.serverSide = serverSide;
    }

    /**
     * 创建一个新的自定义 JS 驱动词条（id 如 "my_pack:vampiric_strike" 或 "vampiric_strike"）。
     */
    public void create(String id, Consumer<Builder> consumer) {
        if (id == null || id.isBlank() || consumer == null) {
            return;
        }
        String trimmed = id.trim();
        ResourceLocation rl = trimmed.contains(":")
                ? new ResourceLocation(trimmed)
                : new ResourceLocation("apotheosisjs", trimmed);
        Builder builder = new Builder(rl);
        consumer.accept(builder);
        ScriptedAffix.putHandler(rl.toString(), builder.handler, serverSide);
        if (serverSide) {
            ResourceLocation fileId = new ResourceLocation(rl.getNamespace(), "affixes/" + rl.getPath());
            dataEntries.add(new Entry(fileId, builder.toJson()));
        }
    }

    /**
     * 仅为已通过外部数据包 JSON 定义的 apotheosisjs:scripted 词条绑定 JS 回调（不额外生成 JSON）。
     */
    public void bindHandler(String handlerId, Consumer<HandlerBuilder> consumer) {
        if (handlerId == null || handlerId.isBlank() || consumer == null) {
            return;
        }
        ScriptedAffix.ScriptedHandler handler = new ScriptedAffix.ScriptedHandler();
        consumer.accept(new HandlerBuilder(handler));
        ScriptedAffix.putHandler(handlerId.trim(), handler, serverSide);
    }

    public void emitData(DataJsonGenerator generator) {
        for (Entry entry : dataEntries) {
            generator.json(entry.fileId(), entry.json());
        }
    }

    public void emitToDataPack(DataPackEventJS dataEvent) {
        for (Entry entry : dataEntries) {
            dataEvent.addJson(entry.fileId(), entry.json());
        }
    }

    public static class HandlerBuilder {
        final ScriptedAffix.ScriptedHandler handler;

        HandlerBuilder(ScriptedAffix.ScriptedHandler handler) {
            this.handler = handler;
        }

        public HandlerBuilder descriptionFn(Function<ScriptedAffix.Context, Component> fn) {
            this.handler.descriptionFn = fn;
            return this;
        }

        public HandlerBuilder onPostAttack(Consumer<ScriptedAffix.Context> fn) {
            this.handler.onPostAttack = fn;
            return this;
        }

        public HandlerBuilder onPostHurt(Consumer<ScriptedAffix.Context> fn) {
            this.handler.onPostHurt = fn;
            return this;
        }

        public HandlerBuilder onHurt(Consumer<ScriptedAffix.Context> fn) {
            this.handler.onHurt = fn;
            return this;
        }

        public HandlerBuilder onBlockBreak(Consumer<ScriptedAffix.Context> fn) {
            this.handler.onBlockBreak = fn;
            return this;
        }

        public HandlerBuilder onArrowFired(Consumer<ScriptedAffix.Context> fn) {
            this.handler.onArrowFired = fn;
            return this;
        }

        public HandlerBuilder onArrowImpact(Consumer<ScriptedAffix.Context> fn) {
            this.handler.onArrowImpact = fn;
            return this;
        }

        public HandlerBuilder onShieldBlock(Consumer<ScriptedAffix.Context> fn) {
            this.handler.onShieldBlock = fn;
            return this;
        }

        public HandlerBuilder onItemUse(Consumer<ScriptedAffix.Context> fn) {
            this.handler.onItemUse = fn;
            return this;
        }

        public HandlerBuilder damageBonus(ToDoubleFunction<ScriptedAffix.Context> fn) {
            this.handler.damageBonusFn = fn;
            return this;
        }

        public HandlerBuilder damageProtection(ToDoubleFunction<ScriptedAffix.Context> fn) {
            this.handler.damageProtectionFn = fn;
            return this;
        }

        public HandlerBuilder durabilityBonus(ToDoubleFunction<ScriptedAffix.Context> fn) {
            this.handler.durabilityBonusFn = fn;
            return this;
        }
    }

    public static class Builder extends HandlerBuilder {
        private final ResourceLocation id;
        private String affixType = "ability";
        private final List<String> types = new ArrayList<>();
        private String minRarity = "apotheosis:common";
        private String maxRarity = "apotheosis:mythic";
        private String description = "";
        private String prefix = "";
        private String suffix = "";
        private boolean telepathy = false;

        Builder(ResourceLocation id) {
            super(new ScriptedAffix.ScriptedHandler());
            this.id = id;
        }

        public Builder affixType(String type) {
            if (type != null && !type.isBlank()) {
                this.affixType = type.trim().toLowerCase(Locale.ROOT);
            }
            return this;
        }

        public Builder categories(List<String> categories) {
            if (categories != null) {
                for (String c : categories) {
                    if (c != null && !c.isBlank()) {
                        this.types.add(c.trim());
                    }
                }
            }
            return this;
        }

        public Builder category(String category) {
            if (category != null && !category.isBlank()) {
                this.types.add(category.trim());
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

        JsonObject toJson() {
            JsonObject obj = new JsonObject();
            obj.addProperty("type", ScriptedAffix.CODEC_ID.toString());
            obj.addProperty("affix_type", affixType);
            JsonArray arr = new JsonArray();
            if (types.isEmpty()) {
                arr.add("sword");
            } else {
                for (String t : types) {
                    arr.add(t);
                }
            }
            obj.add("types", arr);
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
