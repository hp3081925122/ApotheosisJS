package com.hp.apotheosisjs.affix;

import com.hp.apotheosisjs.ApotheosisJS;
import com.hp.apotheosisjs.kubejs.event.ScriptedAffixCallbacks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.shadowsoffire.apotheosis.affix.Affix;
import dev.shadowsoffire.apotheosis.affix.AffixDefinition;
import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.apotheosis.loot.RarityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
import net.neoforged.neoforge.common.util.AttributeTooltipContext;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * 1.21.1 自定义 JS 驱动神话词条（Codec ID：apotheosisjs:scripted）：
 * 完整适配 AffixDefinition 与 AffixInstance 签名，支持全部 11 种运行时回调与冷却追踪。
 */
public class ScriptedAffix extends Affix {
    public static final ResourceLocation CODEC_ID = ResourceLocation.fromNamespaceAndPath(ApotheosisJS.MOD_ID, "scripted");

    public static final Codec<ScriptedAffix> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Affix.affixDef(),
            LootCategory.SET_CODEC.fieldOf("categories").forGetter(a -> a.categories),
            LootRarity.CODEC.optionalFieldOf("min_rarity").forGetter(a -> Optional.ofNullable(a.minRarity)),
            LootRarity.CODEC.optionalFieldOf("max_rarity").forGetter(a -> Optional.ofNullable(a.maxRarity)),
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

    public ScriptedAffix(AffixDefinition definition, Set<LootCategory> categories, Optional<LootRarity> minRarity,
                         Optional<LootRarity> maxRarity, String handlerKey, String staticDescription,
                         String staticPrefix, String staticSuffix, boolean telepathy) {
        super(definition);
        this.categories = categories;
        this.minRarity = minRarity.orElse(null);
        this.maxRarity = maxRarity.orElse(null);
        this.handlerKey = handlerKey == null ? "" : handlerKey;
        this.staticDescription = staticDescription == null ? "" : staticDescription;
        this.staticPrefix = staticPrefix == null ? "" : staticPrefix;
        this.staticSuffix = staticSuffix == null ? "" : staticSuffix;
        this.telepathy = telepathy;
    }

    @Nullable
    private ScriptedAffixCallbacks.ScriptedHandler resolveHandler() {
        String key = !this.handlerKey.isEmpty() ? this.handlerKey : (this.id() != null ? this.id().toString() : "");
        return ScriptedAffixCallbacks.resolveHandler(key);
    }

    private ScriptedAffixCallbacks.Context makeContext(AffixInstance inst) {
        String rarityId = inst.rarity().isBound() ? inst.rarity().getId().toString() : "";
        return new ScriptedAffixCallbacks.Context(this.id(), inst.stack(), rarityId, inst.level());
    }

    private ScriptedAffixCallbacks.Context makeContext(ItemStack stack, LootRarity rarity, float level) {
        ResourceLocation rarityKey = rarity != null ? RarityRegistry.INSTANCE.getKey(rarity) : null;
        return new ScriptedAffixCallbacks.Context(this.id(), stack, rarityKey != null ? rarityKey.toString() : "", level);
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
        if (this.minRarity != null && rarity.sortIndex() < this.minRarity.sortIndex()) {
            return false;
        }
        if (this.maxRarity != null && rarity.sortIndex() > this.maxRarity.sortIndex()) {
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
    public MutableComponent getDescription(AffixInstance inst, AttributeTooltipContext ctx) {
        ScriptedAffixCallbacks.ScriptedHandler h = resolveHandler();
        if (h != null && h.descriptionFn != null) {
            try {
                Component res = h.descriptionFn.apply(makeContext(inst));
                if (res != null) {
                    return res.copy();
                }
            } catch (Throwable t) {
                ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ScriptedAffix description callback for {}", this.id(), t);
            }
        }
        if (!this.staticDescription.isEmpty()) {
            String formatted = this.staticDescription
                    .replace("{level}", fmt(inst.level()))
                    .replace("{percent}", fmt(inst.level() * 100F) + "%");
            return Component.literal(formatted);
        }
        return super.getDescription(inst, ctx);
    }

    @Override
    public boolean enablesTelepathy() {
        return this.telepathy;
    }

    @Override
    public void doPostAttack(AffixInstance inst, LivingEntity user, Entity target) {
        ScriptedAffixCallbacks.ScriptedHandler h = resolveHandler();
        if (h == null || h.onPostAttack == null) {
            return;
        }
        ScriptedAffixCallbacks.Context ctx = makeContext(inst);
        ctx.user = user;
        ctx.target = target;
        safeRun(h.onPostAttack, ctx, "onPostAttack");
    }

    @Override
    public void doPostHurt(AffixInstance inst, LivingEntity user, DamageSource source) {
        ScriptedAffixCallbacks.ScriptedHandler h = resolveHandler();
        if (h == null || h.onPostHurt == null) {
            return;
        }
        ScriptedAffixCallbacks.Context ctx = makeContext(inst);
        ctx.user = user;
        ctx.source = source;
        ctx.attacker = source != null ? source.getEntity() : null;
        safeRun(h.onPostHurt, ctx, "onPostHurt");
    }

    @Override
    public float onHurt(AffixInstance inst, DamageSource src, LivingEntity ent, float amount) {
        ScriptedAffixCallbacks.ScriptedHandler h = resolveHandler();
        if (h == null || h.onHurt == null) {
            return amount;
        }
        ScriptedAffixCallbacks.Context ctx = makeContext(inst);
        ctx.user = ent;
        ctx.source = src;
        ctx.attacker = src != null ? src.getEntity() : null;
        ctx.amount = amount;
        safeRun(h.onHurt, ctx, "onHurt");
        return ctx.amount;
    }

    @Override
    public void onBlockBreak(AffixInstance inst, Player player, LevelAccessor world, BlockPos pos, BlockState state) {
        ScriptedAffixCallbacks.ScriptedHandler h = resolveHandler();
        if (h == null || h.onBlockBreak == null) {
            return;
        }
        ScriptedAffixCallbacks.Context ctx = makeContext(inst);
        ctx.user = player;
        ctx.player = player;
        ctx.world = world;
        ctx.pos = pos;
        ctx.blockState = state;
        safeRun(h.onBlockBreak, ctx, "onBlockBreak");
    }

    @Override
    public void onProjectileFired(AffixInstance inst, LivingEntity user, Projectile projectile) {
        ScriptedAffixCallbacks.ScriptedHandler h = resolveHandler();
        if (h == null || h.onProjectileFired == null) {
            return;
        }
        ScriptedAffixCallbacks.Context ctx = makeContext(inst);
        ctx.user = user;
        ctx.projectile = projectile;
        ctx.arrow = projectile;
        safeRun(h.onProjectileFired, ctx, "onProjectileFired");
    }

    @Override
    public void onProjectileImpact(float level, LootRarity rarity, Projectile proj, HitResult res, HitResult.Type type) {
        ScriptedAffixCallbacks.ScriptedHandler h = resolveHandler();
        if (h == null || h.onProjectileImpact == null) {
            return;
        }
        ScriptedAffixCallbacks.Context ctx = makeContext(ItemStack.EMPTY, rarity, level);
        ctx.projectile = proj;
        ctx.arrow = proj;
        ctx.user = proj.getOwner() instanceof LivingEntity le ? le : null;
        ctx.hitResult = res;
        safeRun(h.onProjectileImpact, ctx, "onProjectileImpact");
    }

    @Override
    public float onShieldBlock(AffixInstance inst, LivingEntity entity, DamageSource source, float amount) {
        ScriptedAffixCallbacks.ScriptedHandler h = resolveHandler();
        if (h == null || h.onShieldBlock == null) {
            return amount;
        }
        ScriptedAffixCallbacks.Context ctx = makeContext(inst);
        ctx.user = entity;
        ctx.source = source;
        ctx.attacker = source != null ? source.getEntity() : null;
        ctx.amount = amount;
        safeRun(h.onShieldBlock, ctx, "onShieldBlock");
        return ctx.amount;
    }

    @Nullable
    @Override
    public InteractionResult onItemUse(AffixInstance inst, UseOnContext useCtx) {
        ScriptedAffixCallbacks.ScriptedHandler h = resolveHandler();
        if (h == null || h.onItemUse == null) {
            return null;
        }
        ScriptedAffixCallbacks.Context ctx = makeContext(inst);
        ctx.user = useCtx.getPlayer();
        ctx.player = useCtx.getPlayer();
        ctx.world = useCtx.getLevel();
        ctx.pos = useCtx.getClickedPos();
        ctx.useContext = useCtx;
        safeRun(h.onItemUse, ctx, "onItemUse");
        return ctx.interactionResult;
    }

    @Override
    public float getDamageBonus(AffixInstance inst, Entity entity) {
        ScriptedAffixCallbacks.ScriptedHandler h = resolveHandler();
        if (h == null || h.damageBonusFn == null) {
            return 0F;
        }
        try {
            ScriptedAffixCallbacks.Context ctx = makeContext(inst);
            ctx.target = entity;
            return (float) h.damageBonusFn.applyAsDouble(ctx);
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ScriptedAffix getDamageBonus for {}", this.id(), t);
            return 0F;
        }
    }

    @Override
    public float getDamageProtection(AffixInstance inst, DamageSource source) {
        ScriptedAffixCallbacks.ScriptedHandler h = resolveHandler();
        if (h == null || h.damageProtectionFn == null) {
            return 0F;
        }
        try {
            ScriptedAffixCallbacks.Context ctx = makeContext(inst);
            ctx.source = source;
            return (float) h.damageProtectionFn.applyAsDouble(ctx);
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ScriptedAffix getDamageProtection for {}", this.id(), t);
            return 0F;
        }
    }

    @Override
    public float getDurabilityBonusPercentage(AffixInstance inst) {
        ScriptedAffixCallbacks.ScriptedHandler h = resolveHandler();
        if (h == null || h.durabilityBonusFn == null) {
            return 0F;
        }
        try {
            return (float) h.durabilityBonusFn.applyAsDouble(makeContext(inst));
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ScriptedAffix getDurabilityBonus for {}", this.id(), t);
            return 0F;
        }
    }

    private void safeRun(Consumer<ScriptedAffixCallbacks.Context> fn, ScriptedAffixCallbacks.Context ctx, String hookName) {
        try {
            fn.accept(ctx);
        } catch (Throwable t) {
            ApotheosisJS.LOGGER.error("[ApotheosisJS] Error in ScriptedAffix {} callback for {}", hookName, this.id(), t);
        }
    }
}
