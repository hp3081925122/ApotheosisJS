package com.hp.apotheosisjs.affix;

import com.hp.apotheosisjs.ApotheosisJS;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.shadowsoffire.apotheosis.adventure.affix.Affix;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixType;
import dev.shadowsoffire.apotheosis.adventure.loot.LootCategory;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityRegistry;
import dev.shadowsoffire.placebo.codec.PlaceboCodecs;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * 自定义 JS 驱动的神话词条（Codec ID：apotheosisjs:scripted）：
 * 支持通过数据包或 ApothEvents.scriptedAffixes 定义词条基础元数据，并绑定全套运行时 JS 回调。
 */
public class ScriptedAffix extends Affix {
    public static final ResourceLocation CODEC_ID = new ResourceLocation(ApotheosisJS.MOD_ID, "scripted");

    private static final Map<String, ScriptedHandler> STARTUP_HANDLERS = new ConcurrentHashMap<>();
    private static final Map<String, ScriptedHandler> SERVER_HANDLERS = new ConcurrentHashMap<>();

    public static final Codec<ScriptedAffix> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.optionalFieldOf("affix_type", "ability").forGetter(a -> a.type.name().toLowerCase(Locale.ROOT)),
            LootCategory.SET_CODEC.fieldOf("types").forGetter(a -> a.categories),
            PlaceboCodecs.nullableField(LootRarity.CODEC, "min_rarity").forGetter(a -> Optional.ofNullable(a.minRarity)),
            PlaceboCodecs.nullableField(LootRarity.CODEC, "max_rarity").forGetter(a -> Optional.ofNullable(a.maxRarity)),
            Codec.STRING.optionalFieldOf("handler", "").forGetter(a -> a.handlerKey),
            Codec.STRING.optionalFieldOf("description", "").forGetter(a -> a.staticDescription),
            Codec.STRING.optionalFieldOf("prefix", "").forGetter(a -> a.staticPrefix),
            Codec.STRING.optionalFieldOf("suffix", "").forGetter(a -> a.staticSuffix),
            Codec.BOOL.optionalFieldOf("telepathy", false).forGetter(a -> a.telepathy)
    ).apply(inst, ScriptedAffix::new));

    private final Set<LootCategory> categories;
    @Nullable
    private final LootRarity minRarity;
    @Nullable
    private final LootRarity maxRarity;
    private final String handlerKey;
    private final String staticDescription;
    private final String staticPrefix;
    private final String staticSuffix;
    private final boolean telepathy;

    public ScriptedAffix(String affixTypeName, Set<LootCategory> categories, Optional<LootRarity> minRarity,
                         Optional<LootRarity> maxRarity, String handlerKey, String staticDescription,
                         String staticPrefix, String staticSuffix, boolean telepathy) {
        super(parseAffixType(affixTypeName));
        this.categories = categories;
        this.minRarity = minRarity.orElse(null);
        this.maxRarity = maxRarity.orElse(null);
        this.handlerKey = handlerKey == null ? "" : handlerKey;
        this.staticDescription = staticDescription == null ? "" : staticDescription;
        this.staticPrefix = staticPrefix == null ? "" : staticPrefix;
        this.staticSuffix = staticSuffix == null ? "" : staticSuffix;
        this.telepathy = telepathy;
    }

    private static AffixType parseAffixType(String raw) {
        if (raw == null || raw.isBlank()) {
            return AffixType.ABILITY;
        }
        try {
            return AffixType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return AffixType.ABILITY;
        }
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
    private ScriptedHandler resolveHandler() {
        String key = !this.handlerKey.isEmpty() ? this.handlerKey : (this.getId() != null ? this.getId().toString() : "");
        if (key.isEmpty()) {
            return null;
        }
        ScriptedHandler h = SERVER_HANDLERS.get(key);
        return h != null ? h : STARTUP_HANDLERS.get(key);
    }

    @Override
    public Codec<? extends Affix> getCodec() {
        return CODEC;
    }

    @Override
    public boolean canApplyTo(ItemStack stack, LootCategory cat, LootRarity rarity) {
        if (cat.isNone() || !this.categories.contains(cat)) {
            return false;
        }
        if (this.minRarity != null && rarity.ordinal() < this.minRarity.ordinal()) {
            return false;
        }
        if (this.maxRarity != null && rarity.ordinal() > this.maxRarity.ordinal()) {
            return false;
        }
        return true;
    }

    @Override
    public Component getName(boolean prefix) {
        if (prefix && !this.staticPrefix.isEmpty()) {
            return Component.literal(this.staticPrefix);
        }
        if (!prefix && !this.staticSuffix.isEmpty()) {
            return Component.literal(this.staticSuffix);
        }
        return super.getName(prefix);
    }

    @Override
    public MutableComponent getDescription(ItemStack stack, LootRarity rarity, float level) {
        ScriptedHandler h = resolveHandler();
        if (h != null && h.descriptionFn != null) {
            try {
                Component res = h.descriptionFn.apply(new Context(this, stack, rarity, level));
                if (res != null) {
                    return res.copy();
                }
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ScriptedAffix description callback for {}", this.getId(), t);
            }
        }
        if (!this.staticDescription.isEmpty()) {
            String formatted = this.staticDescription
                    .replace("{level}", fmt(level))
                    .replace("{percent}", fmt(level * 100F) + "%");
            return Component.literal(formatted);
        }
        return super.getDescription(stack, rarity, level);
    }

    @Override
    public boolean enablesTelepathy() {
        return this.telepathy;
    }

    @Override
    public void doPostAttack(ItemStack stack, LootRarity rarity, float level, LivingEntity user, @Nullable Entity target) {
        ScriptedHandler h = resolveHandler();
        if (h == null || h.onPostAttack == null) {
            return;
        }
        Context ctx = new Context(this, stack, rarity, level);
        ctx.user = user;
        ctx.target = target;
        safeRun(h.onPostAttack, ctx, "onPostAttack");
    }

    @Override
    public void doPostHurt(ItemStack stack, LootRarity rarity, float level, LivingEntity user, @Nullable Entity attacker) {
        ScriptedHandler h = resolveHandler();
        if (h == null || h.onPostHurt == null) {
            return;
        }
        Context ctx = new Context(this, stack, rarity, level);
        ctx.user = user;
        ctx.attacker = attacker;
        safeRun(h.onPostHurt, ctx, "onPostHurt");
    }

    @Override
    public float onHurt(ItemStack stack, LootRarity rarity, float level, DamageSource src, LivingEntity ent, float amount) {
        ScriptedHandler h = resolveHandler();
        if (h == null || h.onHurt == null) {
            return amount;
        }
        Context ctx = new Context(this, stack, rarity, level);
        ctx.user = ent;
        ctx.source = src;
        ctx.attacker = src.getEntity();
        ctx.amount = amount;
        safeRun(h.onHurt, ctx, "onHurt");
        return ctx.amount;
    }

    @Override
    public void onBlockBreak(ItemStack stack, LootRarity rarity, float level, Player player, LevelAccessor world, BlockPos pos, BlockState state) {
        ScriptedHandler h = resolveHandler();
        if (h == null || h.onBlockBreak == null) {
            return;
        }
        Context ctx = new Context(this, stack, rarity, level);
        ctx.user = player;
        ctx.player = player;
        ctx.world = world;
        ctx.pos = pos;
        ctx.blockState = state;
        safeRun(h.onBlockBreak, ctx, "onBlockBreak");
    }

    @Override
    public void onArrowFired(ItemStack stack, LootRarity rarity, float level, LivingEntity user, AbstractArrow arrow) {
        ScriptedHandler h = resolveHandler();
        if (h == null || h.onArrowFired == null) {
            return;
        }
        Context ctx = new Context(this, stack, rarity, level);
        ctx.user = user;
        ctx.arrow = arrow;
        safeRun(h.onArrowFired, ctx, "onArrowFired");
    }

    @Override
    public void onArrowImpact(AbstractArrow arrow, LootRarity rarity, float level, HitResult res, HitResult.Type type) {
        ScriptedHandler h = resolveHandler();
        if (h == null || h.onArrowImpact == null) {
            return;
        }
        Context ctx = new Context(this, ItemStack.EMPTY, rarity, level);
        ctx.arrow = arrow;
        ctx.user = arrow.getOwner() instanceof LivingEntity le ? le : null;
        ctx.hitResult = res;
        safeRun(h.onArrowImpact, ctx, "onArrowImpact");
    }

    @Override
    public float onShieldBlock(ItemStack stack, LootRarity rarity, float level, LivingEntity entity, DamageSource source, float amount) {
        ScriptedHandler h = resolveHandler();
        if (h == null || h.onShieldBlock == null) {
            return amount;
        }
        Context ctx = new Context(this, stack, rarity, level);
        ctx.user = entity;
        ctx.source = source;
        ctx.attacker = source.getEntity();
        ctx.amount = amount;
        safeRun(h.onShieldBlock, ctx, "onShieldBlock");
        return ctx.amount;
    }

    @Nullable
    @Override
    public InteractionResult onItemUse(ItemStack stack, LootRarity rarity, float level, UseOnContext useCtx) {
        ScriptedHandler h = resolveHandler();
        if (h == null || h.onItemUse == null) {
            return null;
        }
        Context ctx = new Context(this, stack, rarity, level);
        ctx.user = useCtx.getPlayer();
        ctx.player = useCtx.getPlayer();
        ctx.world = useCtx.getLevel();
        ctx.pos = useCtx.getClickedPos();
        ctx.useContext = useCtx;
        safeRun(h.onItemUse, ctx, "onItemUse");
        return ctx.interactionResult;
    }

    @Override
    public float getDamageBonus(ItemStack stack, LootRarity rarity, float level, MobType creatureType) {
        ScriptedHandler h = resolveHandler();
        if (h == null || h.damageBonusFn == null) {
            return 0F;
        }
        try {
            Context ctx = new Context(this, stack, rarity, level);
            ctx.mobType = creatureType;
            return (float) h.damageBonusFn.applyAsDouble(ctx);
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ScriptedAffix getDamageBonus for {}", this.getId(), t);
            return 0F;
        }
    }

    @Override
    public int getDamageProtection(ItemStack stack, LootRarity rarity, float level, DamageSource source) {
        ScriptedHandler h = resolveHandler();
        if (h == null || h.damageProtectionFn == null) {
            return 0;
        }
        try {
            Context ctx = new Context(this, stack, rarity, level);
            ctx.source = source;
            return (int) Math.round(h.damageProtectionFn.applyAsDouble(ctx));
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ScriptedAffix getDamageProtection for {}", this.getId(), t);
            return 0;
        }
    }

    @Override
    public float getDurabilityBonusPercentage(ItemStack stack, LootRarity rarity, float level, @Nullable ServerPlayer user) {
        ScriptedHandler h = resolveHandler();
        if (h == null || h.durabilityBonusFn == null) {
            return 0F;
        }
        try {
            Context ctx = new Context(this, stack, rarity, level);
            ctx.user = user;
            ctx.player = user;
            return (float) h.durabilityBonusFn.applyAsDouble(ctx);
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ScriptedAffix getDurabilityBonus for {}", this.getId(), t);
            return 0F;
        }
    }

    private void safeRun(Consumer<Context> fn, Context ctx, String hookName) {
        try {
            fn.accept(ctx);
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ScriptedAffix {} callback for {}", hookName, this.getId(), t);
        }
    }

    /**
     * 回调集合容器。
     */
    public static class ScriptedHandler {
        public Function<Context, Component> descriptionFn;
        public Consumer<Context> onPostAttack;
        public Consumer<Context> onPostHurt;
        public Consumer<Context> onHurt;
        public Consumer<Context> onBlockBreak;
        public Consumer<Context> onArrowFired;
        public Consumer<Context> onArrowImpact;
        public Consumer<Context> onShieldBlock;
        public Consumer<Context> onItemUse;
        public ToDoubleFunction<Context> damageBonusFn;
        public ToDoubleFunction<Context> damageProtectionFn;
        public ToDoubleFunction<Context> durabilityBonusFn;
    }

    /**
     * 传入 JS 回调的统一上下文对象，内置冷却追踪便捷方法。
     */
    public static class Context {
        private final ScriptedAffix affix;
        private final ItemStack stack;
        private final LootRarity rarity;
        private final float level;

        public LivingEntity user;
        public Player player;
        public Entity target;
        public Entity attacker;
        public DamageSource source;
        public LevelAccessor world;
        public BlockPos pos;
        public BlockState blockState;
        public AbstractArrow arrow;
        public HitResult hitResult;
        public UseOnContext useContext;
        public MobType mobType;
        public float amount;
        public InteractionResult interactionResult;

        Context(ScriptedAffix affix, ItemStack stack, LootRarity rarity, float level) {
            this.affix = affix;
            this.stack = stack;
            this.rarity = rarity;
            this.level = level;
        }

        public String getAffixId() {
            ResourceLocation id = affix.getId();
            return id != null ? id.toString() : "";
        }

        public ItemStack getStack() {
            return stack;
        }

        public String getRarity() {
            ResourceLocation key = RarityRegistry.INSTANCE.getKey(rarity);
            return key != null ? key.toString() : "";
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
            ResourceLocation id = affix.getId();
            return id != null && user != null && Affix.isOnCooldown(id, cooldownTicks, user);
        }

        public void startCooldown() {
            ResourceLocation id = affix.getId();
            if (id != null && user != null) {
                Affix.startCooldown(id, user);
            }
        }
    }
}
