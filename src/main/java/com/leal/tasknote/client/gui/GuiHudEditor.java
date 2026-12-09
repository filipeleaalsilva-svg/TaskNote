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

    private final GuiScreen parentScreen;
    private final TaskPage previewPage;

    private boolean dragging = false;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;
    private int lastCardLocalHeight = 60;

    private GuiButton btnScaleReset;
    private GuiButton btnToggleDone;

    public GuiHudEditor(GuiScreen parentScreen, ClipboardData data) {
        this.parentScreen = parentScreen;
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
        int bottomY = this.height - 32;

        this.buttonList.add(new GuiButton(BTN_SCALE_DOWN, centerX - 115, bottomY - 22, 24, 20, "-"));
        this.btnScaleReset = new GuiButton(BTN_SCALE_RESET, centerX - 89, bottomY - 22, 68, 20, formatScaleLabel());
        this.buttonList.add(this.btnScaleReset);
        this.buttonList.add(new GuiButton(BTN_SCALE_UP, centerX - 19, bottomY - 22, 24, 20, "+"));

        this.btnToggleDone = new GuiButton(BTN_TOGGLE_DONE, centerX + 9, bottomY - 22, 106, 20, formatShowDoneLabel());
        this.buttonList.add(this.btnToggleDone);

        this.buttonList.add(new GuiButton(BTN_DONE, centerX - 50, bottomY, 100, 20, I18n.format("gui.tasknote.save")));
    }

    private String formatScaleLabel() {
        int pct = (int) Math.round(TaskNoteConfig.hud.hudScale * 100.0);
        return pct + "%";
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
            this.btnScaleReset.displayString = formatScaleLabel();
            clampPosition();
        } else if (button.id == BTN_SCALE_UP) {
            adjustScale(0.1);
        } else if (button.id == BTN_TOGGLE_DONE) {
            TaskNoteConfig.hud.hudShowCompleted = !TaskNoteConfig.hud.hudShowCompleted;
            this.btnToggleDone.displayString = formatShowDoneLabel();
        } else if (button.id == BTN_DONE) {
            ConfigManager.sync(TaskNoteMod.MOD_ID, Config.Type.INSTANCE);
            this.mc.displayGuiScreen(this.parentScreen);
        }
    }

    private void adjustScale(double delta) {
        double next = Math.round((TaskNoteConfig.hud.hudScale + delta) * 20.0) / 20.0;
        TaskNoteConfig.hud.hudScale = Math.max(0.5, Math.min(2.0, next));
        if (this.btnScaleReset != null) {
            this.btnScaleReset.displayString = formatScaleLabel();
        }
        clampPosition();
    }

    private void clampPosition() {
        int scaledW = (int) Math.ceil(HudClipboardOverlay.CARD_WIDTH * TaskNoteConfig.hud.hudScale);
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
            snap,
            TaskNoteConfig.hud.hudX,
            TaskNoteConfig.hud.hudY,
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
            int scaledW = (int) Math.ceil(HudClipboardOverlay.CARD_WIDTH * TaskNoteConfig.hud.hudScale);
            int scaledH = (int) Math.ceil(this.lastCardLocalHeight * TaskNoteConfig.hud.hudScale);
            int hx = TaskNoteConfig.hud.hudX;
            int hy = TaskNoteConfig.hud.hudY;
            if (mouseX >= hx && mouseX < hx + scaledW && mouseY >= hy && mouseY < hy + scaledH) {
                this.dragging = true;
                this.dragOffsetX = mouseX - hx;
                this.dragOffsetY = mouseY - hy;
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
        if (this.dragging && clickedMouseButton == 0) {
            TaskNoteConfig.hud.hudX = mouseX - this.dragOffsetX;
            TaskNoteConfig.hud.hudY = mouseY - this.dragOffsetY;
            clampPosition();
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        if (this.dragging) {
            this.dragging = false;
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
