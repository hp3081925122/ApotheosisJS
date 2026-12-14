package com.hp.apotheosisjs.kubejs.wrapper;

import dev.shadowsoffire.attributeslib.AttributesLib;
import dev.shadowsoffire.attributeslib.api.ALCombatRules;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Apothic Attributes（AttributesLib）战斗公式与属性 JS 工具类（绑定名：ApothAttributes）：
 * 暴露护甲/保护减伤公式以及便捷属性读写接口。
 */
public final class ApothAttributesWrapper {
    private ApothAttributesWrapper() {
    }

    /**
     * 按 Apothic Attributes 公式计算经保护点数减免后的伤害。
     */
    public static float getDamageAfterProtection(LivingEntity target, DamageSource source, float amount, float protPoints) {
        return ALCombatRules.getDamageAfterProtection(target, source, amount, protPoints);
    }

    /**
     * 计算指定保护点数对应的减伤比例（0.0~1.0）。
     */
    public static float getProtDamageReduction(float protPoints) {
        return ALCombatRules.getProtDamageReduction(protPoints);
    }

    /**
     * 按 Apothic Attributes 公式计算经护甲与韧性减免后的伤害。
     */
    public static float getDamageAfterArmor(LivingEntity target, DamageSource source, float amount, float armor, float toughness) {
        return ALCombatRules.getDamageAfterArmor(target, source, amount, armor, toughness);
    }

    /**
     * 计算指定伤害、护甲与韧性对应的护甲减伤比例（0.0~1.0）。
     */
    public static float getArmorDamageReduction(float damage, float armor, float toughness) {
        return ALCombatRules.getArmorDamageReduction(damage, armor, toughness);
    }

    /**
     * 列出全部由 attributeslib 注册的属性 ID。
     */
    public static List<String> getAllAttributeIds() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation key : ForgeRegistries.ATTRIBUTES.getKeys()) {
            if (AttributesLib.MODID.equals(key.getNamespace())) {
                out.add(key.toString());
            }
        }
        out.sort(String::compareTo);
        return out;
    }

    /**
     * 读取生物某属性的当前计算值（省略命名空间默认使用 attributeslib）。
     */
    public static double getValue(LivingEntity entity, String attributeId) {
        AttributeInstance inst = resolveInstance(entity, attributeId);
        return inst != null ? inst.getValue() : 0D;
    }

    /**
     * 读取生物某属性的基础值。
     */
    public static double getBaseValue(LivingEntity entity, String attributeId) {
        AttributeInstance inst = resolveInstance(entity, attributeId);
        return inst != null ? inst.getBaseValue() : 0D;
    }

    /**
     * 设置生物某属性的基础值。
     */
    public static boolean setBaseValue(LivingEntity entity, String attributeId, double baseValue) {
        AttributeInstance inst = resolveInstance(entity, attributeId);
        if (inst == null) {
            return false;
        }
        inst.setBaseValue(baseValue);
        return true;
    }

    private static AttributeInstance resolveInstance(LivingEntity entity, String attributeId) {
        if (entity == null || attributeId == null || attributeId.isBlank()) {
            return null;
        }
        String trimmed = attributeId.trim();
        ResourceLocation id = trimmed.contains(":") ? new ResourceLocation(trimmed) : AttributesLib.loc(trimmed);
        Attribute attr = ForgeRegistries.ATTRIBUTES.getValue(id);
        return attr != null ? entity.getAttribute(attr) : null;
    }
}
