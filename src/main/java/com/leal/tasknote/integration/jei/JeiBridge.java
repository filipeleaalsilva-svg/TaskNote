package com.leal.tasknote.integration.jei;

import com.leal.tasknote.common.data.RecipeImportHelper.ExtractedRecipe;

import java.util.HashMap;
import java.util.Map;

/**
 * Ponte segura para a integracao opcional com o JEI.
 * Nao importa nenhuma classe mezz.jei.* para poder ser chamada pela GUI
 * e por testes unitarios mesmo quando o JEI nao esta instalado.
 */
public final class JeiBridge {

    public interface Provider {
        ExtractedRecipe findRecipeForSerializedItem(String itemSerializedNbt);
    }

    private static volatile Provider activeProvider = null;
    private static final Map<String, Boolean> recipePresenceCache = new HashMap<String, Boolean>();

    private JeiBridge() {
    }

    static void setProvider(Provider provider) {
        activeProvider = provider;
        recipePresenceCache.clear();
    }

    public static boolean isJeiActive() {
        return activeProvider != null;
    }

    public static boolean hasRecipeForSerializedItem(String itemSerializedNbt) {
        Provider provider = activeProvider;
        if (provider == null || itemSerializedNbt == null || itemSerializedNbt.isEmpty()) {
            return false;
        }
        Boolean cached = recipePresenceCache.get(itemSerializedNbt);
        if (cached != null) {
            return cached.booleanValue();
        }
        ExtractedRecipe found = provider.findRecipeForSerializedItem(itemSerializedNbt);
        boolean exists = (found != null && !found.getIngredients().isEmpty());
        if (recipePresenceCache.size() > 512) {
            recipePresenceCache.clear();
        }
        recipePresenceCache.put(itemSerializedNbt, Boolean.valueOf(exists));
        return exists;
    }

    public static ExtractedRecipe findRecipeForSerializedItem(String itemSerializedNbt) {
        Provider provider = activeProvider;
        if (provider == null || itemSerializedNbt == null || itemSerializedNbt.isEmpty()) {
            return null;
        }
        return provider.findRecipeForSerializedItem(itemSerializedNbt);
    }
}
