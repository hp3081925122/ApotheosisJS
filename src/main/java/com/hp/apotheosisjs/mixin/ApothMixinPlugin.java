package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.ModCompat;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * 条件 Mixin 加载插件：
 * 根据子包路径在类加载前判断目标 Apothic 子模组是否已安装，未安装时跳过对应 Mixin，实现彻底软依赖隔离。
 */
public class ApothMixinPlugin implements IMixinConfigPlugin {
    private static final String PREFIX = "com.hp.apotheosisjs.mixin.";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.startsWith(PREFIX + "apotheosis.")) {
            return isModPresent(ModCompat.APOTHEOSIS_ID);
        }
        if (mixinClassName.startsWith(PREFIX + "enchanting.")) {
            return isModPresent(ModCompat.ENCHANTING_ID);
        }
        if (mixinClassName.startsWith(PREFIX + "spawners.")) {
            return isModPresent(ModCompat.SPAWNERS_ID);
        }
        if (mixinClassName.startsWith(PREFIX + "attributes.")) {
            return isModPresent(ModCompat.ATTRIBUTES_ID);
        }
        return true;
    }

    private static boolean isModPresent(String modId) {
        FMLLoader loader = FMLLoader.getCurrentOrNull();
        LoadingModList list = loader != null ? loader.getLoadingModList() : null;
        return list != null && list.getModFileById(modId) != null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
