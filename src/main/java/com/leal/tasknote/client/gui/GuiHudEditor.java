package com.leal.tasknote.client.gui;

import com.leal.tasknote.TaskNoteMod;
import com.leal.tasknote.client.hud.HudClipboardOverlay;
import com.leal.tasknote.common.data.ClipboardData;
import com.leal.tasknote.common.data.ClipboardData.TaskEntry;
import com.leal.tasknote.common.data.ClipboardData.TaskPage;
import com.leal.tasknote.common.util.InventoryCounter;
import com.leal.tasknote.config.TaskNoteConfig;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;

@SideOnly(Side.CLIENT)
public class GuiHudEditor extends GuiScreen {

    private static final int BTN_SCALE_DOWN = 1;
    private static final int BTN_SCALE_RESET = 2;
    private static final int BTN_SCALE_UP = 3;
    private static final int BTN_TOGGLE_DONE = 4;
    private static final int BTN_DONE = 5;
    private static final int BTN_WIDTH_DOWN = 6;
    private static final int BTN_WIDTH_LABEL = 7;
    private static final int BTN_WIDTH_UP = 8;
    private static final int BTN_ROWS_DOWN = 9;
    private static final int BTN_ROWS_LABEL = 10;
    private static final int BTN_ROWS_UP = 11;

    private enum DragMode {
        NONE,
        MOVE,
        RESIZE_W,
        RESIZE_H,
        RESIZE_WH
    }

    private final GuiScreen parentScreen;
    private final TaskPage previewPage;
    private final int accentIndex;
    private final int textColorIndex;

    private DragMode dragMode = DragMode.NONE;
    private int dragStartMouseX = 0;
    private int dragStartMouseY = 0;
    private int dragStartX = 0;
    private int dragStartY = 0;
    private int dragStartWidth = 170;
    private int dragStartRows = 8;
    private int lastCardLocalHeight = 60;

    private GuiButton btnScaleReset;
    private GuiButton btnToggleDone;
    private GuiButton btnWidthLabel;
    private GuiButton btnRowsLabel;

    public GuiHudEditor(GuiScreen parentScreen, ClipboardData data) {
        this.parentScreen = parentScreen;
        this.accentIndex = data != null ? data.getAccentColorIndex() : 0;
        this.textColorIndex = data != null ? data.getTextColorIndex() : 0;

        TaskPage candidate = null;
        if (data != null) {
            candidate = data.findPage(data.getPinnedPageId());
            if (candidate == null) {
                candidate = data.getActivePage();
            }
        }
        if (candidate == null || candidate.getTasks().isEmpty()) {
            TaskPage sample = new TaskPage("preview", "Preview");
            TaskEntry t1 = new TaskEntry("p1", "Example Task 1");
            TaskEntry t2 = new TaskEntry("p2", "Example Task 2");
            t2.setChecked(true);
            sample.addTask(t1, 10);
            sample.addTask(t2, 10);
            this.previewPage = sample;
        } else {
            this.previewPage = candidate;
        }
    }

    @Override
    public void initGui() {
        super.initGui();
        this.buttonList.clear();
        int centerX = this.width / 2;
        int bottomY = this.height - 26;

        // Linha 1 de controles: Largura Horizontal (W) e Linhas Verticais (H)
        int row1Y = bottomY - 44;
        this.buttonList.add(new GuiButton(BTN_WIDTH_DOWN, centerX - 135, row1Y, 22, 18, "W-"));
        this.btnWidthLabel = new GuiButton(BTN_WIDTH_LABEL, centerX - 111, row1Y, 84, 18, formatWidthLabel());
        this.buttonList.add(this.btnWidthLabel);
        this.buttonList.add(new GuiButton(BTN_WIDTH_UP, centerX - 25, row1Y, 22, 18, "W+"));

        this.buttonList.add(new GuiButton(BTN_ROWS_DOWN, centerX + 5, row1Y, 22, 18, "H-"));
        this.btnRowsLabel = new GuiButton(BTN_ROWS_LABEL, centerX + 29, row1Y, 82, 18, formatRowsLabel());
        this.buttonList.add(this.btnRowsLabel);
        this.buttonList.add(new GuiButton(BTN_ROWS_UP, centerX + 113, row1Y, 22, 18, "H+"));

        // Linha 2 de controles: Escala e Mostrar Concluidas
        int row2Y = bottomY - 22;
        this.buttonList.add(new GuiButton(BTN_SCALE_DOWN, centerX - 135, row2Y, 22, 18, "-"));
        this.btnScaleReset = new GuiButton(BTN_SCALE_RESET, centerX - 111, row2Y, 84, 18, formatScaleLabel());
        this.buttonList.add(this.btnScaleReset);
        this.buttonList.add(new GuiButton(BTN_SCALE_UP, centerX - 25, row2Y, 22, 18, "+"));

        this.btnToggleDone = new GuiButton(BTN_TOGGLE_DONE, centerX + 5, row2Y, 130, 18, formatShowDoneLabel());
        this.buttonList.add(this.btnToggleDone);

        this.buttonList.add(new GuiButton(BTN_DONE, centerX - 50, bottomY, 100, 18, I18n.format("gui.tasknote.save")));
    }

    private void refreshButtonLabels() {
        if (this.btnScaleReset != null) {
            this.btnScaleReset.displayString = formatScaleLabel();
        }
        if (this.btnWidthLabel != null) {
            this.btnWidthLabel.displayString = formatWidthLabel();
        }
        if (this.btnRowsLabel != null) {
            this.btnRowsLabel.displayString = formatRowsLabel();
        }
        if (this.btnToggleDone != null) {
            this.btnToggleDone.displayString = formatShowDoneLabel();
        }
    }

    private String formatScaleLabel() {
        int pct = (int) Math.round(TaskNoteConfig.hud.hudScale * 100.0);
        return I18n.format("gui.tasknote.hud_scale", pct);
    }

    private String formatWidthLabel() {
        return I18n.format("gui.tasknote.hud_width", HudClipboardOverlay.clampHudWidth(TaskNoteConfig.hud.hudWidth));
    }

    private String formatRowsLabel() {
        return I18n.format("gui.tasknote.hud_rows", TaskNoteConfig.hud.hudMaxVisibleTasks);
    }

    private String formatShowDoneLabel() {
        return I18n.format(TaskNoteConfig.hud.hudShowCompleted ? "gui.tasknote.show_done" : "gui.tasknote.hide_done");
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void onGuiClosed() {
        ConfigManager.sync(TaskNoteMod.MOD_ID, Config.Type.INSTANCE);
        super.onGuiClosed();
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == BTN_SCALE_DOWN) {
            adjustScale(-0.1);
        } else if (button.id == BTN_SCALE_RESET) {
            TaskNoteConfig.hud.hudScale = 1.0;
            clampPosition();
        } else if (button.id == BTN_SCALE_UP) {
            adjustScale(0.1);
        } else if (button.id == BTN_WIDTH_DOWN) {
            TaskNoteConfig.hud.hudWidth = HudClipboardOverlay.clampHudWidth(TaskNoteConfig.hud.hudWidth - 12);
            clampPosition();
        } else if (button.id == BTN_WIDTH_LABEL) {
            TaskNoteConfig.hud.hudWidth = 170;
            clampPosition();
        } else if (button.id == BTN_WIDTH_UP) {
            TaskNoteConfig.hud.hudWidth = HudClipboardOverlay.clampHudWidth(TaskNoteConfig.hud.hudWidth + 12);
            clampPosition();
        } else if (button.id == BTN_ROWS_DOWN) {
            TaskNoteConfig.hud.hudMaxVisibleTasks = Math.max(1, TaskNoteConfig.hud.hudMaxVisibleTasks - 1);
            clampPosition();
        } else if (button.id == BTN_ROWS_LABEL) {
            TaskNoteConfig.hud.hudMaxVisibleTasks = 8;
            clampPosition();
        } else if (button.id == BTN_ROWS_UP) {
            TaskNoteConfig.hud.hudMaxVisibleTasks = Math.min(30, TaskNoteConfig.hud.hudMaxVisibleTasks + 1);
            clampPosition();
        } else if (button.id == BTN_TOGGLE_DONE) {
            TaskNoteConfig.hud.hudShowCompleted = !TaskNoteConfig.hud.hudShowCompleted;
        } else if (button.id == BTN_DONE) {
            ConfigManager.sync(TaskNoteMod.MOD_ID, Config.Type.INSTANCE);
            this.mc.displayGuiScreen(this.parentScreen);
            return;
        }
        refreshButtonLabels();
    }

    private void adjustScale(double delta) {
        double next = Math.round((TaskNoteConfig.hud.hudScale + delta) * 20.0) / 20.0;
        TaskNoteConfig.hud.hudScale = Math.max(0.5, Math.min(2.0, next));
        refreshButtonLabels();
        clampPosition();
    }

    private void clampPosition() {
        int cardW = HudClipboardOverlay.clampHudWidth(TaskNoteConfig.hud.hudWidth);
        int scaledW = (int) Math.ceil(cardW * TaskNoteConfig.hud.hudScale);
        int scaledH = (int) Math.ceil(this.lastCardLocalHeight * TaskNoteConfig.hud.hudScale);
        int maxX = Math.max(0, this.width - scaledW);
        int maxY = Math.max(0, this.height - scaledH);
        TaskNoteConfig.hud.hudX = Math.max(0, Math.min(maxX, TaskNoteConfig.hud.hudX));
        TaskNoteConfig.hud.hudY = Math.max(0, Math.min(maxY, TaskNoteConfig.hud.hudY));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();

        String help = I18n.format("gui.tasknote.hud_editor_hint");
        this.drawCenteredString(this.fontRenderer, help, this.width / 2, 10, 0xFFE6E9EF);

        InventoryCounter.Snapshot snap = (this.mc.player != null)
            ? InventoryCounter.getCachedPlayerSnapshot(
                this.mc.player,
                TaskNoteConfig.general.enableBackpackCounting,
                TaskNoteConfig.general.inventoryScanIntervalTicks
            )
            : InventoryCounter.Snapshot.EMPTY;

        this.lastCardLocalHeight = HudClipboardOverlay.renderPreviewCard(
            this.mc,
            this.previewPage,
            this.accentIndex,
            this.textColorIndex,
            snap,
            TaskNoteConfig.hud.hudX,
            TaskNoteConfig.hud.hudY,
            TaskNoteConfig.hud.hudWidth,
            TaskNoteConfig.hud.hudScale,
            TaskNoteConfig.hud.hudOpacity,
            TaskNoteConfig.hud.hudShowCompleted,
            TaskNoteConfig.hud.hudMaxVisibleTasks
        );

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton == 0) {
            int cardW = HudClipboardOverlay.clampHudWidth(TaskNoteConfig.hud.hudWidth);
            int scaledW = (int) Math.ceil(cardW * TaskNoteConfig.hud.hudScale);
            int scaledH = (int) Math.ceil(this.lastCardLocalHeight * TaskNoteConfig.hud.hudScale);
            int hx = TaskNoteConfig.hud.hudX;
            int hy = TaskNoteConfig.hud.hudY;

            if (mouseX >= hx && mouseX < hx + scaledW && mouseY >= hy && mouseY < hy + scaledH) {
                boolean nearRight = mouseX >= (hx + scaledW - 10);
                boolean nearBottom = mouseY >= (hy + scaledH - 10);

                this.dragStartMouseX = mouseX;
                this.dragStartMouseY = mouseY;
                this.dragStartX = hx;
                this.dragStartY = hy;
                this.dragStartWidth = cardW;
                this.dragStartRows = TaskNoteConfig.hud.hudMaxVisibleTasks;

                if (nearRight && nearBottom) {
                    this.dragMode = DragMode.RESIZE_WH;
                } else if (nearRight) {
                    this.dragMode = DragMode.RESIZE_W;
                } else if (nearBottom) {
                    this.dragMode = DragMode.RESIZE_H;
                } else {
                    this.dragMode = DragMode.MOVE;
                }
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
        if (this.dragMode == DragMode.NONE || clickedMouseButton != 0) {
            return;
        }
        double scale = Math.max(0.5, TaskNoteConfig.hud.hudScale);
        int dx = mouseX - this.dragStartMouseX;
        int dy = mouseY - this.dragStartMouseY;

        if (this.dragMode == DragMode.MOVE) {
            TaskNoteConfig.hud.hudX = this.dragStartX + dx;
            TaskNoteConfig.hud.hudY = this.dragStartY + dy;
            clampPosition();
        } else {
            if (this.dragMode == DragMode.RESIZE_W || this.dragMode == DragMode.RESIZE_WH) {
                int localDeltaW = (int) Math.round(dx / scale);
                TaskNoteConfig.hud.hudWidth = HudClipboardOverlay.clampHudWidth(this.dragStartWidth + localDeltaW);
            }
            if (this.dragMode == DragMode.RESIZE_H || this.dragMode == DragMode.RESIZE_WH) {
                int deltaRows = (int) Math.round(dy / (HudClipboardOverlay.ROW_HEIGHT * scale));
                TaskNoteConfig.hud.hudMaxVisibleTasks = Math.max(1, Math.min(30, this.dragStartRows + deltaRows));
            }
            refreshButtonLabels();
            clampPosition();
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        if (this.dragMode != DragMode.NONE) {
            this.dragMode = DragMode.NONE;
            ConfigManager.sync(TaskNoteMod.MOD_ID, Config.Type.INSTANCE);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            adjustScale(wheel > 0 ? 0.05 : -0.05);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            ConfigManager.sync(TaskNoteMod.MOD_ID, Config.Type.INSTANCE);
            this.mc.displayGuiScreen(this.parentScreen);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }
}
