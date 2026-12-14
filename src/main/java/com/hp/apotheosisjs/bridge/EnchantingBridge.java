package com.hp.apotheosisjs.bridge;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.kubejs.ApothEvents;
import com.hp.apotheosisjs.kubejs.event.EnchantmentInfoEventJS;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.shadowsoffire.apothic_enchanting.ApothicEnchanting;
import dev.shadowsoffire.apothic_enchanting.EnchantmentInfo;
import dev.shadowsoffire.apothic_enchanting.PowerFunction;
import dev.shadowsoffire.placebo.util.RunnableReloader;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

import java.util.Map;

/**
 * Apothic Enchanting 模块隔离桥接类（仅在 ModCompat.isEnchantingLoaded() 为真时加载）：
 * 在每次服务端数据包重载（ApothEnchEvents 完成 ENCHANTMENT_INFO 填充之后）执行 ApothEvents.enchantmentInfo 覆盖。
 */
public final class EnchantingBridge {
    private EnchantingBridge() {
    }

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, EnchantingBridge::onAddReloadListener);
    }

    public static void onAfterInit() {
    }

    private static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(RunnableReloader.of(() -> {
            if (!ApothEvents.ENCHANTMENT_INFO.hasListeners()) {
                return;
            }
            try {
                EnchantmentInfoEventJS jsEvent = new EnchantmentInfoEventJS();
                ApothEvents.ENCHANTMENT_INFO.post(ScriptType.SERVER, jsEvent);

                HolderLookup.RegistryLookup<Enchantment> lookup = event.getServerResources()
                        .getRegistryLookup()
                        .lookupOrThrow(Registries.ENCHANTMENT);

                for (Map.Entry<ResourceLocation, Integer> cap : jsEvent.getHardCaps().entrySet()) {
                    ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT, cap.getKey());
                    ApothicEnchanting.ENCH_HARD_CAPS.put(key, cap.getValue().intValue());
                }

                for (EnchantmentInfoEventJS.Modification mod : jsEvent.getModifications()) {
                    ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT, mod.enchantmentId());
                    Holder<Enchantment> holder = lookup.get(key).orElse(null);
                    if (holder == null) {
                        ApotheosisJS.LOGGER.warn("[ApotheosisJS] Unknown enchantment '{}' in ApothEvents.enchantmentInfo.", mod.enchantmentId());
                        continue;
                    }
                    EnchantmentInfo existing = ApothicEnchanting.ENCHANTMENT_INFO.getOrDefault(holder, EnchantmentInfo.fallback(holder));
                    EnchantmentInfoEventJS.InfoBuilder builder = new EnchantmentInfoEventJS.InfoBuilder(
                            existing.maxLevel(),
                            existing.maxLootLevel(),
                            existing.levelCap()
                    );
                    mod.consumer().accept(builder);

                    PowerFunction minPower = builder.getMinPowerExpr() != null
                            ? new PowerFunction.ExpressionPowerFunction(builder.getMinPowerExpr())
                            : existing.minPower();
                    PowerFunction maxPower = builder.getMaxPowerExpr() != null
                            ? new PowerFunction.ExpressionPowerFunction(builder.getMaxPowerExpr())
                            : existing.maxPower();

                    ApothicEnchanting.ENCHANTMENT_INFO.put(holder, new EnchantmentInfo(
                            holder,
                            builder.getMaxLevel(),
                            builder.getMaxLootLevel(),
                            builder.getLevelCap(),
                            maxPower,
                            minPower
                    ));
                }
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ApothEvents.enchantmentInfo", t);
            }
        }));
    }
}
