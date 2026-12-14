package com.hp.apotheosisjs.bridge;

import net.neoforged.bus.api.IEventBus;

/**
 * Apothic Enchanting 模块隔离桥接类（仅在 ModCompat.isEnchantingLoaded() 为真时加载）：
 * 在 26.1.2 中，EnchantmentInfo 已全面迁移为 NeoForge DataMap（apothic_enchanting:enchantment_info），
 * 由 ApotheosisJSPlugin 在服务端数据生成阶段统一生成并自动热重载与网络同步。
 */
public final class EnchantingBridge {
    private EnchantingBridge() {
    }

    public static void init(IEventBus modBus) {
    }

    public static void onAfterInit() {
    }
}
