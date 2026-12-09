package com.leal.tasknote.integration.jei;

import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.RecipeImportHelper;
import com.leal.tasknote.common.data.RecipeImportHelper.ExtractedRecipe;
import com.leal.tasknote.common.data.RecipeImportHelper.RawIngredient;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JeiIntegrationTest {

    @Test
    void recipeExtractor_groupsIdenticalIngredientsIgnoringStackCountField() {
        // 8 slots individuais de 1x Cobblestone (mesmo id e Damage, mesmo se Count variar no NBT bruto)
        List<RawIngredient> slots = Arrays.asList(
            new RawIngredient("Cobblestone", "{id:\"minecraft:cobblestone\",Count:1b,Damage:0s}", 1),
            new RawIngredient("Cobblestone", "{id:\"minecraft:cobblestone\",Count:64b,Damage:0s}", 1),
            new RawIngredient("Oak Planks", "{id:\"minecraft:planks\",Count:1b,Damage:0s}", 2),
            new RawIngredient("Birch Planks", "{id:\"minecraft:planks\",Count:1b,Damage:2s}", 2)
        );

        List<RawIngredient> grouped = RecipeImportHelper.groupIngredients(slots, 32);
        assertEquals(3, grouped.size());
        assertEquals(2, grouped.get(0).getCount()); // 2x Cobblestone agrupados
        assertEquals(2, grouped.get(1).getCount()); // 2x Oak Planks (meta 0)
        assertEquals(2, grouped.get(2).getCount()); // 2x Birch Planks (meta 2 separado)
    }

    @Test
    void expandRecipeIntoTask_scalesBatchesAndMergesDuplicateMaterials() {
        // Tarefa pai: Piston Machine (precisa de 3x Piston e 2x Iron Ingot)
        ExtractedRecipe mainRecipe = new ExtractedRecipe(
            "Piston Machine",
            "{id:\"mod:machine\",Count:1b,Damage:0s}",
            1,
            Arrays.asList(
                new RawIngredient("Piston", "{id:\"minecraft:piston\",Count:1b,Damage:0s}", 3),
                new RawIngredient("Iron Ingot", "{id:\"minecraft:iron_ingot\",Count:1b,Damage:0s}", 2)
            )
        );
        TaskEntry parent = RecipeImportHelper.buildRecipeTask(mainRecipe, 32);
        String pistonSubId = parent.getSubtasks().get(0).getId();

        // Sub-receita de 2x Piston (supondo receita que produz 2 Pistons por lote usando 1 Iron Ingot + 4 Cobblestone)
        // Para suprir 3 Pistons -> ceil(3 / 2.0) = 2 lotes -> 2x Iron Ingot + 8x Cobblestone
        ExtractedRecipe pistonRecipe = new ExtractedRecipe(
            "Piston",
            "{id:\"minecraft:piston\",Count:2b,Damage:0s}",
            2,
            Arrays.asList(
                new RawIngredient("Iron Ingot", "{id:\"minecraft:iron_ingot\",Count:1b,Damage:0s}", 1),
                new RawIngredient("Cobblestone", "{id:\"minecraft:cobblestone\",Count:1b,Damage:0s}", 4)
            )
        );

        assertTrue(RecipeImportHelper.expandRecipeIntoTask(parent, pistonSubId, pistonRecipe, 32));
        // Piston foi substituido; Iron Ingot mesclou (2 + 2 = 4) e Cobblestone entrou com 8
        assertEquals(2, parent.getSubtasks().size());
        assertEquals("Iron Ingot", parent.getSubtasks().get(0).getTitle());
        assertEquals(4, parent.getSubtasks().get(0).getRequiredCount());
        assertEquals("Cobblestone", parent.getSubtasks().get(1).getTitle());
        assertEquals(8, parent.getSubtasks().get(1).getRequiredCount());
    }

    @Test
    void jeiBridge_reportsUnavailableCleanlyWhenModNotLoaded() {
        // Sem Loader do Forge inicializado em JUnit, JeiBridge nao deve carregar classes mezz.jei.*
        assertEquals(false, JeiBridge.isJeiActive());
        assertEquals(null, JeiBridge.findRecipeForSerializedItem("{id:\"minecraft:furnace\",Count:1b,Damage:0s}"));
    }
}
