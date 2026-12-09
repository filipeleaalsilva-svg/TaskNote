package com.leal.tasknote.client.gui;

import com.leal.tasknote.TaskNoteMod;
import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;
import com.leal.tasknote.common.data.ClipboardNbt;
import com.leal.tasknote.common.data.ClipboardPalette;
import com.leal.tasknote.common.data.ClipboardTextFormat;
import com.leal.tasknote.common.data.ClipboardViewHelper;
import com.leal.tasknote.common.data.ClipboardViewHelper.VisibleRow;
import com.leal.tasknote.common.data.RecipeImportHelper;
import com.leal.tasknote.common.data.RecipeImportHelper.ExtractedRecipe;
import com.leal.tasknote.common.item.ItemClipboard;
import com.leal.tasknote.common.network.CPacketSyncClipboard;
import com.leal.tasknote.common.network.PacketHandler;
import com.leal.tasknote.common.util.ClipboardLocation;
import com.leal.tasknote.common.util.ClipboardLocator;
import com.leal.tasknote.common.util.InventoryCounter;
import com.leal.tasknote.config.TaskNoteConfig;
import com.leal.tasknote.integration.jei.JeiBridge;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@SideOnly(Side.CLIENT)
public class GuiClipboard extends GuiScreen {

    private static final int MIN_BOARD_WIDTH = 240;
    private static final int MAX_BOARD_WIDTH = 520;
    private static final int MIN_BOARD_HEIGHT = 190;
    private static final int MAX_BOARD_HEIGHT = 380;
    private static final int ROW_HEIGHT = 16;
    private static final int PEN_HEIGHT = 58;

    private enum InputMode {
        NEW_TASK,
        NEW_SUBTASK,
        RENAME_PAGE
    }

    private enum ResizeDrag {
        NONE,
        WIDTH_ONLY,
        WIDTH_AND_HEIGHT
    }

    private static final class HitRegion {
        final int x;
        final int y;
        final int w;
        final int h;
        final Runnable action;

        HitRegion(int x, int y, int w, int h, Runnable action) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.action = action;
        }

        boolean contains(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final ClipboardLocation location;
    private ClipboardData data;

    private int boardWidth = 300;
    private int boardHeight = 224;
    private int guiLeft;
    private int guiTop;
    private int scrollOffset = 0;
    private int lastMaxScroll = 0;
    private int tabScrollOffset = 0;
    private boolean showStylePanel = false;

    // Barra inferior
    private GuiTextField inputField;
    private InputMode inputMode = InputMode.NEW_TASK;
    private String targetParentTaskId = "";

    // Edicao / criacao inline direto na linha pautada
    private GuiTextField inlineField;
    private boolean inlineActive = false;
    private String inlineEditingTaskId = ""; // "" = nova tarefa na linha clicada
    private int inlineLineY = 0;
    private int inlineLineX = 0;
    private int inlineLineW = 160;

    // Interacao de arrastar caneta (scroll) e redimensionar prancheta
    private boolean draggingPen = false;
    private int penTrackTop = 0;
    private int penTrackBottom = 0;
    private int penHitX = 0;

    private ResizeDrag resizeDrag = ResizeDrag.NONE;
    private int resizeStartMouseX = 0;
    private int resizeStartMouseY = 0;
    private int resizeStartW = 300;
    private int resizeStartH = 224;

    private List<String> pendingTooltip = null;
    private final List<HitRegion> hitRegions = new ArrayList<HitRegion>();

    public GuiClipboard(EntityPlayer player, ClipboardLocation location) {
        this.location = location;
        ItemStack stack = ClipboardLocator.resolve(player, location);
        this.data = ClipboardNbt.read(stack);
        if (this.data.getPages().isEmpty()) {
            this.data = ClipboardData.createDefault();
        }
    }

    @Override
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        recalculateBounds();

        String prevText = (this.inputField != null) ? this.inputField.getText() : "";
        boolean wasFocused = (this.inputField != null) && this.inputField.isFocused();
        this.inputField = new GuiTextField(0, this.fontRenderer, this.guiLeft + 14, this.guiTop + this.boardHeight - 28, 180, 14);
        this.inputField.setMaxStringLength(ClipboardData.MAX_TITLE_LENGTH);
        this.inputField.setEnableBackgroundDrawing(true);
        this.inputField.setFocused(wasFocused);
        this.inputField.setText(prevText);

        this.inlineField = new GuiTextField(1, this.fontRenderer, this.guiLeft + 20, this.guiTop + 60, 180, 12);
        this.inlineField.setMaxStringLength(ClipboardData.MAX_TITLE_LENGTH);
        this.inlineField.setEnableBackgroundDrawing(false);
        this.inlineActive = false;
    }

    private void recalculateBounds() {
        int maxAllowedW = Math.max(MIN_BOARD_WIDTH, Math.min(MAX_BOARD_WIDTH, this.width - 28));
        int maxAllowedH = Math.max(MIN_BOARD_HEIGHT, Math.min(MAX_BOARD_HEIGHT, this.height - 20));
        this.boardWidth = Math.max(MIN_BOARD_WIDTH, Math.min(maxAllowedW, TaskNoteConfig.appearance.boardWidth));
        this.boardHeight = Math.max(MIN_BOARD_HEIGHT, Math.min(maxAllowedH, TaskNoteConfig.appearance.boardHeight));
        this.guiLeft = (this.width - this.boardWidth) / 2;
        this.guiTop = (this.height - this.boardHeight) / 2;
    }

    public int getGuiLeft() {
        return this.guiLeft;
    }

    public int getGuiTop() {
        return this.guiTop;
    }

    public int getBoardWidthWithPen() {
        return this.boardWidth + 16;
    }

    public int getBoardHeight() {
        return this.boardHeight;
    }

    public ClipboardLocation getClipboardLocation() {
        return this.location;
    }

    public boolean isInputFocused() {
        return (this.inlineActive && this.inlineField != null && this.inlineField.isFocused())
            || (this.inputField != null && this.inputField.isFocused());
    }

    public void reloadFromStack() {
        if (this.mc != null && this.mc.player != null) {
            ItemStack stack = ClipboardLocator.resolve(this.mc.player, this.location);
            if (!stack.isEmpty() && stack.getItem() instanceof ItemClipboard) {
                this.data = ClipboardNbt.read(stack);
            }
        }
    }

    @Override
    public void onGuiClosed() {
        commitInlineEditIfNonEmpty();
        Keyboard.enableRepeatEvents(false);
        super.onGuiClosed();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.mc.player == null) {
            return;
        }
        ItemStack stack = ClipboardLocator.resolve(this.mc.player, this.location);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemClipboard)) {
            this.mc.displayGuiScreen(null);
            return;
        }
        if (this.inputField != null) {
            this.inputField.updateCursorCounter();
        }
        if (this.inlineActive && this.inlineField != null) {
            this.inlineField.updateCursorCounter();
        }
    }

    private void syncChanges() {
        if (this.mc != null && this.mc.player != null) {
            ItemStack stack = ClipboardLocator.resolve(this.mc.player, this.location);
            if (!stack.isEmpty() && stack.getItem() instanceof ItemClipboard) {
                ClipboardNbt.write(stack, this.data);
            }
        }
        PacketHandler.INSTANCE.sendToServer(new CPacketSyncClipboard(this.location, ClipboardNbt.toNbt(this.data)));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        this.hitRegions.clear();
        this.pendingTooltip = null;
        recalculateBounds();

        boolean globalDark = TaskNoteConfig.appearance.guiTheme == TaskNoteConfig.GuiTheme.DARK;
        boolean dark = ClipboardPalette.isDarkPaper(this.data.getPaperStyle(), globalDark);
        int paperBg = ClipboardPalette.getPaperBackground(this.data.getPaperStyle(), globalDark);
        int lineCol = ClipboardPalette.getPaperLineColor(this.data.getPaperStyle(), globalDark);
        int textCol = ClipboardPalette.getTextColor(this.data.getTextColorIndex(), dark);
        int mutedCol = dark ? 0xFF7A8290 : 0xFF848075;
        int btnBg = dark ? 0xFF2B313B : (this.data.getPaperStyle() == 3 ? 0xFFE0D1B3 : 0xFFE6E0CF);
        int btnHover = dark ? 0xFF394250 : (this.data.getPaperStyle() == 3 ? 0xFFD1BE99 : 0xFFD6CEB8);

        int accentIdx = this.data.getAccentColorIndex();
        int accentPrimary = ClipboardPalette.getAccentPrimary(accentIdx);
        int accentLight = ClipboardPalette.getAccentLight(accentIdx);
        int accentDark = ClipboardPalette.getAccentDark(accentIdx);

        int rightEdge = guiLeft + boardWidth;
        int bottomEdge = guiTop + boardHeight;

        // 1. Moldura da prancheta + alca discreta de redimensionamento na borda direita/canto inferior
        drawRect(guiLeft - 2, guiTop - 2, rightEdge + 2, bottomEdge + 2, 0xFF181A1D);
        drawRect(guiLeft, guiTop, rightEdge, bottomEdge, 0xFF343940);
        drawRect(guiLeft + 2, guiTop + 2, rightEdge - 2, guiTop + 4, 0xFF4C535E);

        // Indicador visual de redimensionamento na borda direita e canto inferior direito
        boolean hoverResizeCorner = mouseX >= rightEdge - 10 && mouseX <= rightEdge + 2
            && mouseY >= bottomEdge - 10 && mouseY <= bottomEdge + 2;
        boolean hoverResizeRight = !hoverResizeCorner
            && mouseX >= rightEdge - 5 && mouseX <= rightEdge + 2
            && mouseY >= guiTop + 16 && mouseY < bottomEdge - 10;
        int gripCol = (hoverResizeCorner || hoverResizeRight || resizeDrag != ResizeDrag.NONE) ? accentLight : 0xFF5A626E;
        drawRect(rightEdge - 3, guiTop + boardHeight / 2 - 10, rightEdge - 2, guiTop + boardHeight / 2 + 10, gripCol);
        drawRect(rightEdge - 7, bottomEdge - 3, rightEdge - 2, bottomEdge - 2, gripCol);
        drawRect(rightEdge - 3, bottomEdge - 7, rightEdge - 2, bottomEdge - 2, gripCol);

        // 2. Clipe colorido central no topo com "TaskNote" gravado
        int clipW = 84;
        int clipLeft = guiLeft + (boardWidth - clipW) / 2;
        drawRect(clipLeft - 2, guiTop - 6, clipLeft + clipW + 2, guiTop + 13, 0xFF14181C);
        drawRect(clipLeft, guiTop - 4, clipLeft + clipW, guiTop + 11, accentDark);
        drawRect(clipLeft + 2, guiTop - 3, clipLeft + clipW - 2, guiTop + 9, accentPrimary);
        drawRect(clipLeft + 4, guiTop - 2, clipLeft + clipW - 4, guiTop + 1, accentLight);
        String brand = "TaskNote";
        int brandX = clipLeft + (clipW - this.fontRenderer.getStringWidth(brand)) / 2;
        this.fontRenderer.drawStringWithShadow(brand, brandX, guiTop - 1, 0xFFFFFFFF);

        // 3. Folha de papel interna + linhas pautadas
        int paperLeft = guiLeft + 10;
        int paperTop = guiTop + 15;
        int paperRight = rightEdge - 10;
        int paperBottom = bottomEdge - 10;
        drawRect(paperLeft, paperTop, paperRight, paperBottom, paperBg);

        int styleExtra = this.showStylePanel ? 16 : 0;
        int listTop = paperTop + 38 + styleExtra;
        int listBottom = paperBottom - 24;
        for (int ly = listTop + ROW_HEIGHT; ly <= listBottom; ly += ROW_HEIGHT) {
            drawRect(paperLeft + 4, ly - 1, paperRight - 4, ly, lineCol);
        }

        // 4. Abas de paginas (com botao Undo caso haja pagina excluida)
        drawPageTabs(paperLeft + 4, paperTop + 4, paperRight - 4, mouseX, mouseY, btnBg, btnHover, textCol, accentPrimary);

        // 5. Barra de ferramentas (Pin, Hide/Show, Clear, Paste, Export, Style, HUD)
        drawToolbar(paperLeft + 4, paperTop + 21, paperRight - 4, mouseX, mouseY, btnBg, btnHover, textCol, accentPrimary);

        // 6. Painel inline de cores (se aberto)
        if (this.showStylePanel) {
            drawStyleSelector(paperLeft + 4, paperTop + 37, paperRight - 4, mouseX, mouseY, btnBg, btnHover, textCol);
        }

        // 7. Lista de tarefas (multi-linha alinhada a pauta + clique direto nas linhas + tooltip)
        drawTaskList(paperLeft + 4, listTop, paperRight - 4, listBottom, mouseX, mouseY, textCol, mutedCol, btnBg, btnHover, accentPrimary, dark);

        // 8. Caneta lateral direita funcionando como scrollbar interativa!
        drawPenScrollbar(rightEdge + 4, guiTop + 22, bottomEdge - 22, mouseX, mouseY, accentPrimary, accentLight);

        // 9. Barra inferior de adicao/edicao
        drawInputBar(paperLeft + 4, paperBottom - 20, paperRight - 4, mouseX, mouseY, btnBg, btnHover, textCol, mutedCol, accentPrimary);

        // 10. Campo de edicao inline na linha clicada (se ativo)
        if (this.inlineActive && this.inlineField != null) {
            drawRect(this.inlineLineX - 2, this.inlineLineY - 1, this.inlineLineX + this.inlineLineW, this.inlineLineY + 12, dark ? 0xCC262D38 : 0xEEFFFFFF);
            drawRect(this.inlineLineX - 2, this.inlineLineY + 11, this.inlineLineX + this.inlineLineW, this.inlineLineY + 12, accentPrimary);
            this.inlineField.x = this.inlineLineX;
            this.inlineField.y = this.inlineLineY + 1;
            this.inlineField.width = this.inlineLineW - 4;
            this.inlineField.setTextColor(textCol);
            this.inlineField.drawTextBox();
        }

        super.drawScreen(mouseX, mouseY, partialTicks);

        if (this.pendingTooltip != null && !this.pendingTooltip.isEmpty()) {
            GuiUtils.drawHoveringText(this.pendingTooltip, mouseX, mouseY, this.width, this.height, 240, this.fontRenderer);
        }
    }

    private void drawPenScrollbar(int penX, int trackTop, int trackBottom, int mouseX, int mouseY, int accentPrimary, int accentLight) {
        this.penHitX = penX;
        this.penTrackTop = trackTop;
        this.penTrackBottom = Math.max(trackTop + PEN_HEIGHT + 8, trackBottom);

        int trackH = this.penTrackBottom - this.penTrackTop;
        int travel = Math.max(0, trackH - PEN_HEIGHT);
        int penTop = this.penTrackTop;
        if (this.lastMaxScroll > 0 && travel > 0) {
            penTop += (travel * this.scrollOffset) / this.lastMaxScroll;
        }
        int penBottom = penTop + PEN_HEIGHT;

        // Trilho sutil atras da caneta quando ha rolagem disponivel
        if (this.lastMaxScroll > 0) {
            drawRect(penX + 2, this.penTrackTop, penX + 4, this.penTrackBottom, 0x66181A1D);
        }

        boolean hovered = (mouseX >= penX - 2 && mouseX <= penX + 10 && mouseY >= penTop - 4 && mouseY <= penBottom + 7)
            || this.draggingPen;
        int bodyCol = hovered ? accentLight : accentPrimary;

        drawRect(penX - 1, penTop - 4, penX + 7, penBottom + 8, 0xFF181A1D);
        drawRect(penX, penTop, penX + 6, penBottom, bodyCol);
        drawRect(penX + 1, penTop, penX + 3, penBottom, accentLight);
        drawRect(penX, penTop - 3, penX + 6, penTop, 0xFFE8C15A);
        drawRect(penX, penTop + 18, penX + 6, penTop + 20, 0xFFE8C15A);
        drawRect(penX + 6, penTop + 6, penX + 9, penTop + 23, 0xFFE8C15A);
        drawRect(penX + 1, penBottom, penX + 5, penBottom + 5, 0xFFE0B070);
        drawRect(penX + 2, penBottom + 5, penX + 4, penBottom + 7, 0xFF222222);
    }

    private void drawPageTabs(int left, int top, int right, int mouseX, int mouseY, int btnBg, int btnHover, int textCol, int accentCol) {
        final List<TaskPage> pages = this.data.getPages();
        final TaskPage activePage = this.data.getActivePage();
        if (this.tabScrollOffset >= pages.size()) {
            this.tabScrollOffset = Math.max(0, pages.size() - 1);
        }

        boolean showUndo = this.data.hasDeletedPage() && pages.size() < TaskNoteConfig.general.maxPages;
        String undoLabel = I18n.format("gui.tasknote.undo_page");
        int undoW = showUndo ? (this.fontRenderer.getStringWidth(undoLabel) + 8) : 0;

        int rightControlsReserve = 34 + (showUndo ? (undoW + 4) : 0);
        int maxTabsRight = right - rightControlsReserve - 16;

        int curX = left;
        if (this.tabScrollOffset > 0) {
            curX += drawMiniButton(curX, top, 10, 13, "<", mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                @Override
                public void run() {
                    tabScrollOffset = Math.max(0, tabScrollOffset - 1);
                }
            }) + 2;
        }

        int lastRenderedIndex = this.tabScrollOffset;
        for (int i = this.tabScrollOffset; i < pages.size(); i++) {
            final TaskPage page = pages.get(i);
            boolean isActive = (activePage != null && activePage.getId().equals(page.getId()));
            String label = this.fontRenderer.trimStringToWidth(page.getTitle(), 64);
            int tabW = Math.max(24, this.fontRenderer.getStringWidth(label) + 8);
            if (curX + tabW > maxTabsRight && i > this.tabScrollOffset) {
                break;
            }
            drawMiniButton(
                curX, top, tabW, 13, label, mouseX, mouseY,
                isActive ? accentCol : btnBg,
                isActive ? accentCol : btnHover,
                isActive ? 0xFFFFFFFF : textCol,
                new Runnable() {
                    @Override
                    public void run() {
                        cancelInlineEdit();
                        data.setActivePageId(page.getId());
                        scrollOffset = 0;
                        resetInputMode();
                        syncChanges();
                    }
                }
            );
            curX += tabW + 2;
            lastRenderedIndex = i;
        }

        if (lastRenderedIndex < pages.size() - 1) {
            curX += drawMiniButton(curX, top, 10, 13, ">", mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                @Override
                public void run() {
                    tabScrollOffset = Math.min(pages.size() - 1, tabScrollOffset + 1);
                }
            }) + 2;
        }

        if (pages.size() < TaskNoteConfig.general.maxPages) {
            drawMiniButton(curX, top, 13, 13, "+", mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                @Override
                public void run() {
                    cancelInlineEdit();
                    String title = I18n.format("gui.tasknote.new_page", pages.size() + 1);
                    TaskPage created = data.addPage(title, TaskNoteConfig.general.maxPages);
                    if (created != null) {
                        data.setActivePageId(created.getId());
                        scrollOffset = 0;
                        resetInputMode();
                        syncChanges();
                    }
                }
            });
        }

        int rightX = right;
        if (pages.size() > 1 && activePage != null) {
            rightX -= 13;
            drawMiniButton(rightX, top, 13, 13, "x", mouseX, mouseY, btnBg, 0xFFC0392B, textCol, new Runnable() {
                @Override
                public void run() {
                    cancelInlineEdit();
                    if (data.removePage(activePage.getId())) {
                        scrollOffset = 0;
                        resetInputMode();
                        syncChanges();
                    }
                }
            });
            rightX -= 2;
        }
        if (activePage != null) {
            rightX -= 13;
            drawMiniButton(rightX, top, 13, 13, "R", mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                @Override
                public void run() {
                    cancelInlineEdit();
                    inputMode = InputMode.RENAME_PAGE;
                    inputField.setText(activePage.getTitle());
                    inputField.setFocused(true);
                }
            });
            rightX -= 2;
        }
        if (showUndo) {
            rightX -= undoW;
            drawMiniButton(rightX, top, undoW, 13, undoLabel, mouseX, mouseY, accentCol, ClipboardPalette.getAccentLight(data.getAccentColorIndex()), 0xFFFFFFFF, new Runnable() {
                @Override
                public void run() {
                    cancelInlineEdit();
                    if (data.restoreLastDeletedPage(TaskNoteConfig.general.maxPages) != null) {
                        scrollOffset = 0;
                        syncChanges();
                    }
                }
            });
        }
    }

    private void drawToolbar(int left, int top, int right, int mouseX, int mouseY, int btnBg, int btnHover, int textCol, int accentCol) {
        final TaskPage activePage = this.data.getActivePage();
        boolean pinned = ClipboardViewHelper.isActivePagePinned(this.data);
        String pinText = I18n.format(pinned ? "gui.tasknote.pinned" : "gui.tasknote.pin");
        int pinW = this.fontRenderer.getStringWidth(pinText) + 6;

        int curX = left;
        curX += drawMiniButton(
            curX, top, pinW, 13, pinText, mouseX, mouseY,
            pinned ? accentCol : btnBg,
            pinned ? accentCol : btnHover,
            pinned ? 0xFFFFFFFF : textCol,
            new Runnable() {
                @Override
                public void run() {
                    ClipboardViewHelper.togglePinActivePage(data);
                    syncChanges();
                }
            }
        ) + 2;

        String filterText = I18n.format(this.data.isShowCompleted() ? "gui.tasknote.hide_done" : "gui.tasknote.show_done");
        int filterW = this.fontRenderer.getStringWidth(filterText) + 6;
        curX += drawMiniButton(curX, top, filterW, 13, filterText, mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
            @Override
            public void run() {
                cancelInlineEdit();
                data.setShowCompleted(!data.isShowCompleted());
                scrollOffset = 0;
                syncChanges();
            }
        }) + 2;

        if (activePage != null) {
            String clearText = I18n.format("gui.tasknote.clear_done");
            int clearW = this.fontRenderer.getStringWidth(clearText) + 6;
            curX += drawMiniButton(curX, top, clearW, 13, clearText, mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                @Override
                public void run() {
                    cancelInlineEdit();
                    if (activePage.clearCompleted() > 0) {
                        scrollOffset = 0;
                        syncChanges();
                    }
                }
            }) + 2;

            String pasteText = I18n.format("gui.tasknote.paste");
            int pasteW = this.fontRenderer.getStringWidth(pasteText) + 6;
            if (curX + pasteW < right - 72) {
                curX += drawMiniButton(curX, top, pasteW, 13, pasteText, mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                    @Override
                    public void run() {
                        pasteClipboardIntoActivePage();
                    }
                }) + 2;
            }

            String exportText = I18n.format("gui.tasknote.export");
            int exportW = this.fontRenderer.getStringWidth(exportText) + 6;
            if (curX + exportW < right - 40) {
                curX += drawMiniButton(curX, top, exportW, 13, exportText, mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                    @Override
                    public void run() {
                        exportActivePageToFileAndClipboard();
                    }
                }) + 2;
            }
        }

        // Botoes a direita: [Style/Color] e [HUD]
        int rightX = right;
        String hudEditText = I18n.format("gui.tasknote.edit_hud");
        int hudEditW = this.fontRenderer.getStringWidth(hudEditText) + 6;
        rightX -= hudEditW;
        drawMiniButton(rightX, top, hudEditW, 13, hudEditText, mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
            @Override
            public void run() {
                mc.displayGuiScreen(new GuiHudEditor(GuiClipboard.this, data));
            }
        });

        rightX -= 2;
        String colorText = I18n.format("gui.tasknote.color");
        int colorW = this.fontRenderer.getStringWidth(colorText) + 6;
        rightX -= colorW;
        if (rightX >= curX) {
            drawMiniButton(
                rightX, top, colorW, 13, colorText, mouseX, mouseY,
                this.showStylePanel ? accentCol : btnBg,
                this.showStylePanel ? accentCol : btnHover,
                this.showStylePanel ? 0xFFFFFFFF : textCol,
                new Runnable() {
                    @Override
                    public void run() {
                        showStylePanel = !showStylePanel;
                    }
                }
            );
        }
    }

    private void drawStyleSelector(int left, int top, int right, int mouseX, int mouseY, int btnBg, int btnHover, int textCol) {
        int curX = left;
        String clipLbl = I18n.format("gui.tasknote.label_board");
        this.fontRenderer.drawString(clipLbl, curX, top + 2, textCol);
        curX += this.fontRenderer.getStringWidth(clipLbl) + 3;

        for (int i = 0; i < ClipboardPalette.ACCENT_COUNT; i++) {
            final int idx = i;
            int col = ClipboardPalette.getAccentPrimary(idx);
            boolean sel = (this.data.getAccentColorIndex() == idx);
            if (sel) {
                drawRect(curX - 1, top, curX + 10, top + 11, textCol);
            }
            drawRect(curX, top + 1, curX + 9, top + 10, col);
            this.hitRegions.add(new HitRegion(curX, top, 10, 11, new Runnable() {
                @Override
                public void run() {
                    data.setAccentColorIndex(idx);
                    syncChanges();
                }
            }));
            curX += 11;
        }

        curX += 4;
        String txtLbl = I18n.format("gui.tasknote.label_text");
        this.fontRenderer.drawString(txtLbl, curX, top + 2, textCol);
        curX += this.fontRenderer.getStringWidth(txtLbl) + 3;

        boolean isDark = ClipboardPalette.isDarkPaper(
            this.data.getPaperStyle(),
            TaskNoteConfig.appearance.guiTheme == TaskNoteConfig.GuiTheme.DARK
        );
        for (int i = 0; i < ClipboardPalette.TEXT_COLOR_COUNT; i++) {
            final int idx = i;
            int col = ClipboardPalette.getTextColor(idx, isDark);
            boolean sel = (this.data.getTextColorIndex() == idx);
            if (sel) {
                drawRect(curX - 1, top, curX + 10, top + 11, ClipboardPalette.getAccentPrimary(this.data.getAccentColorIndex()));
            }
            drawRect(curX, top + 1, curX + 9, top + 10, col);
            this.hitRegions.add(new HitRegion(curX, top, 10, 11, new Runnable() {
                @Override
                public void run() {
                    data.setTextColorIndex(idx);
                    syncChanges();
                }
            }));
            curX += 11;
        }

        // Botao de estilo do papel (Auto -> Light -> Dark -> Sepia)
        String paperKey;
        switch (this.data.getPaperStyle()) {
            case 1:
                paperKey = "gui.tasknote.paper_light";
                break;
            case 2:
                paperKey = "gui.tasknote.paper_dark";
                break;
            case 3:
                paperKey = "gui.tasknote.paper_sepia";
                break;
            default:
                paperKey = "gui.tasknote.paper_auto";
                break;
        }
        String paperText = I18n.format(paperKey);
        int paperW = this.fontRenderer.getStringWidth(paperText) + 6;
        int paperX = Math.max(curX + 3, right - paperW);
        if (paperX + paperW <= right + 2) {
            drawMiniButton(paperX, top, paperW, 12, paperText, mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                @Override
                public void run() {
                    int next = (data.getPaperStyle() + 1) % ClipboardPalette.PAPER_STYLE_COUNT;
                    data.setPaperStyle(next);
                    syncChanges();
                }
            });
        }
    }

    private void drawTaskList(int left, int top, int right, int bottom, int mouseX, int mouseY, int textCol, int mutedCol, int btnBg, int btnHover, int accentCol, boolean dark) {
        final TaskPage activePage = this.data.getActivePage();
        if (activePage == null) {
            return;
        }

        InventoryCounter.Snapshot invSnapshot = InventoryCounter.getCachedPlayerSnapshot(
            this.mc.player,
            TaskNoteConfig.general.enableBackpackCounting,
            TaskNoteConfig.general.inventoryScanIntervalTicks
        );

        List<VisibleRow> rows = ClipboardViewHelper.buildVisibleRows(activePage, this.data.isShowCompleted(), invSnapshot);
        int totalSlots = Math.max(1, (bottom - top) / ROW_HEIGHT);

        if (rows.isEmpty()) {
            this.lastMaxScroll = 0;
            this.scrollOffset = 0;
            if (!this.inlineActive) {
                String emptyMsg = this.fontRenderer.trimStringToWidth(I18n.format("gui.tasknote.empty"), right - left - 8);
                this.fontRenderer.drawString(emptyMsg, left + 4, top + 4, mutedCol);
            }
            registerBlankLineClicks(left, top, right, bottom, 0, totalSlots);
            return;
        }

        this.lastMaxScroll = Math.max(0, rows.size() - Math.max(1, totalSlots - 1));
        if (this.scrollOffset > this.lastMaxScroll) {
            this.scrollOffset = this.lastMaxScroll;
        }
        if (this.scrollOffset < 0) {
            this.scrollOffset = 0;
        }

        int usedSlots = 0;
        for (int idx = this.scrollOffset; idx < rows.size() && usedSlots < totalSlots; idx++) {
            final VisibleRow row = rows.get(idx);
            final TaskEntry entry = row.getEntry();
            final int req = row.getEffectiveRequiredCount();
            final boolean hasItem = !entry.getItemSerializedNbt().isEmpty();
            final int available = hasItem ? invSnapshot.countMatching(entry.getItemSerializedNbt()) : 0;
            final boolean checked = row.isEffectivelyChecked(available);

            int rowTop = top + (usedSlots * ROW_HEIGHT);
            int indentX = left + 2 + (row.getDepth() * 12);

            int cbX = indentX;
            int cbY = rowTop + 3;
            int contentX = cbX + 13;
            if (!row.isSubtask() && !entry.getSubtasks().isEmpty()) {
                contentX += 12;
            }
            if (hasItem) {
                contentX += 14;
            }

            // Calcula largura ocupada pelos botoes da direita antes de quebrar as linhas do texto
            int actionRight = right - 2;
            actionRight -= 11; // [x]

            if (hasItem && req > 0) {
                actionRight -= 12; // [A]
            }
            boolean canOfferExpand = hasItem
                && (row.isSubtask() || entry.getSubtasks().isEmpty())
                && JeiBridge.isJeiActive()
                && JeiBridge.hasRecipeForSerializedItem(entry.getItemSerializedNbt());
            if (canOfferExpand) {
                actionRight -= 12; // [E]
            }
            if (!row.isSubtask()) {
                if (entry.getSubtasks().size() < TaskNoteConfig.general.maxSubtasksPerTask) {
                    actionRight -= 13; // [+]
                }
                if (!entry.getSubtasks().isEmpty() || entry.getRequiredCount() > 0 || entry.getMultiplier() > 1) {
                    String multLabel = entry.getMultiplier() + "x";
                    actionRight -= (12 + 11 + this.fontRenderer.getStringWidth(multLabel) + 4);
                }
            }
            String countText = "";
            if (hasItem && req > 0) {
                countText = available + "/" + req;
                actionRight -= (this.fontRenderer.getStringWidth(countText) + 4);
            } else if (req > 0) {
                countText = "(" + req + ")";
                actionRight -= (this.fontRenderer.getStringWidth(countText) + 4);
            }

            int availWidth = Math.max(30, actionRight - contentX - 4);
            List<String> wrappedLines = this.fontRenderer.listFormattedStringToWidth(entry.getTitle(), availWidth);
            boolean multiLine = wrappedLines.size() > 1 && (usedSlots + 1 < totalSlots);
            int rowSpanSlots = multiLine ? 2 : 1;
            int rowPixelHeight = rowSpanSlots * ROW_HEIGHT;

            if (mouseX >= left && mouseX < right && mouseY >= rowTop && mouseY < rowTop + rowPixelHeight) {
                drawRect(left, rowTop, right, rowTop + rowPixelHeight - 1, dark ? 0x2254A8E8 : 0x182185D0);
            }

            // Checkbox (10x10)
            int cbBorder = checked ? 0xFF27AE60 : accentCol;
            drawRect(cbX, cbY, cbX + 10, cbY + 10, cbBorder);
            drawRect(cbX + 1, cbY + 1, cbX + 9, cbY + 9, checked ? 0xFF2ECC71 : (dark ? 0xFF1C2026 : 0xFFFFFFFF));
            if (checked) {
                this.fontRenderer.drawString("x", cbX + 2, cbY + 1, 0xFFFFFFFF);
            }
            this.hitRegions.add(new HitRegion(cbX, cbY, 10, 10, new Runnable() {
                @Override
                public void run() {
                    cancelInlineEdit();
                    if (entry.isAutoCheck()) {
                        entry.setAutoCheck(false);
                    }
                    entry.setChecked(!checked);
                    syncChanges();
                }
            }));

            int drawCurX = cbX + 13;
            if (!row.isSubtask() && !entry.getSubtasks().isEmpty()) {
                String arrow = entry.isExpanded() ? "v" : ">";
                drawMiniButton(drawCurX, rowTop + 2, 10, 11, arrow, mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                    @Override
                    public void run() {
                        cancelInlineEdit();
                        entry.setExpanded(!entry.isExpanded());
                        syncChanges();
                    }
                });
                drawCurX += 12;
            }

            if (hasItem) {
                ItemStack icon = ClipboardNbt.deserializeItem(entry.getItemSerializedNbt());
                if (!icon.isEmpty()) {
                    GlStateManager.pushMatrix();
                    RenderHelper.enableGUIStandardItemLighting();
                    GlStateManager.translate(drawCurX, rowTop + 1, 0);
                    GlStateManager.scale(0.75F, 0.75F, 1.0F);
                    this.itemRender.renderItemAndEffectIntoGUI(icon, 0, 0);
                    RenderHelper.disableStandardItemLighting();
                    GlStateManager.popMatrix();
                    drawCurX += 14;
                }
            }

            // Desenha botoes da direita na primeira pauta da tarefa
            int btnRight = right - 2;
            btnRight -= 11;
            drawMiniButton(btnRight, rowTop + 2, 11, 11, "x", mouseX, mouseY, btnBg, 0xFFC0392B, textCol, new Runnable() {
                @Override
                public void run() {
                    cancelInlineEdit();
                    if (ClipboardViewHelper.removeRow(activePage, row)) {
                        syncChanges();
                    }
                }
            });

            if (hasItem && req > 0) {
                btnRight -= 12;
                boolean auto = entry.isAutoCheck();
                drawMiniButton(
                    btnRight, rowTop + 2, 10, 11, "A", mouseX, mouseY,
                    auto ? accentCol : btnBg,
                    auto ? accentCol : btnHover,
                    auto ? 0xFFFFFFFF : mutedCol,
                    new Runnable() {
                        @Override
                        public void run() {
                            entry.setAutoCheck(!entry.isAutoCheck());
                            syncChanges();
                        }
                    }
                );
            }

            if (canOfferExpand) {
                btnRight -= 12;
                drawMiniButton(
                    btnRight, rowTop + 2, 10, 11, "E", mouseX, mouseY,
                    btnBg, accentCol, accentCol,
                    new Runnable() {
                        @Override
                        public void run() {
                            ExtractedRecipe subRecipe = JeiBridge.findRecipeForSerializedItem(entry.getItemSerializedNbt());
                            if (subRecipe != null) {
                                TaskEntry targetParent = row.isSubtask() ? row.getParent() : entry;
                                String subId = row.isSubtask() ? entry.getId() : null;
                                if (RecipeImportHelper.expandRecipeIntoTask(
                                    targetParent,
                                    subId,
                                    subRecipe,
                                    TaskNoteConfig.general.maxSubtasksPerTask
                                )) {
                                    syncChanges();
                                }
                            }
                        }
                    }
                );
            }

            if (!row.isSubtask()) {
                if (entry.getSubtasks().size() < TaskNoteConfig.general.maxSubtasksPerTask) {
                    btnRight -= 13;
                    drawMiniButton(btnRight, rowTop + 2, 11, 11, "+", mouseX, mouseY, btnBg, accentCol, textCol, new Runnable() {
                        @Override
                        public void run() {
                            cancelInlineEdit();
                            inputMode = InputMode.NEW_SUBTASK;
                            targetParentTaskId = entry.getId();
                            inputField.setText("");
                            inputField.setFocused(true);
                        }
                    });
                }

                if (!entry.getSubtasks().isEmpty() || entry.getRequiredCount() > 0 || entry.getMultiplier() > 1) {
                    btnRight -= 12;
                    drawMiniButton(btnRight, rowTop + 2, 10, 11, "+", mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                        @Override
                        public void run() {
                            entry.setMultiplier(Math.min(999, entry.getMultiplier() + 1));
                            syncChanges();
                        }
                    });

                    String multLabel = entry.getMultiplier() + "x";
                    int multW = this.fontRenderer.getStringWidth(multLabel) + 4;
                    btnRight -= multW;
                    this.fontRenderer.drawString(multLabel, btnRight + 2, rowTop + 4, accentCol);

                    btnRight -= 11;
                    drawMiniButton(btnRight, rowTop + 2, 10, 11, "-", mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                        @Override
                        public void run() {
                            entry.setMultiplier(Math.max(1, entry.getMultiplier() - 1));
                            syncChanges();
                        }
                    });
                }
            }

            if (!countText.isEmpty()) {
                int countW = this.fontRenderer.getStringWidth(countText) + 4;
                btnRight -= countW;
                int countCol = (hasItem && available >= req) ? (dark ? 0xFF2ECC71 : 0xFF27AE60) : mutedCol;
                this.fontRenderer.drawString(countText, btnRight + 2, rowTop + 4, countCol);
            }

            // Renderiza o texto (1 ou 2 linhas alinhadas as pautas) se nao estiver sendo editado inline
            boolean editingThis = this.inlineActive && entry.getId().equals(this.inlineEditingTaskId);
            if (!editingThis) {
                int linesToDraw = Math.min(rowSpanSlots, wrappedLines.size());
                boolean truncated = wrappedLines.size() > linesToDraw;
                for (int l = 0; l < linesToDraw; l++) {
                    String lineStr = wrappedLines.get(l);
                    if (l == linesToDraw - 1 && truncated) {
                        lineStr = this.fontRenderer.trimStringToWidth(lineStr, Math.max(12, availWidth - 8)) + "...";
                    }
                    if (checked) {
                        lineStr = TextFormatting.STRIKETHROUGH + lineStr;
                    }
                    this.fontRenderer.drawString(lineStr, contentX, rowTop + 4 + (l * ROW_HEIGHT), checked ? mutedCol : textCol);
                }

                // Tooltip com o texto completo quando truncado ou multi-linha
                boolean mouseOverText = mouseX >= contentX && mouseX < btnRight && mouseY >= rowTop && mouseY < rowTop + rowPixelHeight;
                if (mouseOverText && (truncated || wrappedLines.size() > 1)) {
                    this.pendingTooltip = this.fontRenderer.listFormattedStringToWidth(entry.getTitle(), 220);
                }

                // Clique sobre o texto edita a tarefa diretamente na linha!
                final int editX = contentX;
                final int editY = rowTop + 2;
                final int editW = Math.max(40, btnRight - contentX - 2);
                this.hitRegions.add(new HitRegion(contentX, rowTop, editW, rowPixelHeight, new Runnable() {
                    @Override
                    public void run() {
                        startInlineEdit(entry.getId(), entry.getTitle(), editX, editY, editW);
                    }
                }));
            }

            usedSlots += rowSpanSlots;
        }

        // Linhas pautadas vazias restantes abaixo das tarefas -> clicaveis para criar nova tarefa direto na linha!
        if (usedSlots < totalSlots) {
            registerBlankLineClicks(left, top, right, bottom, usedSlots, totalSlots);
        }
    }

    private void registerBlankLineClicks(final int left, final int top, final int right, int bottom, int startSlot, int totalSlots) {
        for (int s = startSlot; s < totalSlots; s++) {
            final int lineTop = top + (s * ROW_HEIGHT);
            if (lineTop + ROW_HEIGHT > bottom + 2) {
                break;
            }
            this.hitRegions.add(new HitRegion(left, lineTop, right - left, ROW_HEIGHT, new Runnable() {
                @Override
                public void run() {
                    startInlineEdit("", "", left + 6, lineTop + 2, Math.max(60, right - left - 12));
                }
            }));
        }
    }

    private void startInlineEdit(String taskId, String initialText, int x, int y, int w) {
        commitInlineEditIfNonEmpty();
        if (this.inlineField == null) {
            return;
        }
        if (this.inputField != null) {
            this.inputField.setFocused(false);
        }
        this.inlineActive = true;
        this.inlineEditingTaskId = taskId != null ? taskId : "";
        this.inlineLineX = x;
        this.inlineLineY = y;
        this.inlineLineW = w;
        this.inlineField.setText(initialText != null ? initialText : "");
        this.inlineField.setFocused(true);
        this.inlineField.setCursorPositionEnd();
    }

    private void cancelInlineEdit() {
        this.inlineActive = false;
        this.inlineEditingTaskId = "";
        if (this.inlineField != null) {
            this.inlineField.setFocused(false);
            this.inlineField.setText("");
        }
    }

    private void commitInlineEditIfNonEmpty() {
        if (!this.inlineActive || this.inlineField == null) {
            return;
        }
        String text = ClipboardData.truncateTitle(this.inlineField.getText());
        TaskPage activePage = this.data.getActivePage();
        if (!text.isEmpty() && activePage != null) {
            if (this.inlineEditingTaskId.isEmpty()) {
                TaskEntry created = new TaskEntry(UUID.randomUUID().toString(), text);
                if (activePage.addTask(created, TaskNoteConfig.general.maxTasksPerPage) != null) {
                    syncChanges();
                }
            } else {
                TaskEntry target = findEntryAnywhereInPage(activePage, this.inlineEditingTaskId);
                if (target != null) {
                    target.setTitle(text);
                    syncChanges();
                }
            }
        }
        cancelInlineEdit();
    }

    private TaskEntry findEntryAnywhereInPage(TaskPage page, String id) {
        for (TaskEntry t : page.getTasks()) {
            if (t.getId().equals(id)) {
                return t;
            }
            for (TaskEntry s : t.getSubtasks()) {
                if (s.getId().equals(id)) {
                    return s;
                }
            }
        }
        return null;
    }

    private void pasteClipboardIntoActivePage() {
        TaskPage activePage = this.data.getActivePage();
        if (activePage == null) {
            return;
        }
        String clip = GuiScreen.getClipboardString();
        int added = ClipboardTextFormat.importTextToPage(
            activePage,
            clip,
            TaskNoteConfig.general.maxTasksPerPage,
            TaskNoteConfig.general.maxSubtasksPerTask
        );
        if (added > 0) {
            cancelInlineEdit();
            syncChanges();
            if (this.mc.player != null) {
                this.mc.player.sendStatusMessage(new TextComponentTranslation("msg.tasknote.pasted", Integer.valueOf(added)), true);
            }
        }
    }

    private void exportActivePageToFileAndClipboard() {
        TaskPage activePage = this.data.getActivePage();
        if (activePage == null) {
            return;
        }
        String exported = ClipboardTextFormat.exportPageToText(activePage);
        GuiScreen.setClipboardString(exported);

        String safeName = activePage.getTitle().replaceAll("[^a-zA-Z0-9._-]", "_");
        if (safeName.isEmpty()) {
            safeName = "tasks";
        }
        String fileName = safeName + ".txt";
        try {
            File dir = new File(this.mc.gameDir, "tasknote-exports");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File outFile = new File(dir, fileName);
            Writer writer = new OutputStreamWriter(new FileOutputStream(outFile), StandardCharsets.UTF_8);
            try {
                writer.write(exported);
            } finally {
                writer.close();
            }
            if (this.mc.player != null) {
                this.mc.player.sendStatusMessage(new TextComponentTranslation("msg.tasknote.exported", fileName), true);
            }
        } catch (IOException e) {
            if (this.mc.player != null) {
                this.mc.player.sendStatusMessage(new TextComponentTranslation("msg.tasknote.copied"), true);
            }
        }
    }

    private void drawInputBar(int left, int top, int right, int mouseX, int mouseY, int btnBg, int btnHover, int textCol, int mutedCol, int accentCol) {
        if (this.inputField == null) {
            return;
        }

        boolean hasCancel = (this.inputMode != InputMode.NEW_TASK);
        String submitLabel;
        if (this.inputMode == InputMode.RENAME_PAGE) {
            submitLabel = I18n.format("gui.tasknote.save");
        } else if (this.inputMode == InputMode.NEW_SUBTASK) {
            submitLabel = I18n.format("gui.tasknote.add_subtask");
        } else {
            submitLabel = I18n.format("gui.tasknote.add_task");
        }

        int cancelW = hasCancel ? 14 : 0;
        int submitW = Math.max(36, this.fontRenderer.getStringWidth(submitLabel) + 8);
        int fieldW = (right - left) - submitW - cancelW - (hasCancel ? 6 : 4);

        this.inputField.x = left;
        this.inputField.y = top + 1;
        this.inputField.width = fieldW;
        this.inputField.height = 14;
        this.inputField.drawTextBox();

        if (this.inputField.getText().isEmpty() && (!this.inputField.isFocused() || this.inputMode != InputMode.NEW_TASK)) {
            String placeholder = getPlaceholderText();
            this.fontRenderer.drawString(
                this.fontRenderer.trimStringToWidth(placeholder, fieldW - 10),
                left + 5,
                top + 4,
                mutedCol
            );
        }

        int btnX = left + fieldW + 3;
        drawMiniButton(btnX, top + 1, submitW, 14, submitLabel, mouseX, mouseY, accentCol, ClipboardPalette.getAccentLight(this.data.getAccentColorIndex()), 0xFFFFFFFF, new Runnable() {
            @Override
            public void run() {
                submitInput();
            }
        });

        if (hasCancel) {
            drawMiniButton(btnX + submitW + 2, top + 1, 14, 14, "x", mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                @Override
                public void run() {
                    resetInputMode();
                }
            });
        }
    }

    private String getPlaceholderText() {
        if (this.inputMode == InputMode.RENAME_PAGE) {
            return I18n.format("gui.tasknote.placeholder_rename");
        }
        if (this.inputMode == InputMode.NEW_SUBTASK) {
            TaskEntry parent = findActiveParentTask(this.targetParentTaskId);
            String pTitle = parent != null ? parent.getTitle() : "";
            return I18n.format("gui.tasknote.placeholder_subtask", pTitle);
        }
        return I18n.format("gui.tasknote.placeholder_task");
    }

    private void resetInputMode() {
        this.inputMode = InputMode.NEW_TASK;
        this.targetParentTaskId = "";
        if (this.inputField != null) {
            this.inputField.setText("");
        }
    }

    private TaskEntry findActiveParentTask(String taskId) {
        TaskPage active = this.data.getActivePage();
        if (active == null || taskId == null) {
            return null;
        }
        for (TaskEntry t : active.getTasks()) {
            if (t.getId().equals(taskId)) {
                return t;
            }
        }
        return null;
    }

    private void submitInput() {
        if (this.inputField == null) {
            return;
        }
        String text = ClipboardData.truncateTitle(this.inputField.getText());
        if (text.isEmpty()) {
            return;
        }
        TaskPage activePage = this.data.getActivePage();
        if (activePage == null) {
            return;
        }

        if (this.inputMode == InputMode.RENAME_PAGE) {
            activePage.setTitle(text);
            resetInputMode();
            syncChanges();
        } else if (this.inputMode == InputMode.NEW_SUBTASK) {
            TaskEntry parent = findActiveParentTask(this.targetParentTaskId);
            if (parent != null) {
                TaskEntry sub = new TaskEntry(UUID.randomUUID().toString(), text);
                if (parent.addSubtask(sub, TaskNoteConfig.general.maxSubtasksPerTask) != null) {
                    parent.setExpanded(true);
                    this.inputField.setText("");
                    syncChanges();
                }
            } else {
                resetInputMode();
            }
        } else {
            TaskEntry entry = new TaskEntry(UUID.randomUUID().toString(), text);
            if (activePage.addTask(entry, TaskNoteConfig.general.maxTasksPerPage) != null) {
                this.inputField.setText("");
                syncChanges();
            }
        }
    }

    private int drawMiniButton(int x, int y, int w, int h, String label, int mouseX, int mouseY, int bg, int hoverBg, int textCol, Runnable action) {
        boolean hovered = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        drawRect(x, y, x + w, y + h, hovered ? hoverBg : bg);
        int tw = this.fontRenderer.getStringWidth(label);
        int tx = x + Math.max(1, (w - tw) / 2);
        int ty = y + Math.max(1, (h - 8) / 2);
        this.fontRenderer.drawString(label, tx, ty, hovered && hoverBg == 0xFFC0392B ? 0xFFFFFFFF : textCol);
        if (action != null) {
            this.hitRegions.add(new HitRegion(x, y, w, h, action));
        }
        return w;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);

        if (mouseButton == 0) {
            int rightEdge = this.guiLeft + this.boardWidth;
            int bottomEdge = this.guiTop + this.boardHeight;

            // 1. Verifica clique na caneta lateral (scrollbar)
            if (mouseX >= this.penHitX - 3 && mouseX <= this.penHitX + 11
                && mouseY >= this.penTrackTop - 4 && mouseY <= this.penTrackBottom + 8) {
                this.draggingPen = true;
                updateScrollFromPenMouseY(mouseY);
                return;
            }

            // 2. Verifica alca de redimensionamento da prancheta (canto inferior direito ou borda direita)
            if (mouseX >= rightEdge - 10 && mouseX <= rightEdge + 3
                && mouseY >= bottomEdge - 10 && mouseY <= bottomEdge + 3) {
                this.resizeDrag = ResizeDrag.WIDTH_AND_HEIGHT;
                this.resizeStartMouseX = mouseX;
                this.resizeStartMouseY = mouseY;
                this.resizeStartW = this.boardWidth;
                this.resizeStartH = this.boardHeight;
                return;
            }
            if (mouseX >= rightEdge - 5 && mouseX <= rightEdge + 3
                && mouseY >= this.guiTop + 16 && mouseY < bottomEdge - 10) {
                this.resizeDrag = ResizeDrag.WIDTH_ONLY;
                this.resizeStartMouseX = mouseX;
                this.resizeStartW = this.boardWidth;
                return;
            }
        }

        // Se o campo inline estiver ativo e clicou dentro dele, processa cursor normalmente
        if (this.inlineActive && this.inlineField != null) {
            boolean insideInline = mouseX >= this.inlineLineX - 2 && mouseX <= this.inlineLineX + this.inlineLineW
                && mouseY >= this.inlineLineY - 1 && mouseY <= this.inlineLineY + 13;
            if (insideInline) {
                this.inlineField.mouseClicked(mouseX, mouseY, mouseButton);
                return;
            } else {
                commitInlineEditIfNonEmpty();
            }
        }

        if (this.inputField != null) {
            this.inputField.mouseClicked(mouseX, mouseY, mouseButton);
        }

        if (mouseButton == 0) {
            List<HitRegion> snapshot = new ArrayList<HitRegion>(this.hitRegions);
            for (HitRegion region : snapshot) {
                if (region.contains(mouseX, mouseY)) {
                    region.action.run();
                    break;
                }
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
        if (clickedMouseButton != 0) {
            return;
        }
        if (this.draggingPen) {
            updateScrollFromPenMouseY(mouseY);
            return;
        }
        if (this.resizeDrag != ResizeDrag.NONE) {
            // Multiplicado por 2 pois a GUI e centralizada na tela (cresce simetricamente a partir do centro)
            int dx = (mouseX - this.resizeStartMouseX) * 2;
            int maxAllowedW = Math.max(MIN_BOARD_WIDTH, Math.min(MAX_BOARD_WIDTH, this.width - 28));
            TaskNoteConfig.appearance.boardWidth = Math.max(MIN_BOARD_WIDTH, Math.min(maxAllowedW, this.resizeStartW + dx));

            if (this.resizeDrag == ResizeDrag.WIDTH_AND_HEIGHT) {
                int dy = (mouseY - this.resizeStartMouseY) * 2;
                int maxAllowedH = Math.max(MIN_BOARD_HEIGHT, Math.min(MAX_BOARD_HEIGHT, this.height - 20));
                TaskNoteConfig.appearance.boardHeight = Math.max(MIN_BOARD_HEIGHT, Math.min(maxAllowedH, this.resizeStartH + dy));
            }
            cancelInlineEdit();
            recalculateBounds();
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        if (this.draggingPen) {
            this.draggingPen = false;
        }
        if (this.resizeDrag != ResizeDrag.NONE) {
            this.resizeDrag = ResizeDrag.NONE;
            ConfigManager.sync(TaskNoteMod.MOD_ID, Config.Type.INSTANCE);
        }
    }

    private void updateScrollFromPenMouseY(int mouseY) {
        if (this.lastMaxScroll <= 0) {
            this.scrollOffset = 0;
            return;
        }
        int trackH = this.penTrackBottom - this.penTrackTop;
        int travel = Math.max(1, trackH - PEN_HEIGHT);
        int relY = mouseY - this.penTrackTop - (PEN_HEIGHT / 2);
        double ratio = Math.max(0.0, Math.min(1.0, (double) relY / (double) travel));
        this.scrollOffset = (int) Math.round(ratio * this.lastMaxScroll);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            if (wheel > 0) {
                this.scrollOffset = Math.max(0, this.scrollOffset - 1);
            } else {
                this.scrollOffset = Math.min(this.lastMaxScroll, this.scrollOffset + 1);
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        // Atalho Ctrl+V: importa multiplas linhas direto como tarefas/subtarefas!
        if (GuiScreen.isKeyComboCtrlV(keyCode)) {
            String clip = GuiScreen.getClipboardString();
            boolean hasMultipleLines = clip != null && (clip.indexOf('\n') >= 0 || clip.indexOf('\r') >= 0);
            if (hasMultipleLines || !isInputFocused()) {
                pasteClipboardIntoActivePage();
                return;
            }
        }

        // Atalho Ctrl+C quando nenhum campo de texto esta focado: copia a pagina atual formatada
        if (GuiScreen.isKeyComboCtrlC(keyCode) && !isInputFocused()) {
            TaskPage activePage = this.data.getActivePage();
            if (activePage != null) {
                GuiScreen.setClipboardString(ClipboardTextFormat.exportPageToText(activePage));
                if (this.mc.player != null) {
                    this.mc.player.sendStatusMessage(new TextComponentTranslation("msg.tasknote.copied"), true);
                }
            }
            return;
        }

        if (this.inlineActive && this.inlineField != null) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                cancelInlineEdit();
                return;
            }
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                boolean wasCreatingNew = this.inlineEditingTaskId.isEmpty();
                int nextY = this.inlineLineY + ROW_HEIGHT;
                int curX = this.inlineLineX;
                int curW = this.inlineLineW;
                commitInlineEditIfNonEmpty();
                // Fluxo continuo de caderno: apos dar Enter numa linha nova, ja abre a proxima linha abaixo se couber!
                int listBottom = (this.guiTop + this.boardHeight - 10) - 24;
                if (wasCreatingNew && nextY + 12 <= listBottom) {
                    startInlineEdit("", "", curX, nextY, curW);
                }
                return;
            }
            if (this.inlineField.textboxKeyTyped(typedChar, keyCode)) {
                return;
            }
        }

        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (this.inputMode != InputMode.NEW_TASK) {
                resetInputMode();
                return;
            }
            this.mc.displayGuiScreen(null);
            return;
        }
        if ((keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER)
            && this.inputField != null && this.inputField.isFocused()) {
            submitInput();
            return;
        }
        if (this.inputField != null && this.inputField.textboxKeyTyped(typedChar, keyCode)) {
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }
}
