package com.hp.apotheosisjs.mixin;

import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 访问原版 EnchantmentMenu 的私有 ContainerLevelAccess 字段。
 */
@Mixin(EnchantmentMenu.class)
public interface EnchantmentMenuAccessor {
    @Accessor("access")
    ContainerLevelAccess apotheosisjs$getAccess();
}
