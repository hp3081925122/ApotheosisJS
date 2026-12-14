package com.hp.apotheosisjs.kubejs.recipe;

import com.hp.apotheosisjs.ApotheosisJS;
import dev.latvian.mods.kubejs.plugin.builtin.wrapper.IngredientWrapper;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.SimpleRecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.UniqueIdBuilder;
import dev.latvian.mods.kubejs.recipe.filter.RecipeMatchContext;
import dev.latvian.mods.kubejs.recipe.match.ItemMatch;
import dev.latvian.mods.kubejs.recipe.match.ReplacementMatchInfo;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * 兼容自定义动态注册表 Ingredient 的安全原料组件（组件 ID：apotheosisjs:safe_ingredient）：
 * 用于神化拆解配方等包含 AffixItemIngredient（在 RecipeManager 阶段 RarityRegistry 尚未绑定）的场景，
 * 避免 KubeJS 校验 isEmpty() 时触发 DynamicHolder 未绑定 NPE 导致原生配方回退。
 */
public final class ApothSafeIngredientComponent extends SimpleRecipeComponent<Ingredient> {

    public static final TypeInfo TYPE_INFO = TypeInfo.of(Ingredient.class);

    public static final RecipeComponentType<Ingredient> TYPE = RecipeComponentType.unit(
            ResourceLocation.fromNamespaceAndPath(ApotheosisJS.MOD_ID, "safe_ingredient"),
            ApothSafeIngredientComponent::new
    );

    public ApothSafeIngredientComponent(RecipeComponentType<?> type) {
        super(type, Ingredient.CODEC_NONEMPTY, TYPE_INFO);
    }

    @Override
    public boolean hasPriority(RecipeMatchContext cx, Object from) {
        return IngredientWrapper.isIngredientLike(from);
    }

    @Override
    public Ingredient wrap(RecipeScriptContext cx, Object from) {
        return IngredientWrapper.wrap(cx.cx(), from);
    }

    @Override
    public boolean matches(RecipeMatchContext cx, Ingredient value, ReplacementMatchInfo match) {
        if (value == null) {
            return false;
        }
        try {
            return match.match() instanceof ItemMatch m && !isEmpty(value) && m.matches(cx, value, match.exact());
        } catch (RuntimeException ignored) {
            // 自定义动态 Ingredient（如 AffixItemIngredient）在重载期尚未绑定注册表时视为不匹配普通物品过滤
            return false;
        }
    }

    @Override
    public Ingredient replace(RecipeScriptContext cx, Ingredient original, ReplacementMatchInfo match, Object with) {
        return matches(cx, original, match) ? wrap(cx, with) : original;
    }

    @Override
    public boolean isEmpty(Ingredient value) {
        if (value == null) {
            return true;
        }
        if (value.isCustom()) {
            try {
                return value.isEmpty() || value.hasNoItems();
            } catch (RuntimeException ignored) {
                // 延迟绑定的自定义 Ingredient（如 apotheosis:affix）在配方加载阶段安全视为非空
                return false;
            }
        }
        return value.isEmpty() || value.hasNoItems();
    }

    @Override
    public void buildUniqueId(UniqueIdBuilder builder, Ingredient value) {
        if (value == null) {
            return;
        }
        try {
            TagKey<Item> tag = IngredientWrapper.tagKeyOf(value);
            if (tag != null) {
                builder.append(tag.location());
                return;
            }
            ItemStack[] items = value.getItems();
            if (items.length > 0 && !items[0].isEmpty()) {
                builder.append(items[0].kjs$getIdLocation());
            }
        } catch (RuntimeException ignored) {
            // 跳过尚未绑定动态注册表的自定义 Ingredient 唯一 ID 推导
        }
    }
}
