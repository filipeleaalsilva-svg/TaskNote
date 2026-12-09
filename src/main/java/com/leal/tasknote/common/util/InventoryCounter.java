package com.leal.tasknote.common.util;

import com.leal.tasknote.integration.baubles.BaublesCompat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Contador de itens em tempo real com suporte a inventario principal, offhand,
 * Shulker Boxes (BlockEntityTag.Items) e mochilas de mods (IItemHandler).
 *
 * O motor de contagem opera sobre ItemNode/NBTTagCompound para permitir
 * testes unitarios completos em JUnit sem exigir Bootstrap do Minecraft.
 */
public final class InventoryCounter {

    public static final int WILDCARD_METADATA = 32767;
    public static final int MAX_CONTAINER_DEPTH = 2;

    private static long lastScanTick = -1L;
    private static int lastPlayerId = -1;
    private static boolean lastBackpacksFlag = false;
    private static Snapshot cachedSnapshot = Snapshot.EMPTY;

    private InventoryCounter() {
    }

    /**
     * Representacao desacoplada de um slot para varredura recursiva e testes unitarios.
     */
    public static final class ItemNode {
        private final NBTTagCompound stackNbt;
        private final List<ItemNode> capabilityChildren;
        private final boolean hasItemHandlerCapability;

        public ItemNode(NBTTagCompound stackNbt, List<ItemNode> capabilityChildren, boolean hasItemHandlerCapability) {
            this.stackNbt = stackNbt;
            this.capabilityChildren = capabilityChildren != null ? capabilityChildren : Collections.<ItemNode>emptyList();
            this.hasItemHandlerCapability = hasItemHandlerCapability;
        }

        public static ItemNode simple(NBTTagCompound stackNbt) {
            return new ItemNode(stackNbt, Collections.<ItemNode>emptyList(), false);
        }

        public static ItemNode withCapability(NBTTagCompound stackNbt, List<ItemNode> children) {
            return new ItemNode(stackNbt, children, true);
        }

        public NBTTagCompound getStackNbt() {
            return stackNbt;
        }

        public List<ItemNode> getCapabilityChildren() {
            return capabilityChildren;
        }

        public boolean hasItemHandlerCapability() {
            return hasItemHandlerCapability;
        }
    }

    /**
     * Instantaneo imutavel de contagens indexado por id do item para consulta rapida na GUI/HUD.
     */
    public static final class Snapshot {
        public static final Snapshot EMPTY = new Snapshot(Collections.<BucketEntry>emptyList());

        private final Map<String, List<BucketEntry>> byRegistryId;

        Snapshot(List<BucketEntry> entries) {
            Map<String, List<BucketEntry>> map = new HashMap<String, List<BucketEntry>>();
            for (BucketEntry entry : entries) {
                List<BucketEntry> list = map.get(entry.id);
                if (list == null) {
                    list = new ArrayList<BucketEntry>();
                    map.put(entry.id, list);
                }
                list.add(entry);
            }
            this.byRegistryId = map;
        }

        public int countMatching(String serializedTargetNbt) {
            if (serializedTargetNbt == null || serializedTargetNbt.isEmpty()) {
                return 0;
            }
            try {
                return countMatching(JsonToNBT.getTagFromJson(serializedTargetNbt));
            } catch (NBTException e) {
                return 0;
            }
        }

        public int countMatching(NBTTagCompound targetStackNbt) {
            if (targetStackNbt == null || !targetStackNbt.hasKey("id", Constants.NBT.TAG_STRING)) {
                return 0;
            }
            String targetId = targetStackNbt.getString("id");
            if (targetId.isEmpty() || "minecraft:air".equals(targetId)) {
                return 0;
            }
            List<BucketEntry> candidates = byRegistryId.get(targetId);
            if (candidates == null || candidates.isEmpty()) {
                return 0;
            }

            int targetMeta = targetStackNbt.getShort("Damage");
            NBTTagCompound targetCustomTag = targetStackNbt.hasKey("tag", Constants.NBT.TAG_COMPOUND)
                ? targetStackNbt.getCompoundTag("tag")
                : null;

            int total = 0;
            for (BucketEntry candidate : candidates) {
                boolean metaMatches = (targetMeta == WILDCARD_METADATA) || (candidate.meta == targetMeta);
                if (!metaMatches) {
                    continue;
                }
                if (targetCustomTag != null && !targetCustomTag.equals(candidate.customTag)) {
                    continue;
                }
                total += candidate.count;
            }
            return total;
        }
    }

    static final class BucketEntry {
        final String id;
        final int meta;
        final NBTTagCompound customTag;
        int count;

        BucketEntry(String id, int meta, NBTTagCompound customTag, int count) {
            this.id = id;
            this.meta = meta;
            this.customTag = customTag != null ? customTag.copy() : null;
            this.count = count;
        }

        boolean matchesExact(String otherId, int otherMeta, NBTTagCompound otherTag) {
            if (!this.id.equals(otherId) || this.meta != otherMeta) {
                return false;
            }
            if (this.customTag == null) {
                return otherTag == null;
            }
            return this.customTag.equals(otherTag);
        }
    }

    /**
     * Constroi um Snapshot a partir de uma lista de ItemNodes (testavel sem Minecraft).
     */
    public static Snapshot buildSnapshot(List<ItemNode> rootNodes, boolean includeContainers) {
        if (rootNodes == null || rootNodes.isEmpty()) {
            return Snapshot.EMPTY;
        }
        List<BucketEntry> buckets = new ArrayList<BucketEntry>();
        for (ItemNode node : rootNodes) {
            accumulateNode(node, includeContainers, 0, buckets);
        }
        return new Snapshot(buckets);
    }

    private static void accumulateNode(ItemNode node, boolean includeContainers, int depth, List<BucketEntry> buckets) {
        if (node == null || node.getStackNbt() == null) {
            return;
        }
        NBTTagCompound stackNbt = node.getStackNbt();
        String id = stackNbt.getString("id");
        int count = getStackCount(stackNbt);
        if (id.isEmpty() || "minecraft:air".equals(id) || count <= 0) {
            return;
        }

        int meta = stackNbt.getShort("Damage");
        NBTTagCompound customTag = stackNbt.hasKey("tag", Constants.NBT.TAG_COMPOUND)
            ? stackNbt.getCompoundTag("tag")
            : null;

        addBucketCount(buckets, id, meta, customTag, count);

        if (!includeContainers || depth >= MAX_CONTAINER_DEPTH) {
            return;
        }

        // Prioriza IItemHandler; so le BlockEntityTag.Items se nao houver capability (evita contagem dupla)
        if (node.hasItemHandlerCapability()) {
            for (ItemNode child : node.getCapabilityChildren()) {
                accumulateNode(child, true, depth + 1, buckets);
            }
        } else if (customTag != null && customTag.hasKey("BlockEntityTag", Constants.NBT.TAG_COMPOUND)) {
            NBTTagCompound bet = customTag.getCompoundTag("BlockEntityTag");
            if (bet.hasKey("Items", Constants.NBT.TAG_LIST)) {
                NBTTagList itemsList = bet.getTagList("Items", Constants.NBT.TAG_COMPOUND);
                for (int i = 0; i < itemsList.tagCount(); i++) {
                    NBTTagCompound innerStack = itemsList.getCompoundTagAt(i);
                    accumulateNode(ItemNode.simple(innerStack), true, depth + 1, buckets);
                }
            }
        }
    }

    private static int getStackCount(NBTTagCompound stackNbt) {
        if (stackNbt.hasKey("Count", Constants.NBT.TAG_ANY_NUMERIC)) {
            return stackNbt.getInteger("Count");
        }
        return 0;
    }

    private static void addBucketCount(List<BucketEntry> buckets, String id, int meta, NBTTagCompound customTag, int count) {
        for (BucketEntry existing : buckets) {
            if (existing.matchesExact(id, meta, customTag)) {
                existing.count += count;
                return;
            }
        }
        buckets.add(new BucketEntry(id, meta, customTag, count));
    }

    /**
     * Retorna o Snapshot em cache do jogador, reescaneando apenas a cada scanIntervalTicks.
     */
    public static Snapshot getCachedPlayerSnapshot(EntityPlayer player, boolean includeContainers, int scanIntervalTicks) {
        if (player == null || player.world == null) {
            return Snapshot.EMPTY;
        }
        long now = player.world.getTotalWorldTime();
        int interval = Math.max(1, scanIntervalTicks);
        int pid = player.getEntityId();

        if (pid == lastPlayerId
            && includeContainers == lastBackpacksFlag
            && lastScanTick >= 0
            && (now - lastScanTick) >= 0
            && (now - lastScanTick) < interval) {
            return cachedSnapshot;
        }

        cachedSnapshot = scanPlayerNow(player, includeContainers);
        lastScanTick = now;
        lastPlayerId = pid;
        lastBackpacksFlag = includeContainers;
        return cachedSnapshot;
    }

    public static void invalidateCache() {
        lastScanTick = -1L;
        cachedSnapshot = Snapshot.EMPTY;
    }

    public static Snapshot scanPlayerNow(EntityPlayer player, boolean includeContainers) {
        if (player == null) {
            return Snapshot.EMPTY;
        }
        List<ItemNode> nodes = new ArrayList<ItemNode>();
        for (int i = 0; i < player.inventory.mainInventory.size(); i++) {
            ItemStack stack = player.inventory.mainInventory.get(i);
            if (!stack.isEmpty()) {
                nodes.add(stackToNode(stack, includeContainers, 0));
            }
        }
        for (int i = 0; i < player.inventory.offHandInventory.size(); i++) {
            ItemStack stack = player.inventory.offHandInventory.get(i);
            if (!stack.isEmpty()) {
                nodes.add(stackToNode(stack, includeContainers, 0));
            }
        }
        if (includeContainers) {
            int baubleSlots = BaublesCompat.getSlotCount(player);
            for (int b = 0; b < baubleSlots; b++) {
                ItemStack baubleStack = BaublesCompat.getStackInSlot(player, b);
                if (!baubleStack.isEmpty()) {
                    nodes.add(stackToNode(baubleStack, true, 0));
                }
            }
        }
        return buildSnapshot(nodes, includeContainers);
    }

    private static ItemNode stackToNode(ItemStack stack, boolean includeContainers, int depth) {
        NBTTagCompound nbt = stack.writeToNBT(new NBTTagCompound());
        if (!includeContainers || depth >= MAX_CONTAINER_DEPTH) {
            return ItemNode.simple(nbt);
        }
        if (stack.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null)) {
            IItemHandler handler = stack.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
            if (handler != null) {
                List<ItemNode> children = new ArrayList<ItemNode>();
                int slots = handler.getSlots();
                for (int s = 0; s < slots; s++) {
                    ItemStack inner = handler.getStackInSlot(s);
                    if (!inner.isEmpty()) {
                        children.add(stackToNode(inner, true, depth + 1));
                    }
                }
                return ItemNode.withCapability(nbt, children);
            }
        }
        return ItemNode.simple(nbt);
    }
}
