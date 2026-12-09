package com.leal.tasknote.common.network;

import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;
import com.leal.tasknote.common.data.ClipboardNbt;
import com.leal.tasknote.common.data.RecipeImportHelper;
import com.leal.tasknote.common.data.RecipeImportHelper.ExtractedRecipe;
import com.leal.tasknote.common.data.RecipeImportHelper.RawIngredient;
import com.leal.tasknote.common.item.ItemClipboard;
import com.leal.tasknote.common.util.ClipboardLocation;
import com.leal.tasknote.common.util.ClipboardLocator;
import com.leal.tasknote.config.TaskNoteConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CPacketImportJeiRecipe implements IMessage {

    private ClipboardLocation location;
    private String outputTitle;
    private String outputItemNbt;
    private int outputCount;
    private List<RawIngredient> ingredients;

    public CPacketImportJeiRecipe() {
    }

    public CPacketImportJeiRecipe(ClipboardLocation location, ExtractedRecipe recipe) {
        this.location = location;
        this.outputTitle = recipe != null ? recipe.getOutputTitle() : "";
        this.outputItemNbt = recipe != null ? recipe.getOutputItemNbt() : "";
        this.outputCount = recipe != null ? recipe.getOutputCount() : 1;
        this.ingredients = new ArrayList<RawIngredient>();
        if (recipe != null && recipe.getIngredients() != null) {
            int limit = Math.min(RecipeImportHelper.HARD_MAX_NETWORK_INGREDIENTS, recipe.getIngredients().size());
            for (int i = 0; i < limit; i++) {
                this.ingredients.add(recipe.getIngredients().get(i));
            }
        }
    }

    public ClipboardLocation getLocation() {
        return location;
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
        return ingredients != null ? Collections.unmodifiableList(ingredients) : Collections.<RawIngredient>emptyList();
    }

    public ExtractedRecipe toExtractedRecipe() {
        return new ExtractedRecipe(outputTitle, outputItemNbt, outputCount, ingredients);
    }

    public static boolean applyImportToData(ClipboardData data, ExtractedRecipe recipe, int maxTasksPerPage, int maxSubtasksPerTask) {
        if (data == null || recipe == null) {
            return false;
        }
        if (recipe.getOutputTitle().isEmpty() && recipe.getOutputItemNbt().isEmpty()) {
            return false;
        }
        TaskPage page = data.getActivePage();
        if (page == null) {
            page = data.addPage("Tasks", ClipboardData.DEFAULT_MAX_PAGES);
            if (page == null) {
                return false;
            }
        }
        TaskEntry entry = RecipeImportHelper.buildRecipeTask(recipe, maxSubtasksPerTask);
        if (entry == null) {
            return false;
        }
        return page.addTask(entry, maxTasksPerPage) != null;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.location = ClipboardLocation.fromBytes(buf);
        this.outputTitle = ClipboardData.truncateTitle(ByteBufUtils.readUTF8String(buf));
        this.outputItemNbt = ByteBufUtils.readUTF8String(buf);
        this.outputCount = Math.max(1, buf.readInt());

        int rawSize = buf.readInt();
        int clampedSize = Math.max(0, Math.min(RecipeImportHelper.HARD_MAX_NETWORK_INGREDIENTS, rawSize));
        this.ingredients = new ArrayList<RawIngredient>(clampedSize);
        for (int i = 0; i < clampedSize; i++) {
            String title = ByteBufUtils.readUTF8String(buf);
            String nbt = ByteBufUtils.readUTF8String(buf);
            int count = buf.readInt();
            this.ingredients.add(new RawIngredient(title, nbt, count));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        this.location.toBytes(buf);
        ByteBufUtils.writeUTF8String(buf, this.outputTitle != null ? this.outputTitle : "");
        ByteBufUtils.writeUTF8String(buf, this.outputItemNbt != null ? this.outputItemNbt : "");
        buf.writeInt(Math.max(1, this.outputCount));

        int size = this.ingredients != null
            ? Math.min(RecipeImportHelper.HARD_MAX_NETWORK_INGREDIENTS, this.ingredients.size())
            : 0;
        buf.writeInt(size);
        for (int i = 0; i < size; i++) {
            RawIngredient ing = this.ingredients.get(i);
            ByteBufUtils.writeUTF8String(buf, ing.getTitle());
            ByteBufUtils.writeUTF8String(buf, ing.getItemSerializedNbt());
            buf.writeInt(ing.getCount());
        }
    }

    public static class Handler implements IMessageHandler<CPacketImportJeiRecipe, IMessage> {
        @Override
        public IMessage onMessage(final CPacketImportJeiRecipe message, final MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    ItemStack stack = ClipboardLocator.resolve(player, message.location);
                    if (!stack.isEmpty() && stack.getItem() instanceof ItemClipboard) {
                        ClipboardData data = ClipboardNbt.read(stack);
                        boolean added = applyImportToData(
                            data,
                            message.toExtractedRecipe(),
                            TaskNoteConfig.general.maxTasksPerPage,
                            TaskNoteConfig.general.maxSubtasksPerTask
                        );
                        if (added) {
                            ClipboardNbt.write(stack, data);
                            ClipboardLocator.markDirty(player, message.location);
                        }
                    }
                }
            });
            return null;
        }
    }
}
