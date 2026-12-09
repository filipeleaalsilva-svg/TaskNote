package com.leal.tasknote.integration.jei;

import com.leal.tasknote.client.gui.GuiClipboard;
import com.leal.tasknote.common.data.ClipboardNbt;
import com.leal.tasknote.common.data.RecipeImportHelper.ExtractedRecipe;
import mezz.jei.api.IJeiRuntime;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.ISubtypeRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.gui.IGuiProperties;
import mezz.jei.api.gui.IGuiScreenHandler;
import mezz.jei.api.ingredients.IModIngredientRegistration;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

@JEIPlugin
public class TaskNoteJeiPlugin implements IModPlugin {

    private static JeiClientOverlayHandler registeredHandler = null;

    @Override
    public void registerItemSubtypes(ISubtypeRegistry subtypeRegistry) {
    }

    @Override
    public void registerIngredients(IModIngredientRegistration registry) {
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
    }

    @Override
    public void register(IModRegistry registry) {
        registry.addGuiScreenHandler(GuiClipboard.class, new IGuiScreenHandler<GuiClipboard>() {
            @Override
            public IGuiProperties apply(final GuiClipboard gui) {
                return new IGuiProperties() {
                    @Override
                    public Class<? extends GuiScreen> getGuiClass() {
                        return GuiClipboard.class;
                    }

                    @Override
                    public int getGuiLeft() {
                        return gui.getGuiLeft();
                    }

                    @Override
                    public int getGuiTop() {
                        return gui.getGuiTop();
                    }

                    @Override
                    public int getGuiXSize() {
                        return gui.getBoardWidthWithPen();
                    }

                    @Override
                    public int getGuiYSize() {
                        return gui.getBoardHeight();
                    }

                    @Override
                    public int getScreenWidth() {
                        return gui.width;
                    }

                    @Override
                    public int getScreenHeight() {
                        return gui.height;
                    }
                };
            }
        });
    }

    @Override
    public void onRuntimeAvailable(final IJeiRuntime jeiRuntime) {
        JeiBridge.setProvider(new JeiBridge.Provider() {
            @Override
            public ExtractedRecipe findRecipeForSerializedItem(String itemSerializedNbt) {
                ItemStack stack = ClipboardNbt.deserializeItem(itemSerializedNbt);
                if (stack.isEmpty()) {
                    return null;
                }
                return JeiRecipeExtractor.findRecipeForStack(jeiRuntime, stack);
            }
        });

        if (registeredHandler != null) {
            MinecraftForge.EVENT_BUS.unregister(registeredHandler);
        }
        registeredHandler = new JeiClientOverlayHandler(jeiRuntime);
        MinecraftForge.EVENT_BUS.register(registeredHandler);
    }
}
