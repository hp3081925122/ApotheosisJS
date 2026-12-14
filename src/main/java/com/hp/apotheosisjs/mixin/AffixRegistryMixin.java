package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.affix.ScriptedAffix;
import dev.shadowsoffire.apotheosis.adventure.affix.Affix;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixRegistry;
import dev.shadowsoffire.placebo.reload.DynamicRegistry;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 向 Apotheosis 的 AffixRegistry 注册自定义脚本词条 Codec（apotheosisjs:scripted）。
 */
@Mixin(value = AffixRegistry.class, remap = false)
public abstract class AffixRegistryMixin extends DynamicRegistry<Affix> {
    protected AffixRegistryMixin(Logger logger, String path, boolean synced, boolean subtypes) {
        super(logger, path, synced, subtypes);
    }

    @Inject(method = "registerBuiltinCodecs()V", at = @At("TAIL"))
    private void apotheosisjs$registerScriptedCodec(CallbackInfo ci) {
        this.registerCodec(ScriptedAffix.CODEC_ID, ScriptedAffix.CODEC);
    }
}
