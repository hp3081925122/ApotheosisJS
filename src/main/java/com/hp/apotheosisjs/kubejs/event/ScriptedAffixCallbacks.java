package com.hp.apotheosisjs.kubejs.event;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * 自定义脚本词条的运行时回调存储与纯原版上下文类（不依赖 apotheosis 类，保证软依赖隔离）。
 */
public final class ScriptedAffixCallbacks {
    private static final Map<String, ScriptedHandler> STARTUP_HANDLERS = new ConcurrentHashMap<>();
    private static final Map<String, ScriptedHandler> SERVER_HANDLERS = new ConcurrentHashMap<>();

    // 由 AttributesBridge / ApotheosisBridge 注入的冷却查询/启动器，缺省退化为实体 PersistentData 时间戳追踪
    @Nullable
    private static CooldownBridge cooldownBridge;

    public interface CooldownBridge {
        boolean isOnCooldown(LivingEntity entity, ResourceLocation id, int cooldownTicks);

        void startCooldown(LivingEntity entity, ResourceLocation id);
    }

    private ScriptedAffixCallbacks() {
    }

    public static void setCooldownBridge(@Nullable CooldownBridge bridge) {
        cooldownBridge = bridge;
    }

    public static void clearServerHandlers() {
        SERVER_HANDLERS.clear();
    }

    public static void putHandler(String key, ScriptedHandler handler, boolean serverSide) {
        if (key != null && !key.isBlank() && handler != null) {
            (serverSide ? SERVER_HANDLERS : STARTUP_HANDLERS).put(key.trim(), handler);
        }
    }

    @Nullable
    public static ScriptedHandler resolveHandler(String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        ScriptedHandler h = SERVER_HANDLERS.get(key);
        return h != null ? h : STARTUP_HANDLERS.get(key);
    }

    public static class ScriptedHandler {
        public Function<Context, Component> descriptionFn;
        public Consumer<Context> onPostAttack;
        public Consumer<Context> onPostHurt;
        public Consumer<Context> onHurt;
        public Consumer<Context> onBlockBreak;
        public Consumer<Context> onProjectileFired;
        public Consumer<Context> onProjectileImpact;
        public Consumer<Context> onShieldBlock;
        public Consumer<Context> onItemUse;
        public ToDoubleFunction<Context> damageBonusFn;
        public ToDoubleFunction<Context> damageProtectionFn;
        public ToDoubleFunction<Context> durabilityBonusFn;
    }

    /**
     * 传入 JS 回调的统一上下文对象，内置冷却追踪便捷方法（在 1.21.1 自动联动 Apothic Attributes AbilityCooldowns 与 CDR）。
     */
    public static class Context {
        private final ResourceLocation affixId;
        private final ItemStack stack;
        private final String rarity;
        private final float level;

        public LivingEntity user;
        public Player player;
        public Entity target;
        public Entity attacker;
        public DamageSource source;
        public LevelAccessor world;
        public BlockPos pos;
        public BlockState blockState;
        public Projectile projectile;
        public Projectile arrow;
        public HitResult hitResult;
        public UseOnContext useContext;
        public float amount;
        public InteractionResult interactionResult;

        public Context(@Nullable ResourceLocation affixId, ItemStack stack, String rarity, float level) {
            this.affixId = affixId;
            this.stack = stack;
            this.rarity = rarity == null ? "" : rarity;
            this.level = level;
        }

        public String getAffixId() {
            return affixId != null ? affixId.toString() : "";
        }

        public ItemStack getStack() {
            return stack;
        }

        public String getRarity() {
            return rarity;
        }

        public float getLevel() {
            return level;
        }

        public float getAmount() {
            return amount;
        }

        public void setAmount(float amount) {
            this.amount = amount;
        }

        public void setDamage(float damage) {
            this.amount = damage;
        }

        public void setBlockedAmount(float blocked) {
            this.amount = blocked;
        }

        public void setInteractionResult(InteractionResult result) {
            this.interactionResult = result;
        }

        public boolean isOnCooldown(int cooldownTicks) {
            if (affixId == null || user == null || cooldownTicks <= 0) {
                return false;
            }
            if (cooldownBridge != null) {
                return cooldownBridge.isOnCooldown(user, affixId, cooldownTicks);
            }
            String tagKey = "apotheosisjs.cd." + affixId;
            long last = user.getPersistentData().getLong(tagKey);
            return last > 0L && (user.level().getGameTime() - last) < cooldownTicks;
        }

        public void startCooldown() {
            if (affixId == null || user == null) {
                return;
            }
            if (cooldownBridge != null) {
                cooldownBridge.startCooldown(user, affixId);
                return;
            }
            user.getPersistentData().putLong("apotheosisjs.cd." + affixId, user.level().getGameTime());
        }
    }
}
