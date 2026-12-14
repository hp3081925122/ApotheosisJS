package com.hp.apotheosisjs;

import net.neoforged.fml.ModList;

/**
 * Apothic 四大拆分模组的运行期软依赖检测工具：
 * 仅在对应模组加载时才允许触发该模组的桥接类，避免缺失任意子模组时出现 NoClassDefFoundError。
 */
public final class ModCompat {
    public static final String APOTHEOSIS_ID = "apotheosis";
    public static final String ENCHANTING_ID = "apothic_enchanting";
    public static final String SPAWNERS_ID = "apothic_spawners";
    public static final String ATTRIBUTES_ID = "apothic_attributes";

    private ModCompat() {
    }

    public static boolean isApotheosisLoaded() {
        return ModList.get().isLoaded(APOTHEOSIS_ID);
    }

    public static boolean isEnchantingLoaded() {
        return ModList.get().isLoaded(ENCHANTING_ID);
    }

    public static boolean isSpawnersLoaded() {
        return ModList.get().isLoaded(SPAWNERS_ID);
    }

    public static boolean isAttributesLoaded() {
        return ModList.get().isLoaded(ATTRIBUTES_ID);
    }
}
