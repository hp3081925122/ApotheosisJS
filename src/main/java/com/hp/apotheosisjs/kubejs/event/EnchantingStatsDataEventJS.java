package com.hp.apotheosisjs.kubejs.event;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 附魔台方块属性数据生成事件（事件名：ApothEvents.enchantingStats）：
 * 免手写数据包 JSON，直接生成 apothic_enchanting:enchanting_stats/<id>.json 供 Placebo DynamicRegistry 热重载与同步。
 */
public class EnchantingStatsDataEventJS implements KubeEvent {
    private final List<Entry> entries = new ArrayList<>();

    private record Entry(ResourceLocation fileId, JsonObject json) {
    }

    public void addBlock(String blockId, Consumer<StatsBuilder> builderConsumer) {
        if (blockId == null || blockId.isBlank() || builderConsumer == null) {
            return;
        }
        StatsBuilder builder = new StatsBuilder();
        builderConsumer.accept(builder);
        JsonObject root = new JsonObject();
        root.addProperty("block", blockId.trim());
        root.add("stats", builder.toJson());
        entries.add(new Entry(makeFileId("block_" + sanitize(blockId)), root));
    }

    public void addTag(String tagId, Consumer<StatsBuilder> builderConsumer) {
        if (tagId == null || tagId.isBlank() || builderConsumer == null) {
            return;
        }
        String clean = tagId.trim();
        if (clean.startsWith("#")) {
            clean = clean.substring(1);
        }
        StatsBuilder builder = new StatsBuilder();
        builderConsumer.accept(builder);
        JsonObject root = new JsonObject();
        root.addProperty("tag", clean);
        root.add("stats", builder.toJson());
        entries.add(new Entry(makeFileId("tag_" + sanitize(clean)), root));
    }

    public void addBlocks(String id, List<String> blockIds, Consumer<StatsBuilder> builderConsumer) {
        if (id == null || id.isBlank() || blockIds == null || blockIds.isEmpty() || builderConsumer == null) {
            return;
        }
        StatsBuilder builder = new StatsBuilder();
        builderConsumer.accept(builder);
        JsonObject root = new JsonObject();
        JsonArray arr = new JsonArray();
        for (String b : blockIds) {
            if (b != null && !b.isBlank()) {
                arr.add(b.trim());
            }
        }
        root.add("blocks", arr);
        root.add("stats", builder.toJson());
        entries.add(new Entry(makeFileId("blocks_" + sanitize(id)), root));
    }

    public void emitData(KubeDataGenerator generator) {
        for (Entry entry : entries) {
            generator.json(entry.fileId(), entry.json());
        }
    }

    private ResourceLocation makeFileId(String path) {
        return ResourceLocation.fromNamespaceAndPath("apothic_enchanting", "enchanting_stats/apotheosisjs/" + path);
    }

    private static String sanitize(String raw) {
        return raw.trim().toLowerCase().replaceAll("[^a-z0-9_./-]", "_");
    }

    public static class StatsBuilder {
        private float maxEterna = 30F;
        private float eterna = 0F;
        private float quanta = 0F;
        private float arcana = 0F;
        private int clues = 0;

        public StatsBuilder maxEterna(float maxEterna) {
            this.maxEterna = maxEterna;
            return this;
        }

        public StatsBuilder eterna(float eterna) {
            this.eterna = eterna;
            return this;
        }

        public StatsBuilder eterna(float eterna, float maxEterna) {
            this.eterna = eterna;
            this.maxEterna = maxEterna;
            return this;
        }

        public StatsBuilder quanta(float quanta) {
            this.quanta = quanta;
            return this;
        }

        public StatsBuilder arcana(float arcana) {
            this.arcana = arcana;
            return this;
        }

        /**
         * 1.20.1 兼容链式方法：1.21.1 Apothic Enchanting 已移除方块级 rectification 属性，保留空操作以免旧脚本报错。
         */
        public StatsBuilder rectification(float ignored) {
            return this;
        }

        public StatsBuilder clues(int clues) {
            this.clues = clues;
            return this;
        }

        JsonObject toJson() {
            JsonObject obj = new JsonObject();
            obj.addProperty("maxEterna", maxEterna);
            obj.addProperty("eterna", eterna);
            obj.addProperty("quanta", quanta);
            obj.addProperty("arcana", arcana);
            obj.addProperty("clues", clues);
            return obj;
        }
    }
}
