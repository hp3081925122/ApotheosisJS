package com.hp.apotheosisjs;

import com.hp.apotheosisjs.bridge.ApotheosisBridge;
import com.hp.apotheosisjs.bridge.AttributesBridge;
import com.hp.apotheosisjs.bridge.EnchantingBridge;
import com.hp.apotheosisjs.bridge.SpawnersBridge;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ApotheosisJS 1.21.1 NeoForge 模组主入口：
 * 按运行期软依赖状态隔离初始化 apotheosis / apothic_enchanting / apothic_spawners / apothic_attributes 四条桥接通道。
 */
@Mod(ApotheosisJS.MOD_ID)
public class ApotheosisJS {
    public static final String MOD_ID = "apotheosisjs";
    public static final Logger LOGGER = LoggerFactory.getLogger("ApotheosisJS");

    public ApotheosisJS(IEventBus modBus) {
        if (ModCompat.isApotheosisLoaded()) {
            ApotheosisBridge.init(modBus);
            LOGGER.info("[ApotheosisJS] Detected 'apotheosis', enabled Adventure/Affix/Gem/WorldTier bridge.");
        }
        if (ModCompat.isEnchantingLoaded()) {
            EnchantingBridge.init(modBus);
            LOGGER.info("[ApotheosisJS] Detected 'apothic_enchanting', enabled Enchanting/Library bridge.");
        }
        if (ModCompat.isSpawnersLoaded()) {
            SpawnersBridge.init(modBus);
            LOGGER.info("[ApotheosisJS] Detected 'apothic_spawners', enabled Spawner bridge.");
        }
        if (ModCompat.isAttributesLoaded()) {
            AttributesBridge.init(modBus);
            LOGGER.info("[ApotheosisJS] Detected 'apothic_attributes', enabled Attributes/Combat/Cooldowns bridge.");
        }
    }
}
