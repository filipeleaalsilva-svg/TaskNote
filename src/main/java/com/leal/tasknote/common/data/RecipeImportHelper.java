package com.leal.tasknote.common.data;

import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Logica pura de agrupamento de ingredientes de receitas e expansao sob demanda
 * de sub-receitas, testavel em JUnit sem carregar classes do JEI ou Bootstrap.
 */
public final class RecipeImportHelper {

    public static final int HARD_MAX_NETWORK_INGREDIENTS = 64;

    private RecipeImportHelper() {
    }

    public static final class RawIngredient {
        private final String title;
        private final String itemSerializedNbt;
        private final int count;

        public RawIngredient(String title, String itemSerializedNbt, int count) {
            this.title = ClipboardData.truncateTitle(title);
            this.itemSerializedNbt = itemSerializedNbt != null ? itemSerializedNbt : "";
            this.count = Math.max(0, count);
        }

        public String getTitle() {
            return title;
        }

        public String getItemSerializedNbt() {
            return itemSerializedNbt;
        }

        public int getCount() {
            return count;
        }
    }

    public static final class ExtractedRecipe {
        private final String outputTitle;
        private final String outputItemNbt;
        private final int outputCount;
        private final List<RawIngredient> ingredients;

        public ExtractedRecipe(String outputTitle, String outputItemNbt, int outputCount, List<RawIngredient> ingredients) {
            this.outputTitle = ClipboardData.truncateTitle(outputTitle);
            this.outputItemNbt = outputItemNbt != null ? outputItemNbt : "";
            this.outputCount = Math.max(1, outputCount);
            this.ingredients = ingredients != null ? ingredients : new ArrayList<RawIngredient>();
        }

        public String getOutputTitle() {
            return outputTitle;
        }

        public String getOutputItemNbt() {
            return outputItemNbt;
        }

        public int getOutputCount() {
            return outputCount;
        }

        public List<RawIngredient> getIngredients() {
            return ingredients;
        }
    }

    /**
     * Normaliza um ItemStack serializado em NBT para uma chave de identidade (id + Damage + tag),
     * ignorando o campo Count para agrupar slots identicos na grade de crafting.
     */
    public static String computeDedupeKey(String itemSerializedNbt, String fallbackTitle) {
        if (itemSerializedNbt != null && !itemSerializedNbt.isEmpty()) {
            try {
                NBTTagCompound parsed = JsonToNBT.getTagFromJson(itemSerializedNbt);
                String id = parsed.getString("id");
                if (!id.isEmpty()) {
                    short damage = parsed.getShort("Damage");
                    String tagStr = parsed.hasKey("tag", Constants.NBT.TAG_COMPOUND)
                        ? parsed.getCompoundTag("tag").toString()
                        : "";
                    return id + "@" + damage + "@" + tagStr;
                }
            } catch (NBTException ignored) {
                // Fallback para string bruta abaixo
            }
            return itemSerializedNbt;
        }
        return "title:" + (fallbackTitle != null ? fallbackTitle : "");
    }

    /**
     * Retorna uma copia do NBT do item com Count ajustado para 1 (para icone e contagem consistente).
     */
    public static String normalizeSingleCountNbt(String itemSerializedNbt) {
        if (itemSerializedNbt == null || itemSerializedNbt.isEmpty()) {
            return "";
        }
        try {
            NBTTagCompound parsed = JsonToNBT.getTagFromJson(itemSerializedNbt);
            if (parsed.hasKey("id", Constants.NBT.TAG_STRING)) {
                parsed.setByte("Count", (byte) 1);
                return parsed.toString();
            }
        } catch (NBTException ignored) {
        }
        return itemSerializedNbt;
    }

    public static List<RawIngredient> groupIngredients(List<RawIngredient> rawInputs, int maxResults) {
        List<RawIngredient> result = new ArrayList<RawIngredient>();
        if (rawInputs == null || rawInputs.isEmpty() || maxResults <= 0) {
            return result;
        }

        Map<String, RawIngredient> merged = new LinkedHashMap<String, RawIngredient>();
        for (RawIngredient raw : rawInputs) {
            if (raw == null || raw.getCount() <= 0) {
                continue;
            }
            if (raw.getTitle().isEmpty() && raw.getItemSerializedNbt().isEmpty()) {
                continue;
            }
            String normNbt = normalizeSingleCountNbt(raw.getItemSerializedNbt());
            String key = computeDedupeKey(normNbt, raw.getTitle());
            RawIngredient existing = merged.get(key);
            if (existing != null) {
                merged.put(key, new RawIngredient(existing.getTitle(), existing.getItemSerializedNbt(), existing.getCount() + raw.getCount()));
            } else if (merged.size() < maxResults) {
                merged.put(key, new RawIngredient(raw.getTitle(), normNbt, raw.getCount()));
            }
        }

        result.addAll(merged.values());
        return result;
    }

    public static TaskEntry buildRecipeTask(ExtractedRecipe recipe, int maxSubtasks) {
        if (recipe == null) {
            return null;
        }
        String normOutNbt = normalizeSingleCountNbt(recipe.getOutputItemNbt());
        TaskEntry parent = new TaskEntry(UUID.randomUUID().toString(), recipe.getOutputTitle());
        parent.setItemSerializedNbt(normOutNbt);
        parent.setRequiredCount(recipe.getOutputCount());
        parent.setAutoCheck(!normOutNbt.isEmpty());
        parent.setExpanded(true);

        List<RawIngredient> grouped = groupIngredients(recipe.getIngredients(), maxSubtasks);
        for (RawIngredient ing : grouped) {
            TaskEntry sub = new TaskEntry(UUID.randomUUID().toString(), ing.getTitle());
            sub.setItemSerializedNbt(ing.getItemSerializedNbt());
            sub.setRequiredCount(ing.getCount());
            sub.setAutoCheck(!ing.getItemSerializedNbt().isEmpty());
            parent.addSubtask(sub, maxSubtasks);
        }
        return parent;
    }

    /**
     * Expande uma subtarefa (ou tarefa pai sem subtarefas) substituindo-a pelos ingredientes
     * de sua receita escalados pela quantidade necessaria e mesclando itens repetidos.
     */
    public static boolean expandRecipeIntoTask(TaskEntry parentTask, String subtaskIdToExpand, ExtractedRecipe subRecipe, int maxSubtasks) {
        if (parentTask == null || subRecipe == null) {
            return false;
        }
        List<RawIngredient> grouped = groupIngredients(subRecipe.getIngredients(), maxSubtasks);
        if (grouped.isEmpty()) {
            return false;
        }

        // Caso 1: Expandindo a propria tarefa pai (quando ela ainda nao possui subtarefas)
        if (subtaskIdToExpand == null || subtaskIdToExpand.isEmpty() || parentTask.getId().equals(subtaskIdToExpand)) {
            int needed = Math.max(1, parentTask.getRequiredCount());
            int outPerBatch = Math.max(1, subRecipe.getOutputCount());
            int batches = (needed + outPerBatch - 1) / outPerBatch;

            boolean addedAny = false;
            for (RawIngredient ing : grouped) {
                if (mergeOrAddSubtask(parentTask, ing.getTitle(), ing.getItemSerializedNbt(), ing.getCount() * batches, maxSubtasks)) {
                    addedAny = true;
                }
            }
            if (addedAny) {
                parentTask.setExpanded(true);
            }
            return addedAny;
        }

        // Caso 2: Expandindo uma subtarefa especifica dentro da tarefa pai
        TaskEntry targetSub = null;
        for (TaskEntry sub : parentTask.getSubtasks()) {
            if (sub.getId().equals(subtaskIdToExpand)) {
                targetSub = sub;
                break;
            }
        }
        if (targetSub == null) {
            return false;
        }

        int needed = Math.max(1, targetSub.getRequiredCount());
        int outPerBatch = Math.max(1, subRecipe.getOutputCount());
        int batches = (needed + outPerBatch - 1) / outPerBatch;

        // Verifica espaco disponivel antes de remover a subtarefa original (+1 pois ela sera removida)
        int newDistinctNeeded = 0;
        for (RawIngredient ing : grouped) {
            String key = computeDedupeKey(ing.getItemSerializedNbt(), ing.getTitle());
            boolean existsOther = false;
            for (TaskEntry existing : parentTask.getSubtasks()) {
                if (existing.getId().equals(targetSub.getId())) {
                    continue;
                }
                String existingKey = computeDedupeKey(existing.getItemSerializedNbt(), existing.getTitle());
                if (key.equals(existingKey)) {
                    existsOther = true;
                    break;
                }
            }
            if (!existsOther) {
                newDistinctNeeded++;
            }
        }

        int availableSlots = maxSubtasks - (parentTask.getSubtasks().size() - 1);
        if (newDistinctNeeded > availableSlots) {
            return false;
        }

        parentTask.removeSubtask(targetSub.getId());
        for (RawIngredient ing : grouped) {
            mergeOrAddSubtask(parentTask, ing.getTitle(), ing.getItemSerializedNbt(), ing.getCount() * batches, maxSubtasks);
        }
        parentTask.setExpanded(true);
        return true;
    }

    private static boolean mergeOrAddSubtask(TaskEntry parent, String title, String normItemNbt, int addCount, int maxSubtasks) {
        String key = computeDedupeKey(normItemNbt, title);
        for (TaskEntry existing : parent.getSubtasks()) {
            String existingKey = computeDedupeKey(existing.getItemSerializedNbt(), existing.getTitle());
            if (key.equals(existingKey)) {
                existing.setRequiredCount(existing.getRequiredCount() + addCount);
                return true;
            }
        }
        TaskEntry created = new TaskEntry(UUID.randomUUID().toString(), title);
        created.setItemSerializedNbt(normItemNbt);
        created.setRequiredCount(addCount);
        created.setAutoCheck(!normItemNbt.isEmpty());
        return parent.addSubtask(created, maxSubtasks) != null;
    }
}
