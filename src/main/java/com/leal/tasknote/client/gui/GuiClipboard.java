package com.leal.tasknote.client.gui;

import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;
import com.leal.tasknote.common.data.ClipboardNbt;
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
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@SideOnly(Side.CLIENT)
public class GuiClipboard extends GuiScreen {

    private static final int BOARD_WIDTH = 260;
    private static final int BOARD_HEIGHT = 216;
    private static final int ROW_HEIGHT = 16;

    private enum InputMode {
        NEW_TASK,
        NEW_SUBTASK,
        RENAME_PAGE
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
    private int guiLeft;
    private int guiTop;
    private int scrollOffset = 0;
    private int tabScrollOffset = 0;

    private GuiTextField inputField;
    private InputMode inputMode = InputMode.NEW_TASK;
    private String targetParentTaskId = "";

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
        this.guiLeft = (this.width - BOARD_WIDTH) / 2;
        this.guiTop = (this.height - BOARD_HEIGHT) / 2;

        String prevText = (this.inputField != null) ? this.inputField.getText() : "";
        boolean wasFocused = (this.inputField != null) && this.inputField.isFocused();
        this.inputField = new GuiTextField(0, this.fontRenderer, this.guiLeft + 16, this.guiTop + BOARD_HEIGHT - 28, 172, 14);
        this.inputField.setMaxStringLength(ClipboardData.MAX_TITLE_LENGTH);
        this.inputField.setEnableBackgroundDrawing(true);
        this.inputField.setFocused(wasFocused);
        this.inputField.setText(prevText);
    }

    public int getGuiLeft() {
        return this.guiLeft;
    }

    public int getGuiTop() {
        return this.guiTop;
    }

    public int getBoardWidthWithPen() {
        return BOARD_WIDTH + 14;
    }

    public int getBoardHeight() {
        return BOARD_HEIGHT;
    }

    public ClipboardLocation getClipboardLocation() {
        return this.location;
    }

    public boolean isInputFocused() {
        return this.inputField != null && this.inputField.isFocused();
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

        boolean dark = TaskNoteConfig.appearance.guiTheme == TaskNoteConfig.GuiTheme.DARK;
        int paperBg = dark ? 0xFF1C2026 : 0xFFF7F4EB;
        int lineCol = dark ? 0xFF272D36 : 0xFFE5DFCE;
        int textCol = dark ? 0xFFE6E9EF : 0xFF22252A;
        int mutedCol = dark ? 0xFF7A8290 : 0xFF848075;
        int btnBg = dark ? 0xFF2B313B : 0xFFE6E0CF;
        int btnHover = dark ? 0xFF394250 : 0xFFD6CEB8;
        int accentBlue = 0xFF2185D0;
        int accentBlueLight = 0xFF54A8E8;

        // 1. Moldura da prancheta (cinza escuro/metalico alinhado a textura)
        drawRect(guiLeft - 2, guiTop - 2, guiLeft + BOARD_WIDTH + 2, guiTop + BOARD_HEIGHT + 2, 0xFF181A1D);
        drawRect(guiLeft, guiTop, guiLeft + BOARD_WIDTH, guiTop + BOARD_HEIGHT, 0xFF343940);
        drawRect(guiLeft + 2, guiTop + 2, guiLeft + BOARD_WIDTH - 2, guiTop + 4, 0xFF4C535E);

        // 2. Clipe azul central no topo
        int clipW = 68;
        int clipLeft = guiLeft + (BOARD_WIDTH - clipW) / 2;
        drawRect(clipLeft - 2, guiTop - 5, clipLeft + clipW + 2, guiTop + 13, 0xFF14181C);
        drawRect(clipLeft, guiTop - 3, clipLeft + clipW, guiTop + 11, 0xFF165C96);
        drawRect(clipLeft + 2, guiTop - 2, clipLeft + clipW - 2, guiTop + 9, accentBlue);
        drawRect(clipLeft + 4, guiTop - 1, clipLeft + clipW - 4, guiTop + 2, accentBlueLight);

        // 3. Caneta decorativa na lateral direita (referencia a textura do item)
        int penX = guiLeft + BOARD_WIDTH + 4;
        int penTop = guiTop + 34;
        int penBottom = guiTop + BOARD_HEIGHT - 28;
        drawRect(penX - 1, penTop - 4, penX + 7, penBottom + 8, 0xFF181A1D);
        drawRect(penX, penTop, penX + 6, penBottom, 0xFF1E78C6);
        drawRect(penX + 1, penTop, penX + 3, penBottom, accentBlueLight);
        drawRect(penX, penTop - 3, penX + 6, penTop, 0xFFE8C15A);
        drawRect(penX, penTop + 28, penX + 6, penTop + 31, 0xFFE8C15A);
        drawRect(penX + 6, penTop + 10, penX + 9, penTop + 34, 0xFFE8C15A); // clipe da caneta
        drawRect(penX + 1, penBottom, penX + 5, penBottom + 5, 0xFFE0B070);
        drawRect(penX + 2, penBottom + 5, penX + 4, penBottom + 7, 0xFF222222);

        // 4. Folha de papel interna + linhas pautadas
        int paperLeft = guiLeft + 10;
        int paperTop = guiTop + 15;
        int paperRight = guiLeft + BOARD_WIDTH - 10;
        int paperBottom = guiTop + BOARD_HEIGHT - 10;
        drawRect(paperLeft, paperTop, paperRight, paperBottom, paperBg);

        int listTop = paperTop + 38;
        int listBottom = paperBottom - 24;
        for (int ly = listTop + ROW_HEIGHT; ly <= listBottom; ly += ROW_HEIGHT) {
            drawRect(paperLeft + 4, ly - 1, paperRight - 4, ly, lineCol);
        }

        // 5. Abas de paginas
        drawPageTabs(paperLeft + 4, paperTop + 4, paperRight - 4, mouseX, mouseY, btnBg, btnHover, textCol, accentBlue);

        // 6. Barra de acoes da pagina
        drawToolbar(paperLeft + 4, paperTop + 21, paperRight - 4, mouseX, mouseY, btnBg, btnHover, textCol, accentBlue);

        // 7. Lista de tarefas e subtarefas
        drawTaskList(paperLeft + 4, listTop, paperRight - 4, listBottom, mouseX, mouseY, textCol, mutedCol, btnBg, btnHover, accentBlue, dark);

        // 8. Barra inferior de adicao/edicao
        drawInputBar(paperLeft + 4, paperBottom - 20, paperRight - 4, mouseX, mouseY, btnBg, btnHover, textCol, mutedCol, accentBlue);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawPageTabs(int left, int top, int right, int mouseX, int mouseY, int btnBg, int btnHover, int textCol, int accentBlue) {
        final List<TaskPage> pages = this.data.getPages();
        final TaskPage activePage = this.data.getActivePage();
        if (this.tabScrollOffset >= pages.size()) {
            this.tabScrollOffset = Math.max(0, pages.size() - 1);
        }

        int curX = left;
        int maxTabsRight = right - 48; // espaco para [<][>][+][Ren][x]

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
            String label = this.fontRenderer.trimStringToWidth(page.getTitle(), 52);
            int tabW = Math.max(24, this.fontRenderer.getStringWidth(label) + 8);
            if (curX + tabW > maxTabsRight && i > this.tabScrollOffset) {
                break;
            }
            int bg = isActive ? accentBlue : btnBg;
            int hover = isActive ? accentBlue : btnHover;
            int fg = isActive ? 0xFFFFFFFF : textCol;
            drawMiniButton(curX, top, tabW, 13, label, mouseX, mouseY, bg, hover, fg, new Runnable() {
                @Override
                public void run() {
                    data.setActivePageId(page.getId());
                    scrollOffset = 0;
                    resetInputMode();
                    syncChanges();
                }
            });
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

        // Botoes de renomear e excluir pagina ativa no canto direito das abas
        int rightX = right;
        if (pages.size() > 1 && activePage != null) {
            rightX -= 13;
            drawMiniButton(rightX, top, 13, 13, "x", mouseX, mouseY, btnBg, 0xFFC0392B, textCol, new Runnable() {
                @Override
                public void run() {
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
            String renLabel = "R";
            rightX -= 13;
            drawMiniButton(rightX, top, 13, 13, renLabel, mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                @Override
                public void run() {
                    inputMode = InputMode.RENAME_PAGE;
                    inputField.setText(activePage.getTitle());
                    inputField.setFocused(true);
                }
            });
        }
    }

    private void drawToolbar(int left, int top, int right, int mouseX, int mouseY, int btnBg, int btnHover, int textCol, int accentBlue) {
        final TaskPage activePage = this.data.getActivePage();
        boolean pinned = ClipboardViewHelper.isActivePagePinned(this.data);
        String pinText = I18n.format(pinned ? "gui.tasknote.pinned" : "gui.tasknote.pin");
        int pinW = this.fontRenderer.getStringWidth(pinText) + 8;

        int curX = left;
        curX += drawMiniButton(
            curX, top, pinW, 13, pinText, mouseX, mouseY,
            pinned ? accentBlue : btnBg,
            pinned ? accentBlue : btnHover,
            pinned ? 0xFFFFFFFF : textCol,
            new Runnable() {
                @Override
                public void run() {
                    ClipboardViewHelper.togglePinActivePage(data);
                    syncChanges();
                }
            }
        ) + 3;

        String filterText = I18n.format(this.data.isShowCompleted() ? "gui.tasknote.hide_done" : "gui.tasknote.show_done");
        int filterW = this.fontRenderer.getStringWidth(filterText) + 8;
        curX += drawMiniButton(curX, top, filterW, 13, filterText, mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
            @Override
            public void run() {
                data.setShowCompleted(!data.isShowCompleted());
                scrollOffset = 0;
                syncChanges();
            }
        }) + 3;

        if (activePage != null) {
            String clearText = I18n.format("gui.tasknote.clear_done");
            int clearW = this.fontRenderer.getStringWidth(clearText) + 8;
            curX += drawMiniButton(curX, top, clearW, 13, clearText, mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                @Override
                public void run() {
                    if (activePage.clearCompleted() > 0) {
                        scrollOffset = 0;
                        syncChanges();
                    }
                }
            }) + 3;
        }

        String hudEditText = I18n.format("gui.tasknote.edit_hud");
        int hudEditW = this.fontRenderer.getStringWidth(hudEditText) + 8;
        int hudBtnX = Math.max(curX, right - hudEditW);
        drawMiniButton(hudBtnX, top, hudEditW, 13, hudEditText, mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
            @Override
            public void run() {
                mc.displayGuiScreen(new GuiHudEditor(GuiClipboard.this, data));
            }
        });
    }

    private void drawTaskList(int left, int top, int right, int bottom, int mouseX, int mouseY, int textCol, int mutedCol, int btnBg, int btnHover, int accentBlue, boolean dark) {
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
        if (rows.isEmpty()) {
            String emptyMsg = this.fontRenderer.trimStringToWidth(I18n.format("gui.tasknote.empty"), right - left - 8);
            this.fontRenderer.drawString(emptyMsg, left + 4, top + 6, mutedCol);
            return;
        }

        int maxVisible = Math.max(1, (bottom - top) / ROW_HEIGHT);
        int maxScroll = Math.max(0, rows.size() - maxVisible);
        if (this.scrollOffset > maxScroll) {
            this.scrollOffset = maxScroll;
        }
        if (this.scrollOffset < 0) {
            this.scrollOffset = 0;
        }

        int listRight = (rows.size() > maxVisible) ? (right - 6) : right;

        for (int i = 0; i < maxVisible && (this.scrollOffset + i) < rows.size(); i++) {
            final VisibleRow row = rows.get(this.scrollOffset + i);
            final TaskEntry entry = row.getEntry();
            final int req = row.getEffectiveRequiredCount();
            final boolean hasItem = !entry.getItemSerializedNbt().isEmpty();
            final int available = hasItem ? invSnapshot.countMatching(entry.getItemSerializedNbt()) : 0;
            final boolean checked = row.isEffectivelyChecked(available);

            int rowTop = top + (i * ROW_HEIGHT);
            int indentX = left + 2 + (row.getDepth() * 12);

            if (mouseX >= left && mouseX < listRight && mouseY >= rowTop && mouseY < rowTop + ROW_HEIGHT) {
                drawRect(left, rowTop, listRight, rowTop + ROW_HEIGHT - 1, dark ? 0x2254A8E8 : 0x1A2185D0);
            }

            // Checkbox (10x10)
            int cbX = indentX;
            int cbY = rowTop + 3;
            int cbBorder = checked ? 0xFF27AE60 : accentBlue;
            drawRect(cbX, cbY, cbX + 10, cbY + 10, cbBorder);
            drawRect(cbX + 1, cbY + 1, cbX + 9, cbY + 9, checked ? 0xFF2ECC71 : (dark ? 0xFF1C2026 : 0xFFFFFFFF));
            if (checked) {
                this.fontRenderer.drawString("x", cbX + 2, cbY + 1, 0xFFFFFFFF);
            }
            this.hitRegions.add(new HitRegion(cbX, cbY, 10, 10, new Runnable() {
                @Override
                public void run() {
                    if (entry.isAutoCheck()) {
                        entry.setAutoCheck(false);
                    }
                    entry.setChecked(!checked);
                    syncChanges();
                }
            }));

            int contentX = cbX + 13;

            // Seta de expandir/recolher subtarefas
            if (!row.isSubtask() && !entry.getSubtasks().isEmpty()) {
                String arrow = entry.isExpanded() ? "v" : ">";
                drawMiniButton(contentX, rowTop + 2, 10, 11, arrow, mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                    @Override
                    public void run() {
                        entry.setExpanded(!entry.isExpanded());
                        syncChanges();
                    }
                });
                contentX += 12;
            }

            // Icone do item (se houver)
            if (hasItem) {
                ItemStack icon = ClipboardNbt.deserializeItem(entry.getItemSerializedNbt());
                if (!icon.isEmpty()) {
                    GlStateManager.pushMatrix();
                    RenderHelper.enableGUIStandardItemLighting();
                    GlStateManager.translate(contentX, rowTop + 1, 0);
                    GlStateManager.scale(0.75F, 0.75F, 1.0F);
                    this.itemRender.renderItemAndEffectIntoGUI(icon, 0, 0);
                    RenderHelper.disableStandardItemLighting();
                    GlStateManager.popMatrix();
                    contentX += 14;
                }
            }

            // Botoes da direita (remover, auto-check, +sub, multiplicador)
            int actionRight = listRight - 2;

            // Botao Remover [x]
            actionRight -= 11;
            drawMiniButton(actionRight, rowTop + 2, 11, 11, "x", mouseX, mouseY, btnBg, 0xFFC0392B, textCol, new Runnable() {
                @Override
                public void run() {
                    if (ClipboardViewHelper.removeRow(activePage, row)) {
                        syncChanges();
                    }
                }
            });

            // Toggle AutoCheck [A] quando a linha rastreia um item com meta de quantidade
            if (hasItem && req > 0) {
                actionRight -= 12;
                boolean auto = entry.isAutoCheck();
                drawMiniButton(
                    actionRight, rowTop + 2, 10, 11, "A", mouseX, mouseY,
                    auto ? accentBlue : btnBg,
                    auto ? accentBlue : btnHover,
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

            // Botao Expandir Sub-receita via JEI [E] (subtarefas com item, ou tarefa pai com item sem subtarefas)
            boolean canOfferExpand = hasItem
                && (row.isSubtask() || entry.getSubtasks().isEmpty())
                && JeiBridge.isJeiActive()
                && JeiBridge.hasRecipeForSerializedItem(entry.getItemSerializedNbt());
            if (canOfferExpand) {
                actionRight -= 12;
                drawMiniButton(
                    actionRight, rowTop + 2, 10, 11, "E", mouseX, mouseY,
                    btnBg, accentBlue, accentBlue,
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

            // Para tarefas pai: botao [+sub] e controles de multiplicador
            if (!row.isSubtask()) {
                if (entry.getSubtasks().size() < TaskNoteConfig.general.maxSubtasksPerTask) {
                    actionRight -= 13;
                    drawMiniButton(actionRight, rowTop + 2, 11, 11, "+", mouseX, mouseY, btnBg, accentBlue, textCol, new Runnable() {
                        @Override
                        public void run() {
                            inputMode = InputMode.NEW_SUBTASK;
                            targetParentTaskId = entry.getId();
                            inputField.setText("");
                            inputField.setFocused(true);
                        }
                    });
                }

                if (!entry.getSubtasks().isEmpty() || entry.getRequiredCount() > 0 || entry.getMultiplier() > 1) {
                    actionRight -= 12;
                    drawMiniButton(actionRight, rowTop + 2, 10, 11, "+", mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                        @Override
                        public void run() {
                            entry.setMultiplier(Math.min(999, entry.getMultiplier() + 1));
                            syncChanges();
                        }
                    });

                    String multLabel = entry.getMultiplier() + "x";
                    int multW = this.fontRenderer.getStringWidth(multLabel) + 4;
                    actionRight -= multW;
                    this.fontRenderer.drawString(multLabel, actionRight + 2, rowTop + 4, accentBlue);

                    actionRight -= 11;
                    drawMiniButton(actionRight, rowTop + 2, 10, 11, "-", mouseX, mouseY, btnBg, btnHover, textCol, new Runnable() {
                        @Override
                        public void run() {
                            entry.setMultiplier(Math.max(1, entry.getMultiplier() - 1));
                            syncChanges();
                        }
                    });
                }
            }

            // Contador em tempo real (atual/necessario) alinhado a direita antes dos botoes
            if (hasItem && req > 0) {
                String countText = available + "/" + req;
                int countW = this.fontRenderer.getStringWidth(countText) + 4;
                actionRight -= countW;
                int countCol = (available >= req) ? (dark ? 0xFF2ECC71 : 0xFF27AE60) : mutedCol;
                this.fontRenderer.drawString(countText, actionRight + 2, rowTop + 4, countCol);
            } else if (req > 0) {
                String countText = "(" + req + ")";
                int countW = this.fontRenderer.getStringWidth(countText) + 4;
                actionRight -= countW;
                this.fontRenderer.drawString(countText, actionRight + 2, rowTop + 4, mutedCol);
            }

            // Titulo
            String displayTitle = checked ? (TextFormatting.STRIKETHROUGH + entry.getTitle()) : entry.getTitle();
            int availWidth = Math.max(20, actionRight - contentX - 4);
            String trimmed = this.fontRenderer.trimStringToWidth(displayTitle, availWidth);
            this.fontRenderer.drawString(trimmed, contentX, rowTop + 4, checked ? mutedCol : textCol);
        }

        // Barra de rolagem lateral
        if (rows.size() > maxVisible) {
            int trackX = right - 4;
            drawRect(trackX, top, right - 1, bottom, dark ? 0xFF272D36 : 0xFFE0DAC8);
            int trackH = bottom - top;
            int thumbH = Math.max(12, (trackH * maxVisible) / rows.size());
            int thumbY = top + ((trackH - thumbH) * this.scrollOffset) / Math.max(1, maxScroll);
            drawRect(trackX, thumbY, right - 1, thumbY + thumbH, accentBlue);
        }
    }

    private void drawInputBar(int left, int top, int right, int mouseX, int mouseY, int btnBg, int btnHover, int textCol, int mutedCol, int accentBlue) {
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

        // Placeholder sutil quando o campo esta vazio
        if (this.inputField.getText().isEmpty() && !this.inputField.isFocused()) {
            String placeholder = getPlaceholderText();
            this.fontRenderer.drawString(
                this.fontRenderer.trimStringToWidth(placeholder, fieldW - 8),
                left + 4,
                top + 4,
                mutedCol
            );
        } else if (this.inputField.getText().isEmpty() && this.inputMode != InputMode.NEW_TASK) {
            String placeholder = getPlaceholderText();
            this.fontRenderer.drawString(
                this.fontRenderer.trimStringToWidth(placeholder, fieldW - 12),
                left + 6,
                top + 4,
                mutedCol
            );
        }

        int btnX = left + fieldW + 3;
        drawMiniButton(btnX, top + 1, submitW, 14, submitLabel, mouseX, mouseY, accentBlue, 0xFF2997EB, 0xFFFFFFFF, new Runnable() {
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
                List<VisibleRow> rows = ClipboardViewHelper.buildVisibleRows(activePage, this.data.isShowCompleted());
                int maxVisible = Math.max(1, ((BOARD_HEIGHT - 25) - 62) / ROW_HEIGHT);
                this.scrollOffset = Math.max(0, rows.size() - maxVisible);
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
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            if (wheel > 0) {
                this.scrollOffset = Math.max(0, this.scrollOffset - 1);
            } else {
                this.scrollOffset = this.scrollOffset + 1;
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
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
