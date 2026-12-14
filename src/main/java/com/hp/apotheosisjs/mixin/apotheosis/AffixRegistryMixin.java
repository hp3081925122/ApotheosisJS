package com.hp.apotheosisjs.mixin.apotheosis;

import com.hp.apotheosisjs.affix.ScriptedAffix;
import com.mojang.serialization.Codec;
import dev.shadowsoffire.apotheosis.affix.Affix;
import dev.shadowsoffire.apotheosis.affix.AffixRegistry;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 向 1.21.1 AffixRegistry 注册自定义 JS 驱动词条编解码器（apotheosisjs:scripted）。
 */
@Mixin(value = AffixRegistry.class, remap = false)
public abstract class AffixRegistryMixin {

    @SuppressWarnings("unchecked")
    @Inject(method = "registerBuiltinCodecs", at = @At("TAIL"), remap = false)
    private void apotheosisjs$registerScriptedAffixCodec(CallbackInfo ci) {
        ((AffixRegistry) (Object) this).registerCodec(ScriptedAffix.CODEC_ID, (Codec<Affix>) (Codec<?>) ScriptedAffix.CODEC);
    }
}
