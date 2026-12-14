package com.hp.apotheosisjs;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * ApotheosisJS 主模组入口（1.20.1 Forge）：
 * 为 Apotheosis（冒险、附魔、刷怪笼、药水、村庄）与 Apothic Attributes 提供完整的 KubeJS 6 集成。
 */
@Mod(ApotheosisJS.MOD_ID)
public class ApotheosisJS {
    public static final String MOD_ID = "apotheosisjs";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ApotheosisJS() {
        MinecraftForge.EVENT_BUS.register(ApotheosisForgeEvents.class);
        LOGGER.info("[ApotheosisJS] Initialized Forge bridge for Apotheosis & Apothic Attributes.");
    }
}
