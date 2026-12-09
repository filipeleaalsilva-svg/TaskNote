package com.leal.tasknote.integration.jei;

import com.leal.tasknote.common.data.ClipboardNbt;
import com.leal.tasknote.common.data.RecipeImportHelper.ExtractedRecipe;
import com.leal.tasknote.common.data.RecipeImportHelper.RawIngredient;
import mezz.jei.api.IJeiRuntime;
import mezz.jei.api.IRecipeRegistry;
import mezz.jei.api.gui.IGuiIngredient;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class JeiRecipeExtractor {

    private static final String VANILLA_CRAFTING_UID = "minecraft.crafting";

    private JeiRecipeExtractor() {
    }

    public static ExtractedRecipe extractFromLayout(IRecipeLayout layout) {
        if (layout == null) {
            return null;
        }
        Map<Integer, ? extends IGuiIngredient<ItemStack>> map = layout.getItemStacks().getGuiIngredients();
        if (map == null || map.isEmpty()) {
            return null;
        }

        ItemStack primaryOutput = ItemStack.EMPTY;
        List<RawIngredient> inputs = new ArrayList<RawIngredient>();

        for (IGuiIngredient<ItemStack> ing : map.values()) {
            if (ing == null) {
                continue;
            }
            ItemStack chosen = chooseRepresentativeStack(ing);
            if (chosen.isEmpty()) {
                continue;
            }
            if (ing.isInput()) {
                ItemStack single = chosen.copy();
                int count = Math.max(1, single.getCount());
                single.setCount(1);
                inputs.add(new RawIngredient(
                    single.getDisplayName(),
                    ClipboardNbt.serializeItem(single),
                    count
                ));
            } else if (primaryOutput.isEmpty()) {
                primaryOutput = chosen.copy();
            }
        }

        if (primaryOutput.isEmpty() || inputs.isEmpty()) {
            return null;
        }

        int outCount = Math.max(1, primaryOutput.getCount());
        ItemStack singleOut = primaryOutput.copy();
        singleOut.setCount(1);
        return new ExtractedRecipe(
            singleOut.getDisplayName(),
            ClipboardNbt.serializeItem(singleOut),
            outCount,
            inputs
        );
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static ExtractedRecipe findRecipeForStack(IJeiRuntime runtime, ItemStack targetStack) {
        if (runtime == null || targetStack == null || targetStack.isEmpty()) {
            return null;
        }
        IRecipeRegistry registry = runtime.getRecipeRegistry();
        ItemStack lookup = targetStack.copy();
        lookup.setCount(1);

        IFocus<ItemStack> focus = registry.createFocus(IFocus.Mode.OUTPUT, lookup);
        List<IRecipeCategory> categories = registry.getRecipeCategories(focus);
        if (categories == null || categories.isEmpty()) {
            return null;
        }

        List<IRecipeCategory> ordered = new ArrayList<IRecipeCategory>(categories.size());
        for (IRecipeCategory cat : categories) {
            if (VANILLA_CRAFTING_UID.equals(cat.getUid())) {
                ordered.add(cat);
            }
        }
        for (IRecipeCategory cat : categories) {
            if (!VANILLA_CRAFTING_UID.equals(cat.getUid())) {
                ordered.add(cat);
            }
        }

        for (IRecipeCategory category : ordered) {
            List<IRecipeWrapper> wrappers = registry.getRecipeWrappers(category, focus);
            if (wrappers == null) {
                continue;
            }
            for (IRecipeWrapper wrapper : wrappers) {
                try {
                    IRecipeLayoutDrawable drawable = registry.createRecipeLayoutDrawable(category, wrapper, focus);
                    ExtractedRecipe extracted = extractFromLayout(drawable);
                    if (extracted != null && !extracted.getIngredients().isEmpty()) {
                        return extracted;
                    }
                } catch (RuntimeException ignored) {
                    // Ignora wrapper incompativel de outro mod e tenta o proximo
                }
            }
        }
        return null;
    }

    private static ItemStack chooseRepresentativeStack(IGuiIngredient<ItemStack> ingredient) {
        ItemStack displayed = ingredient.getDisplayedIngredient();
        if (displayed != null && !displayed.isEmpty()) {
            return displayed;
        }
        List<ItemStack> all = ingredient.getAllIngredients();
        if (all != null) {
            for (ItemStack candidate : all) {
                if (candidate != null && !candidate.isEmpty()) {
                    return candidate;
                }
            }
        }
        return ItemStack.EMPTY;
    }
}
