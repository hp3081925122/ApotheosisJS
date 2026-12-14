package com.hp.apotheosisjs.kubejs.wrapper;

import dev.shadowsoffire.apothic_attributes.ApothicAttributes;
import dev.shadowsoffire.apothic_attributes.api.ALCombatRules;
import dev.shadowsoffire.apothic_attributes.api.AbilityCooldowns;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Apothic Attributes 战斗公式、属性读写与冷却系统 JS 工具类（绑定名：ApothAttributes，1.21.1 完整版）：
 * 完整暴露 ALCombatRules 减伤计算、生物属性读写，以及 1.21.1 新增的 AbilityCooldowns（自动受 CDR 冷却缩减影响）。
 */
public final class ApothAttributesWrapper {
    private ApothAttributesWrapper() {
    }

    // ==================== ALCombatRules 战斗公式 ====================

    public static float getDamageAfterProtection(LivingEntity target, DamageSource source, float amount, float protPoints) {
        return ALCombatRules.getDamageAfterProtection(target, source, amount, protPoints);
    }

    public static float getProtDamageReduction(float protPoints) {
        return ALCombatRules.getProtDamageReduction(protPoints);
    }

    public static float getDamageAfterArmor(LivingEntity target, DamageSource source, float amount, float armor, float toughness) {
        return ALCombatRules.getDamageAfterArmor(target, source, amount, armor, toughness);
    }

    public static float getArmorDamageReduction(float damage, float armor, float toughness) {
        return ALCombatRules.getArmorDamageReduction(damage, armor, toughness);
    }

    public static float getBypassResistance(float damage, float armor, float toughness) {
        return ALCombatRules.getBypassResistance(damage, armor, toughness);
    }

    public static float getAValue(float damage) {
        return ALCombatRules.getAValue(damage);
    }

    // ==================== 属性列表与实体属性读写 ====================

    public static List<String> getAllAttributeIds() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation key : BuiltInRegistries.ATTRIBUTE.keySet()) {
            if (ApothicAttributes.MODID.equals(key.getNamespace())) {
                out.add(key.toString());
            }
        }
        out.sort(String::compareTo);
        return out;
    }

    public static double getValue(LivingEntity entity, String attributeId) {
        AttributeInstance inst = resolveInstance(entity, attributeId);
        return inst != null ? inst.getValue() : 0D;
    }

    public static double getBaseValue(LivingEntity entity, String attributeId) {
        AttributeInstance inst = resolveInstance(entity, attributeId);
        return inst != null ? inst.getBaseValue() : 0D;
    }

    public static boolean setBaseValue(LivingEntity entity, String attributeId, double baseValue) {
        AttributeInstance inst = resolveInstance(entity, attributeId);
        if (inst == null) {
            return false;
        }
        inst.setBaseValue(baseValue);
        return true;
    }

    // ==================== 1.21.1 新增：AbilityCooldowns（自动吃 CDR 冷却缩减） ====================

    public static boolean isOnCooldown(LivingEntity entity, String cooldownId, int baseCooldownTicks) {
        if (entity == null || cooldownId == null || cooldownId.isBlank()) {
            return false;
        }
        return AbilityCooldowns.isOnCooldown(entity, parseCooldownId(cooldownId), baseCooldownTicks);
    }

    public static void startCooldown(LivingEntity entity, String cooldownId) {
        if (entity != null && cooldownId != null && !cooldownId.isBlank()) {
            AbilityCooldowns.startCooldown(entity, parseCooldownId(cooldownId));
        }
    }

    public static long getRemainingCooldown(LivingEntity entity, String cooldownId, int baseCooldownTicks) {
        if (entity == null || cooldownId == null || cooldownId.isBlank()) {
            return 0L;
        }
        return AbilityCooldowns.getRemaining(entity, parseCooldownId(cooldownId), baseCooldownTicks);
    }

    public static int applyCDR(LivingEntity entity, int baseCooldownTicks) {
        if (entity == null) {
            return baseCooldownTicks;
        }
        return AbilityCooldowns.applyCDR(entity, baseCooldownTicks);
    }

    public static void clearCooldown(LivingEntity entity, String cooldownId) {
        if (entity != null && cooldownId != null && !cooldownId.isBlank()) {
            AbilityCooldowns.clear(entity, parseCooldownId(cooldownId));
        }
    }

    private static ResourceLocation parseCooldownId(String raw) {
        String trimmed = raw.trim();
        return trimmed.contains(":") ? ResourceLocation.parse(trimmed) : ResourceLocation.fromNamespaceAndPath("apotheosisjs", trimmed);
    }

    @Nullable
    public static Holder<Attribute> resolveAttribute(@Nullable String attributeId) {
        if (attributeId == null || attributeId.isBlank()) {
            return null;
        }
        String trimmed = attributeId.trim();
        // 兼容 1.20.1 attributeslib 命名空间写法自动转 apothic_attributes
        if (trimmed.startsWith("attributeslib:")) {
            trimmed = ApothicAttributes.MODID + ":" + trimmed.substring("attributeslib:".length());
        }
        ResourceLocation id = trimmed.contains(":") ? ResourceLocation.parse(trimmed) : ApothicAttributes.loc(trimmed);
        Optional<Holder.Reference<Attribute>> ref = BuiltInRegistries.ATTRIBUTE.getHolder(id);
        return ref.orElse(null);
    }

    @Nullable
    private static AttributeInstance resolveInstance(LivingEntity entity, String attributeId) {
        if (entity == null) {
            return null;
        }
        Holder<Attribute> holder = resolveAttribute(attributeId);
        return holder != null ? entity.getAttribute(holder) : null;
    }
}
