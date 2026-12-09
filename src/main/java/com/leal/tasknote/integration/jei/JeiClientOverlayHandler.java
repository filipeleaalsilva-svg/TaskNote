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
import net.minecraft.client.gui.GuiButton;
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
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Renderiza o botao de importar receita na tela RecipesGui do JEI/HEI alinhado
 * com o mesmo tamanho e estilo dos botoes nativos do layout, e trata o atalho Keybinds.JEI_IMPORT.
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
    private List<Field> cachedButtonFields = null;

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
            RecipeButton btn = computeAlignedButton(layout, i);
            boolean hovered = btn.contains(mouseX, mouseY);

            drawNativeStyleMiniButton(btn.x, btn.y, btn.w, btn.h, hovered);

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

    /**
     * Desenha um botao quadrado identico em escala/estilo aos botoes do JEI/HEI (+, favorito, bookmark)
     * com um icone pixel-art de mini prancheta dentro.
     */
    private static void drawNativeStyleMiniButton(int x, int y, int w, int h, boolean hovered) {
        int border = 0xFF0A0A0A;
        int topHighlight = hovered ? 0xFF6B778D : 0xFF555555;
        int fill = hovered ? 0xFF3E4A5E : 0xFF2B2B2B;
        int bottomShadow = 0xFF171717;

        Gui.drawRect(x, y, x + w, y + h, border);
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + 2, topHighlight);
        Gui.drawRect(x + 1, y + h - 2, x + w - 1, y + h - 1, bottomShadow);

        // Icone pixel-art centralizado de prancheta (7x8 px)
        int ix = x + (w - 7) / 2;
        int iy = y + (h - 8) / 2;
        int paperCol = hovered ? 0xFFFFFFFF : 0xFFE2E2E2;
        int clipCol = hovered ? 0xFF54A8E8 : 0xFF2185D0;
        int lineCol = 0xFF3A3A3A;

        // Folha 5x7 + clipe azul 3x2 no topo
        Gui.drawRect(ix + 1, iy + 1, ix + 6, iy + 8, paperCol);
        Gui.drawRect(ix + 2, iy, ix + 5, iy + 2, clipCol);
        // 2 linhas de checklist na mini folha
        Gui.drawRect(ix + 2, iy + 3, ix + 5, iy + 4, lineCol);
        Gui.drawRect(ix + 2, iy + 5, ix + 5, iy + 6, lineCol);
    }

    /**
     * Calcula a posicao e tamanho exatos baseados nos botoes existentes do RecipeLayout (JEI e HEI),
     * empilhando acima do botao mais alto sem sobreposicao e sem sair da coluna do layout.
     */
    private RecipeButton computeAlignedButton(IRecipeLayoutDrawable layout, int fallbackIndex) {
        List<GuiButton> siblingButtons = extractLayoutButtons(layout);
        int[] pos = resolveLayoutPos(layout);
        IDrawable bg = layout.getRecipeCategory().getBackground();
        int bgW = bg != null ? bg.getWidth() : 116;
        int bgH = bg != null ? bg.getHeight() : 54;

        if (!siblingButtons.isEmpty()) {
            GuiButton ref = siblingButtons.get(0);
            int btnW = Math.max(10, ref.width);
            int btnH = Math.max(10, ref.height);
            int colX = ref.x;

            int minY = Integer.MAX_VALUE;
            int maxY = Integer.MIN_VALUE;
            for (GuiButton b : siblingButtons) {
                if (b.x == colX) {
                    if (b.y < minY) {
                        minY = b.y;
                    }
                    if (b.y > maxY) {
                        maxY = b.y;
                    }
                }
            }
            if (minY == Integer.MAX_VALUE) {
                minY = ref.y;
                maxY = ref.y;
            }

            // Calcula o passo vertical entre botoes do HEI/JEI (normalmente btnH + 2)
            int step = btnH + 2;
            int candidateAbove = minY - step;
            int topLimit = (pos != null) ? (pos[1] - 5) : 28;

            if (candidateAbove >= topLimit) {
                return new RecipeButton(colX, candidateAbove, btnW, btnH, layout);
            }

            // Se a coluna da direita ja estiver cheia ate o topo (ex: 3 botoes do HEI em receita baixa),
            // posiciona dentro da borda superior direita do card da receita, acima do slot de output,
            // mantendo-se 100% dentro do layout da receita e sem sobrepor nenhum botao!
            if (pos != null) {
                int insideRightX = colX - btnW - 3;
                int insideTopY = pos[1];
                if (!overlapsAny(insideRightX, insideTopY, btnW, btnH, siblingButtons)) {
                    return new RecipeButton(insideRightX, insideTopY, btnW, btnH, layout);
                }
            }

            return new RecipeButton(colX, maxY + step, btnW, btnH, layout);
        }

        if (pos != null) {
            int size = 12;
            int bx = pos[0] + bgW + 3;
            int by = pos[1] + bgH - (size * 2) - 4;
            return new RecipeButton(bx, by, size, size, layout);
        }

        return new RecipeButton(8, 8 + (fallbackIndex * 14), 12, 12, layout);
    }

    private static boolean overlapsAny(int x, int y, int w, int h, List<GuiButton> buttons) {
        for (GuiButton b : buttons) {
            if (x < b.x + b.width && x + w > b.x && y < b.y + b.height && y + h > b.y) {
                return true;
            }
        }
        return false;
    }

    private List<GuiButton> extractLayoutButtons(IRecipeLayoutDrawable layout) {
        List<GuiButton> found = new ArrayList<GuiButton>();
        try {
            if (cachedButtonFields == null) {
                List<Field> fields = new ArrayList<Field>();
                Class<?> cls = layout.getClass();
                while (cls != null && cls != Object.class) {
                    for (Field f : cls.getDeclaredFields()) {
                        if (GuiButton.class.isAssignableFrom(f.getType()) || Collection.class.isAssignableFrom(f.getType())) {
                            f.setAccessible(true);
                            fields.add(f);
                        }
                    }
                    cls = cls.getSuperclass();
                }
                cachedButtonFields = fields;
            }
            for (Field f : cachedButtonFields) {
                Object val = f.get(layout);
                if (val instanceof GuiButton) {
                    found.add((GuiButton) val);
                } else if (val instanceof Collection) {
                    for (Object item : (Collection<?>) val) {
                        if (item instanceof GuiButton) {
                            found.add((GuiButton) item);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return found;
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

        if (gui == runtime.getRecipesGui()) {
            List<IRecipeLayoutDrawable> layouts = getVisibleRecipeLayouts(gui);
            for (IRecipeLayoutDrawable layout : layouts) {
                if (layout.isMouseOver(mx, my)) {
                    recipe = JeiRecipeExtractor.extractFromLayout(layout);
                    break;
                }
            }
        }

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
