package com.hp.apotheosisjs.mixin.enchanting;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 访问原版 EnchantmentMenu 的受保护字段 access 与 enchantSlots。
 */
@Mixin(EnchantmentMenu.class)
public interface EnchantmentMenuAccessor {
    @Accessor("access")
    ContainerLevelAccess apotheosisjs$getAccess();

    @Accessor("enchantSlots")
    Container apotheosisjs$getEnchantSlots();
}
