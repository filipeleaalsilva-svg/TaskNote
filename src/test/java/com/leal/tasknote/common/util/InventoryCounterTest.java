package com.leal.tasknote.common.util;

import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;
import com.leal.tasknote.common.data.ClipboardViewHelper;
import com.leal.tasknote.common.data.ClipboardViewHelper.VisibleRow;
import com.leal.tasknote.common.util.InventoryCounter.ItemNode;
import com.leal.tasknote.common.util.InventoryCounter.Snapshot;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryCounterTest {

    private static NBTTagCompound stackTag(String id, int count, int meta) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("id", id);
        tag.setByte("Count", (byte) count);
        tag.setShort("Damage", (short) meta);
        return tag;
    }

    @Test
    void count_sumsMainAndOffhandStacks() {
        List<ItemNode> nodes = Arrays.asList(
            ItemNode.simple(stackTag("minecraft:iron_ingot", 10, 0)),
            ItemNode.simple(stackTag("minecraft:iron_ingot", 6, 0)),
            ItemNode.simple(stackTag("minecraft:gold_ingot", 4, 0))
        );

        Snapshot snap = InventoryCounter.buildSnapshot(nodes, true);
        assertEquals(16, snap.countMatching(stackTag("minecraft:iron_ingot", 1, 0)));
        assertEquals(4, snap.countMatching(stackTag("minecraft:gold_ingot", 1, 0)));
        assertEquals(0, snap.countMatching(stackTag("minecraft:diamond", 1, 0)));
    }

    @Test
    void count_readsShulkerBoxNbtWhenEnabled() {
        NBTTagCompound shulker = stackTag("minecraft:white_shulker_box", 1, 0);
        NBTTagList innerItems = new NBTTagList();
        innerItems.appendTag(stackTag("minecraft:cobblestone", 64, 0));
        innerItems.appendTag(stackTag("minecraft:cobblestone", 32, 0));

        NBTTagCompound bet = new NBTTagCompound();
        bet.setTag("Items", innerItems);
        NBTTagCompound customTag = new NBTTagCompound();
        customTag.setTag("BlockEntityTag", bet);
        shulker.setTag("tag", customTag);

        List<ItemNode> nodes = Arrays.asList(
            ItemNode.simple(stackTag("minecraft:cobblestone", 4, 0)),
            ItemNode.simple(shulker)
        );

        assertEquals(100, InventoryCounter.buildSnapshot(nodes, true).countMatching(stackTag("minecraft:cobblestone", 1, 0)));
        assertEquals(4, InventoryCounter.buildSnapshot(nodes, false).countMatching(stackTag("minecraft:cobblestone", 1, 0)));
    }

    @Test
    void count_readsIItemHandlerBackpacksAndAvoidsDoubleCountingNbt() {
        // Simula mochila que expoe IItemHandler E tambem guarda BlockEntityTag no NBT
        NBTTagCompound backpack = stackTag("somebackpack:backpack", 1, 0);
        NBTTagList duplicateNbtItems = new NBTTagList();
        duplicateNbtItems.appendTag(stackTag("minecraft:redstone", 20, 0));
        NBTTagCompound bet = new NBTTagCompound();
        bet.setTag("Items", duplicateNbtItems);
        NBTTagCompound customTag = new NBTTagCompound();
        customTag.setTag("BlockEntityTag", bet);
        backpack.setTag("tag", customTag);

        List<ItemNode> capChildren = Collections.singletonList(
            ItemNode.simple(stackTag("minecraft:redstone", 20, 0))
        );

        Snapshot snap = InventoryCounter.buildSnapshot(
            Collections.singletonList(ItemNode.withCapability(backpack, capChildren)),
            true
        );

        // Deve contar 20 (via capability) e NAO 40
        assertEquals(20, snap.countMatching(stackTag("minecraft:redstone", 1, 0)));
    }

    @Test
    void count_respectsRecursionDepthLimit() {
        // Profundidade 0 -> mochila1 (depth 1) -> mochila2 (depth 2, limite MAX_CONTAINER_DEPTH=2) -> item (depth 3, ignorado)
        ItemNode tooDeepItem = ItemNode.simple(stackTag("minecraft:emerald", 5, 0));
        ItemNode bagLevel2 = ItemNode.withCapability(
            stackTag("mod:bag2", 1, 0),
            Collections.singletonList(tooDeepItem)
        );
        ItemNode reachableItem = ItemNode.simple(stackTag("minecraft:emerald", 3, 0));
        ItemNode bagLevel1 = ItemNode.withCapability(
            stackTag("mod:bag1", 1, 0),
            Arrays.asList(reachableItem, bagLevel2)
        );
        ItemNode bagRoot = ItemNode.withCapability(
            stackTag("mod:bag0", 1, 0),
            Collections.singletonList(bagLevel1)
        );

        Snapshot snap = InventoryCounter.buildSnapshot(Collections.singletonList(bagRoot), true);
        // depth 0 = bagRoot, depth 1 = bagLevel1, depth 2 = reachableItem (contado!) + bagLevel2 (nao expande filhos em depth 3)
        assertEquals(3, snap.countMatching(stackTag("minecraft:emerald", 1, 0)));
    }

    @Test
    void count_matchesMetadataWildcardAndCustomNbt() {
        NBTTagCompound oakPlanks = stackTag("minecraft:planks", 8, 0);
        NBTTagCompound birchPlanks = stackTag("minecraft:planks", 12, 2);

        NBTTagCompound enchantedSword = stackTag("minecraft:diamond_sword", 1, 0);
        NBTTagCompound enchTag = new NBTTagCompound();
        enchTag.setInteger("CustomPower", 5);
        enchantedSword.setTag("tag", enchTag);

        NBTTagCompound plainSword = stackTag("minecraft:diamond_sword", 1, 0);

        Snapshot snap = InventoryCounter.buildSnapshot(
            Arrays.asList(
                ItemNode.simple(oakPlanks),
                ItemNode.simple(birchPlanks),
                ItemNode.simple(enchantedSword),
                ItemNode.simple(plainSword)
            ),
            false
        );

        // Metadata especifica vs Wildcard (32767)
        assertEquals(8, snap.countMatching(stackTag("minecraft:planks", 1, 0)));
        assertEquals(12, snap.countMatching(stackTag("minecraft:planks", 1, 2)));
        assertEquals(20, snap.countMatching(stackTag("minecraft:planks", 1, InventoryCounter.WILDCARD_METADATA)));

        // Alvo sem tag customizada aceita ambos; alvo com tag customizada exige match exato
        assertEquals(2, snap.countMatching(stackTag("minecraft:diamond_sword", 1, 0)));
        assertEquals(1, snap.countMatching(enchantedSword));
    }

    @Test
    void autoCheck_marksRowCheckedOnlyWhenInventoryMeetsEffectiveRequirement() {
        TaskPage page = new TaskPage("p1", "Crafting");
        TaskEntry parent = new TaskEntry("t1", "Furnaces");
        parent.setMultiplier(2);

        TaskEntry sub = new TaskEntry("s1", "Cobblestone");
        sub.setRequiredCount(8); // efetivo = 16
        sub.setAutoCheck(true);
        sub.setItemSerializedNbt(stackTag("minecraft:cobblestone", 1, 0).toString());
        parent.addSubtask(sub, 10);
        page.addTask(parent, 10);

        Snapshot partial = InventoryCounter.buildSnapshot(
            Collections.singletonList(ItemNode.simple(stackTag("minecraft:cobblestone", 12, 0))),
            false
        );
        List<VisibleRow> rowsPartial = ClipboardViewHelper.buildVisibleRows(page, false, partial);
        assertEquals(2, rowsPartial.size());
        assertFalse(rowsPartial.get(1).isEffectivelyChecked(12));

        Snapshot enough = InventoryCounter.buildSnapshot(
            Collections.singletonList(ItemNode.simple(stackTag("minecraft:cobblestone", 16, 0))),
            false
        );
        // Com showCompleted = false, a subtarefa auto-concluida (16/16) deve ser filtrada!
        List<VisibleRow> rowsEnough = ClipboardViewHelper.buildVisibleRows(page, false, enough);
        assertEquals(1, rowsEnough.size());
    }
}
