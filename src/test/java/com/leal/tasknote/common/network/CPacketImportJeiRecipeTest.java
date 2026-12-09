package com.leal.tasknote.common.network;

import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.RecipeImportHelper;
import com.leal.tasknote.common.data.RecipeImportHelper.ExtractedRecipe;
import com.leal.tasknote.common.data.RecipeImportHelper.RawIngredient;
import com.leal.tasknote.common.util.ClipboardLocation;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CPacketImportJeiRecipeTest {

    @Test
    void roundTrip_keepsOutputAndIngredients() {
        List<RawIngredient> ingredients = Arrays.asList(
            new RawIngredient("Cobblestone", "{id:\"minecraft:cobblestone\",Count:1b,Damage:0s}", 8),
            new RawIngredient("Redstone", "{id:\"minecraft:redstone\",Count:1b,Damage:0s}", 1)
        );
        ExtractedRecipe recipe = new ExtractedRecipe(
            "Dropper",
            "{id:\"minecraft:dropper\",Count:1b,Damage:0s}",
            1,
            ingredients
        );

        CPacketImportJeiRecipe out = new CPacketImportJeiRecipe(
            new ClipboardLocation(ClipboardLocation.Source.MAIN_HAND, -1),
            recipe
        );

        ByteBuf buf = Unpooled.buffer();
        out.toBytes(buf);

        CPacketImportJeiRecipe in = new CPacketImportJeiRecipe();
        in.fromBytes(buf);

        assertEquals(ClipboardLocation.Source.MAIN_HAND, in.getLocation().getSource());
        assertEquals("Dropper", in.getOutputTitle());
        assertEquals(1, in.getOutputCount());
        assertEquals(2, in.getIngredients().size());
        assertEquals(8, in.getIngredients().get(0).getCount());
        assertEquals("Redstone", in.getIngredients().get(1).getTitle());
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void applyImportToData_appendsTaskToActivePageAndEnforcesTaskLimit() {
        ClipboardData data = ClipboardData.createDefault();
        ExtractedRecipe recipe = new ExtractedRecipe(
            "Furnace",
            "{id:\"minecraft:furnace\",Count:1b,Damage:0s}",
            1,
            Arrays.asList(
                new RawIngredient("Cobblestone", "{id:\"minecraft:cobblestone\",Count:1b,Damage:0s}", 4),
                new RawIngredient("Cobblestone", "{id:\"minecraft:cobblestone\",Count:1b,Damage:0s}", 4)
            )
        );

        assertTrue(CPacketImportJeiRecipe.applyImportToData(data, recipe, 1, 32));
        assertEquals(1, data.getActivePage().getTasks().size());
        assertEquals(1, data.getActivePage().getTasks().get(0).getSubtasks().size());
        assertEquals(8, data.getActivePage().getTasks().get(0).getSubtasks().get(0).getRequiredCount());

        // Limite maxTasksPerPage = 1 atingido
        assertFalse(CPacketImportJeiRecipe.applyImportToData(data, recipe, 1, 32));
    }

    @Test
    void packet_clampsOversizedIngredientsPayload() {
        List<RawIngredient> huge = new ArrayList<RawIngredient>();
        for (int i = 0; i < 120; i++) {
            huge.add(new RawIngredient("Item " + i, "{id:\"minecraft:stone\",Count:1b,Damage:0s}", 1));
        }
        ExtractedRecipe recipe = new ExtractedRecipe("Mega", "{id:\"minecraft:beacon\",Count:1b,Damage:0s}", 1, huge);
        CPacketImportJeiRecipe pkt = new CPacketImportJeiRecipe(
            new ClipboardLocation(ClipboardLocation.Source.MAIN_HAND, -1),
            recipe
        );

        ByteBuf buf = Unpooled.buffer();
        pkt.toBytes(buf);

        CPacketImportJeiRecipe decoded = new CPacketImportJeiRecipe();
        decoded.fromBytes(buf);

        assertEquals(RecipeImportHelper.HARD_MAX_NETWORK_INGREDIENTS, decoded.getIngredients().size());
        assertEquals(0, buf.readableBytes());
    }
}
