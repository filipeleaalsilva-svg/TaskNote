package com.leal.tasknote.integration.jei;

import com.leal.tasknote.client.Keybinds;
import com.leal.tasknote.client.gui.GuiClipboard;
import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.ClipboardNbt;
import com.leal.tasknote.common.data.RecipeImportHelper.ExtractedRecipe;
import com.leal.tasknote.common.item.ItemClipboard;
import com.leal.tasknote.common.network.CPacketImportJeiRecipe;
import com.leal.tasknote.common.network.PacketHandler;
import com.leal.tasknote.common.util.ClipboardLocation;
import com.leal.tasknote.common.util.ClipboardLocator;
import com.leal.tasknote.config.TaskNoteConfig;
import mezz.jei.api.IJeiRuntime;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Renderiza o botao de importar receita na tela RecipesGui do JEI e trata
 * o atalho de teclado Keybinds.JEI_IMPORT sobre receitas e listas do JEI.
 *
 * Registrado apenas quando o runtime do JEI esta ativo.
 */
public class JeiClientOverlayHandler {

    private static final class RecipeButton {
        final int x;
        final int y;
        final int w;
        final int h;
        final IRecipeLayoutDrawable layout;

        RecipeButton(int x, int y, int w, int h, IRecipeLayoutDrawable layout) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.layout = layout;
        }

        boolean contains(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final IJeiRuntime runtime;
    private final List<RecipeButton> activeButtons = new ArrayList<RecipeButton>();

    private Field cachedLayoutsField;
    private boolean layoutsFieldResolved = false;
    private Field cachedPosXField;
    private Field cachedPosYField;
    private boolean posFieldsResolved = false;

    public JeiClientOverlayHandler(IJeiRuntime runtime) {
        this.runtime = runtime;
    }

    @SubscribeEvent
    public void onDrawScreenPost(GuiScreenEvent.DrawScreenEvent.Post event) {
        this.activeButtons.clear();
        GuiScreen gui = event.getGui();
        if (gui == null || gui != runtime.getRecipesGui()) {
            return;
        }

        List<IRecipeLayoutDrawable> layouts = getVisibleRecipeLayouts(gui);
        if (layouts.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        int mouseX = event.getMouseX();
        int mouseY = event.getMouseY();
        RecipeButton hoveredBtn = null;

        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();

        for (int i = 0; i < layouts.size(); i++) {
            IRecipeLayoutDrawable layout = layouts.get(i);
            int[] pos = resolveLayoutPos(layout);
            int btnX;
            int btnY;
            if (pos != null) {
                IDrawable bg = layout.getRecipeCategory().getBackground();
                int bgW = bg != null ? bg.getWidth() : 116;
                btnX = pos[0] + bgW + 2;
                btnY = pos[1] + 1;
            } else {
                btnX = 8;
                btnY = 8 + (i * 15);
            }

            int btnW = 16;
            int btnH = 12;
            boolean hovered = mouseX >= btnX && mouseX < btnX + btnW && mouseY >= btnY && mouseY < btnY + btnH;

            Gui.drawRect(btnX - 1, btnY - 1, btnX + btnW + 1, btnY + btnH + 1, 0xFF14181C);
            Gui.drawRect(btnX, btnY, btnX + btnW, btnY + btnH, hovered ? 0xFF2997EB : 0xFF2185D0);
            mc.fontRenderer.drawString("+T", btnX + 3, btnY + 2, 0xFFFFFFFF);

            RecipeButton btn = new RecipeButton(btnX, btnY, btnW, btnH, layout);
            this.activeButtons.add(btn);
            if (hovered) {
                hoveredBtn = btn;
            }
        }

        GlStateManager.enableDepth();
        GlStateManager.popMatrix();

        if (hoveredBtn != null) {
            GuiUtils.drawHoveringText(
                Collections.singletonList(I18n.format("gui.tasknote.jei_import_btn")),
                mouseX,
                mouseY,
                gui.width,
                gui.height,
                200,
                mc.fontRenderer
            );
        }
    }

    @SubscribeEvent
    public void onMouseInputPre(GuiScreenEvent.MouseInputEvent.Pre event) {
        GuiScreen gui = event.getGui();
        if (gui == null || gui != runtime.getRecipesGui() || this.activeButtons.isEmpty()) {
            return;
        }
        if (Mouse.getEventButton() == 0 && Mouse.getEventButtonState()) {
            Minecraft mc = Minecraft.getMinecraft();
            ScaledResolution sr = new ScaledResolution(mc);
            int mx = Mouse.getX() * sr.getScaledWidth() / mc.displayWidth;
            int my = sr.getScaledHeight() - Mouse.getY() * sr.getScaledHeight() / mc.displayHeight - 1;

            for (RecipeButton btn : this.activeButtons) {
                if (btn.contains(mx, my)) {
                    ExtractedRecipe recipe = JeiRecipeExtractor.extractFromLayout(btn.layout);
                    if (recipe != null) {
                        importRecipeToPlayerClipboard(mc, recipe);
                    }
                    event.setCanceled(true);
                    return;
                }
            }
        }
    }

    @SubscribeEvent
    public void onKeyboardInputPre(GuiScreenEvent.KeyboardInputEvent.Pre event) {
        if (!Keyboard.getEventKeyState()) {
            return;
        }
        int importKey = Keybinds.JEI_IMPORT.getKeyCode();
        if (importKey <= 0 || Keyboard.getEventKey() != importKey) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        GuiScreen gui = event.getGui();
        if (mc.player == null || gui == null) {
            return;
        }

        // Nao interceptar tecla quando o usuario esta digitando na busca do JEI ou no campo da prancheta
        if (runtime.getIngredientListOverlay().hasKeyboardFocus()) {
            return;
        }
        if (gui instanceof GuiClipboard && ((GuiClipboard) gui).isInputFocused()) {
            return;
        }

        ScaledResolution sr = new ScaledResolution(mc);
        int mx = Mouse.getX() * sr.getScaledWidth() / mc.displayWidth;
        int my = sr.getScaledHeight() - Mouse.getY() * sr.getScaledHeight() / mc.displayHeight - 1;

        ExtractedRecipe recipe = null;

        // 1. Se estiver na RecipesGui sobre uma receita especifica, usa exatamente aquela receita
        if (gui == runtime.getRecipesGui()) {
            List<IRecipeLayoutDrawable> layouts = getVisibleRecipeLayouts(gui);
            for (IRecipeLayoutDrawable layout : layouts) {
                if (layout.isMouseOver(mx, my)) {
                    recipe = JeiRecipeExtractor.extractFromLayout(layout);
                    break;
                }
            }
        }

        // 2. Caso contrario, verifica ingrediente sob o mouse nos overlays do JEI
        if (recipe == null) {
            ItemStack hoveredStack = getHoveredJeiStack();
            if (!hoveredStack.isEmpty()) {
                recipe = JeiRecipeExtractor.findRecipeForStack(runtime, hoveredStack);
            }
        }

        if (recipe != null) {
            if (importRecipeToPlayerClipboard(mc, recipe)) {
                if (gui instanceof GuiClipboard) {
                    ((GuiClipboard) gui).reloadFromStack();
                }
                event.setCanceled(true);
            }
        }
    }

    private ItemStack getHoveredJeiStack() {
        Object under = runtime.getRecipesGui().getIngredientUnderMouse();
        if (under instanceof ItemStack && !((ItemStack) under).isEmpty()) {
            return (ItemStack) under;
        }
        under = runtime.getIngredientListOverlay().getIngredientUnderMouse();
        if (under instanceof ItemStack && !((ItemStack) under).isEmpty()) {
            return (ItemStack) under;
        }
        under = runtime.getBookmarkOverlay().getIngredientUnderMouse();
        if (under instanceof ItemStack && !((ItemStack) under).isEmpty()) {
            return (ItemStack) under;
        }
        return ItemStack.EMPTY;
    }

    private boolean importRecipeToPlayerClipboard(Minecraft mc, ExtractedRecipe recipe) {
        if (mc.player == null || recipe == null) {
            return false;
        }
        ClipboardLocation loc = (mc.currentScreen instanceof GuiClipboard)
            ? ((GuiClipboard) mc.currentScreen).getClipboardLocation()
            : ClipboardLocator.findFirst(mc.player);

        if (loc == null) {
            mc.player.sendStatusMessage(new TextComponentTranslation("msg.tasknote.no_clipboard"), true);
            return false;
        }

        ItemStack stack = ClipboardLocator.resolve(mc.player, loc);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemClipboard)) {
            mc.player.sendStatusMessage(new TextComponentTranslation("msg.tasknote.no_clipboard"), true);
            return false;
        }

        ClipboardData data = ClipboardNbt.read(stack);
        boolean added = CPacketImportJeiRecipe.applyImportToData(
            data,
            recipe,
            TaskNoteConfig.general.maxTasksPerPage,
            TaskNoteConfig.general.maxSubtasksPerTask
        );
        if (!added) {
            return false;
        }

        ClipboardNbt.write(stack, data);
        PacketHandler.INSTANCE.sendToServer(new CPacketImportJeiRecipe(loc, recipe));
        mc.player.sendStatusMessage(new TextComponentTranslation("msg.tasknote.jei_imported", recipe.getOutputTitle()), true);
        return true;
    }

    private List<IRecipeLayoutDrawable> getVisibleRecipeLayouts(GuiScreen recipesGui) {
        try {
            if (!layoutsFieldResolved) {
                layoutsFieldResolved = true;
                for (Field f : recipesGui.getClass().getDeclaredFields()) {
                    if (List.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        Object val = f.get(recipesGui);
                        if (val instanceof List) {
                            List<?> list = (List<?>) val;
                            if (!list.isEmpty() && list.get(0) instanceof IRecipeLayoutDrawable) {
                                cachedLayoutsField = f;
                                break;
                            }
                            if ("recipeLayouts".equals(f.getName())) {
                                cachedLayoutsField = f;
                                break;
                            }
                        }
                    }
                }
            }
            if (cachedLayoutsField != null) {
                Object val = cachedLayoutsField.get(recipesGui);
                if (val instanceof List) {
                    List<?> raw = (List<?>) val;
                    List<IRecipeLayoutDrawable> out = new ArrayList<IRecipeLayoutDrawable>(raw.size());
                    for (Object o : raw) {
                        if (o instanceof IRecipeLayoutDrawable) {
                            out.add((IRecipeLayoutDrawable) o);
                        }
                    }
                    return out;
                }
            }
        } catch (Exception ignored) {
        }
        return Collections.emptyList();
    }

    private int[] resolveLayoutPos(IRecipeLayoutDrawable layout) {
        try {
            if (!posFieldsResolved) {
                posFieldsResolved = true;
                Class<?> cls = layout.getClass();
                while (cls != null && cls != Object.class) {
                    try {
                        Field fx = cls.getDeclaredField("posX");
                        Field fy = cls.getDeclaredField("posY");
                        fx.setAccessible(true);
                        fy.setAccessible(true);
                        cachedPosXField = fx;
                        cachedPosYField = fy;
                        break;
                    } catch (NoSuchFieldException e) {
                        cls = cls.getSuperclass();
                    }
                }
            }
            if (cachedPosXField != null && cachedPosYField != null) {
                return new int[]{cachedPosXField.getInt(layout), cachedPosYField.getInt(layout)};
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
