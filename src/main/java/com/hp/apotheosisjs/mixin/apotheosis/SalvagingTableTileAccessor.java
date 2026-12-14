package com.hp.apotheosisjs.mixin.apotheosis;

import dev.shadowsoffire.apotheosis.affix.salvaging.SalvagingTableTile;
import dev.shadowsoffire.placebo.cap.InternalItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 访问 SalvagingTableTile 的受保护输出容器字段。
 */
@Mixin(value = SalvagingTableTile.class, remap = false)
public interface SalvagingTableTileAccessor {
    @Accessor("output")
    InternalItemHandler apotheosisjs$getOutput();
}
