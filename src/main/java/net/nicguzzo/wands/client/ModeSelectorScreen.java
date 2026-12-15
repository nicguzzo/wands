package net.nicguzzo.wands.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.nicguzzo.wands.compat.Compat;
import net.nicguzzo.wands.WandsMod;
import net.nicguzzo.wands.client.screens.WandScreen;
import net.nicguzzo.wands.compat.RcId;
import net.nicguzzo.wands.items.WandItem;
import net.nicguzzo.wands.networking.ClientNetworking;
import net.nicguzzo.wands.utils.WandUtils;
import net.nicguzzo.wands.wand.WandProps;
//?if < 26.3 {
import org.lwjgl.glfw.GLFW;
//?}

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mode selector grid screen.
 * Hold MODE key to open, release to commit selection.
 * Tap MODE key to cycle to next mode.
 */
public class ModeSelectorScreen extends Screen {

    // --- Constants ---
    private static final int HOLD_THRESHOLD = 4;
    private static final int GRID_COLS = 4;
    private static final int GRID_ROWS = 4;
    private static final int TILE_SIZE = 38;
    private static final int TILE_GAP = 2;
    private static final int GRID_PADDING = 12;
    private static final int ICON_SIZE = 16;

    private static final int COLOR_SCRIM = 0x80000000;
    private static final int COLOR_TILE_NORMAL = 0xE6333333;
    private static final int COLOR_TILE_HIGHLIGHT = WandScreen.COLOR_BTN_HOVER;
    private static final int COLOR_TILE_DISABLED = 0x80333333;
    private static final int COLOR_CURRENT_BORDER = 0xFF44AA44;
    private static final int COLOR_HINT_TEXT = 0xFF888888;

    private static final WandProps.Mode[] GRID_SLOTS = {
        WandProps.Mode.DIRECTION, WandProps.Mode.ROW_COL, WandProps.Mode.FILL,   WandProps.Mode.AREA,
        WandProps.Mode.GRID,      WandProps.Mode.LINE,    WandProps.Mode.CIRCLE,  WandProps.Mode.BOX,
        WandProps.Mode.SPHERE,    WandProps.Mode.ROCK,    WandProps.Mode.VEIN,    WandProps.Mode.BLAST,
        WandProps.Mode.COPY,      WandProps.Mode.PASTE,   null,                   null
    };

    private static final Map<WandProps.Mode, RcId> ICON_TEXTURES = new HashMap<>();

    static {
        ICON_TEXTURES.put(WandProps.Mode.DIRECTION, RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/direction.png"));
        ICON_TEXTURES.put(WandProps.Mode.ROW_COL,   RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/row.png"));
        ICON_TEXTURES.put(WandProps.Mode.FILL,      RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/fill.png"));
        ICON_TEXTURES.put(WandProps.Mode.AREA,      RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/area.png"));
        ICON_TEXTURES.put(WandProps.Mode.GRID,      RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/grid.png"));
        ICON_TEXTURES.put(WandProps.Mode.LINE,      RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/line.png"));
        ICON_TEXTURES.put(WandProps.Mode.CIRCLE,    RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/circle.png"));
        ICON_TEXTURES.put(WandProps.Mode.BOX,       RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/box.png"));
        ICON_TEXTURES.put(WandProps.Mode.SPHERE,    RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/sphere.png"));
        ICON_TEXTURES.put(WandProps.Mode.ROCK,      RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/rock.png"));
        ICON_TEXTURES.put(WandProps.Mode.VEIN,      RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/vein.png"));
        ICON_TEXTURES.put(WandProps.Mode.BLAST,     RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/blast.png"));
        ICON_TEXTURES.put(WandProps.Mode.COPY,      RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/copy.png"));
        ICON_TEXTURES.put(WandProps.Mode.PASTE,     RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/paste.png"));
    }

    // --- Static state (persists across screen instances) ---
    //?if < 26.3 {
    private static long pointingHandCursor = 0;
    //?}
    private static int holdStartTick = -1;
    private static boolean holdTriggered = false;

    // --- Instance state ---
    private final ItemStack wand;
    private int highlightedSlot = -1;
    private boolean usingKeyboardFocus = false;
    private int keyFocusRow = 0;
    private int keyFocusCol = 0;
    private final Set<Integer> prevArrowState = new HashSet<>();

    public ModeSelectorScreen(ItemStack wand) {
        super(Component.empty());
        this.wand = wand;
        WandProps.Mode current = WandProps.getMode(wand);
        for (int i = 0; i < GRID_SLOTS.length; i++) {
            if (GRID_SLOTS[i] == current) {
                keyFocusRow = i / GRID_COLS;
                keyFocusCol = i % GRID_COLS;
                break;
            }
        }
    }

    // ========== Static API (called from WandsModClient) ==========

    public static boolean consumesKey(WandsMod.WandKeys key) {
        if (key == WandsMod.WandKeys.MODE) return true;
        //?if >=26.2 {
        /*Screen screen=Minecraft.getInstance().gui.screen();
        *///?}else{
        Screen screen=Minecraft.getInstance().screen;
        //?}
        if (screen instanceof ModeSelectorScreen) {
            switch (key) {
                case N_INC:
                case N_DEC:
                case M_INC:
                case M_DEC:
                    return true;
                default:
                    break;
            }
        }
        return false;
    }

    public static void clientTick() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            resetHold();
            return;
        }
        //?if >=26.2 {
        /*Screen screen=Minecraft.getInstance().gui.screen();
        *///?}else{
        Screen screen=Minecraft.getInstance().screen;
        //?}
        if (screen instanceof ModeSelectorScreen) return;
        if (screen != null) {
            resetHold();
            return;
        }

        ItemStack mainHand = client.player.getMainHandItem();
        boolean holdingWand = mainHand != null && !mainHand.isEmpty() && mainHand.getItem() instanceof WandItem;
        if (!holdingWand) {
            resetHold();
            return;
        }

        long window = Compat.getWindow();
        int modeKeyCode = getModeKeyCode();
        if (modeKeyCode <= 0) {
            resetHold();
            return;
        }

        boolean modeKeyPressed = Compat.isKeyDown(window, modeKeyCode);
        //?if >=26.2 {
        /*int currentTick = client.gui.hud.getGuiTicks();
        *///?}else{
        int currentTick = client.gui.getGuiTicks();
        //?}
        if (modeKeyPressed) {
            if (holdStartTick == -1) {
                holdStartTick = currentTick;
                holdTriggered = false;
            } else if (!holdTriggered && (currentTick - holdStartTick) >= HOLD_THRESHOLD) {
                holdTriggered = true;
                //?if >=26.2 {
                /*client.gui.setScreen(new ModeSelectorScreen(mainHand));
                *///?}else{
                client.setScreen(new ModeSelectorScreen(mainHand));
                //?}
            }
        } else {
            if (holdStartTick != -1 && !holdTriggered) {
                tapToggle(client, mainHand);
            }
            resetHold();
        }
    }

    // ========== Screen overrides ==========

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        //?if < 26.3 {
        if (pointingHandCursor == 0) {
            pointingHandCursor = GLFW.glfwCreateStandardCursor(GLFW.GLFW_POINTING_HAND_CURSOR);
        }
        //?}
    }

    @Override
    public void tick() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            onClose();
            return;
        }

        ItemStack mainHand = client.player.getMainHandItem();
        boolean holdingWand = mainHand != null && !mainHand.isEmpty() && mainHand.getItem() instanceof WandItem;
        if (!holdingWand) {
            onClose();
            return;
        }

        long window = Compat.getWindow();
        int modeKeyCode = getModeKeyCode();

        if (modeKeyCode > 0 && !Compat.isKeyDown(window, modeKeyCode)) {
            if (highlightedSlot >= 0 && highlightedSlot < GRID_SLOTS.length) {
                WandProps.Mode mode = GRID_SLOTS[highlightedSlot];
                if (mode != null && isModeEnabled(mode, wand)) {
                    WandProps.Mode current = WandProps.getMode(wand);
                    if (mode != current) {
                        commitMode(wand, mode);
                    }
                }
            }
            onClose();
            return;
        }

        if (Compat.isKeyDown(window, Compat.KEY_ESCAPE)) {
            onClose();
            return;
        }

        handleArrowKeys(window);
    }

    @Override
    //?if >=26.1{
    //?if >= 26.4-pre-2 {
    /*public void extractBackground(GuiGraphicsExtractor gui) {
        int mouseX = gui.mouseX();
        int mouseY = gui.mouseY();
    *///?} else {
    public void extractBackground(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
    //?}
    //?}else{
    /*public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
    *///?}
        Font font = this.font;
        WandProps.Mode currentMode = WandProps.getMode(wand);
        int screenW = this.width;
        int screenH = this.height;

        updateMouseHighlight(mouseX, mouseY);

        int gridW = GRID_COLS * TILE_SIZE + (GRID_COLS - 1) * TILE_GAP;
        int gridH = GRID_ROWS * TILE_SIZE + (GRID_ROWS - 1) * TILE_GAP;
        int panelW = gridW + GRID_PADDING * 2;
        int titleHeight = font.lineHeight + 6;
        int hintHeight = font.lineHeight + 6;
        int panelH = GRID_PADDING + titleHeight + gridH + hintHeight + GRID_PADDING;
        int panelX = (screenW - panelW) / 2;
        int panelY = (screenH - panelH) / 2;
        int gridX = panelX + GRID_PADDING;
        int gridY = panelY + GRID_PADDING + titleHeight;

        // Scrim
        gui.fill(0, 0, screenW, screenH, COLOR_SCRIM);

        // Panel background
        gui.fill(panelX, panelY, panelX + panelW, panelY + panelH, WandScreen.COLOR_PANEL_BACKGROUND);

        // Title
        String title = Compat.translatable("wands.mode_selector.title").getString();
        int titleW = font.width(title);
        gui.text(font, title, panelX + (panelW - titleW) / 2, panelY + GRID_PADDING, WandScreen.COLOR_TEXT_PRIMARY);

        // Tiles
        for (int i = 0; i < GRID_SLOTS.length; i++) {
            WandProps.Mode mode = GRID_SLOTS[i];
            if (mode == null) continue;

            int col = i % GRID_COLS;
            int row = i / GRID_COLS;
            int tileX = gridX + col * (TILE_SIZE + TILE_GAP);
            int tileY = gridY + row * (TILE_SIZE + TILE_GAP);

            boolean isHighlighted = (i == highlightedSlot);
            boolean isDisabled = !isModeEnabled(mode, wand);
            boolean isCurrent = (mode == currentMode);

            int bgColor;
            if (isDisabled) {
                bgColor = COLOR_TILE_DISABLED;
            } else if (isHighlighted) {
                bgColor = COLOR_TILE_HIGHLIGHT;
            } else {
                bgColor = COLOR_TILE_NORMAL;
            }
            gui.fill(tileX, tileY, tileX + TILE_SIZE, tileY + TILE_SIZE, bgColor);

            if (isCurrent) {
                drawBorder(gui, tileX, tileY, TILE_SIZE, TILE_SIZE, COLOR_CURRENT_BORDER);
            }

            RcId tex = ICON_TEXTURES.get(mode);
            if (tex != null) {
                int iconX = tileX + (TILE_SIZE - ICON_SIZE) / 2;
                int iconY = tileY + (TILE_SIZE - ICON_SIZE - font.lineHeight) / 2;
                Compat.blit(gui, tex, iconX, iconY, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
            }

            String label = getShortLabel(mode);
            int labelW = font.width(label);
            int labelX = tileX + (TILE_SIZE - labelW) / 2;
            int labelY = tileY + TILE_SIZE - font.lineHeight - 1;
            int labelColor = isDisabled ? 0xFF666666 : WandScreen.COLOR_WDGT_LABEL;
            gui.text(font, label, labelX, labelY, labelColor);

            if (isHighlighted) {
                List<Component> tooltipLines = new ArrayList<>();
                String desc = isDisabled ? getDisabledReason(mode) : getDescription(mode);
                if (desc != null) {
                    tooltipLines.add(Compat.literal(desc));
                }
                if (!tooltipLines.isEmpty()) {
                    Compat.renderComponentTooltip(gui, font, tooltipLines, mouseX, mouseY);
                }
            }
        }

        // Hint centered between bottom tile row and panel bottom
        String modeKeyName = getModeKeyName();
        String hint = Compat.translatable("screen.wands.mode_selector.hint", modeKeyName).getString();
        int hintW = font.width(hint);
        int hintY = gridY + gridH + (panelY + panelH - gridY - gridH - font.lineHeight) / 2;
        gui.text(font, hint, panelX + (panelW - hintW) / 2, hintY, COLOR_HINT_TEXT);

        // Finger cursor only over enabled tiles
        //?if >= 26.4-pre-2 {
        /*if (highlightedSlot >= 0) {
            gui.requestCursor(com.mojang.blaze3d.platform.cursor.CursorTypes.POINTING_HAND);
        }
        *///?} else if < 26.3 {
        GLFW.glfwSetCursor(Compat.getWindow(), highlightedSlot >= 0 ? pointingHandCursor : 0);
        //?} else {
        /*if (highlightedSlot >= 0) {
            com.mojang.blaze3d.platform.cursor.CursorTypes.POINTING_HAND.select();
        } else {
            com.mojang.blaze3d.platform.cursor.CursorTypes.ARROW.select();
        }
        *///?}
    }

    //?if >= 1.21.1 && <26.1 {
    /*@Override
    public void renderBackground(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        // Don't render default background — we draw our own scrim
    }
    *///?}

    @Override
    public void onClose() {
        //?if < 26.3 {
        GLFW.glfwSetCursor(Compat.getWindow(), 0);
        //?} else if < 26.4-pre-2 {
        /*com.mojang.blaze3d.platform.cursor.CursorTypes.ARROW.select();
        *///?}
        resetHold();
        super.onClose();
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        usingKeyboardFocus = false;
        super.mouseMoved(mouseX, mouseY);
    }

    // ========== Private helpers ==========

    private static void resetHold() {
        holdStartTick = -1;
        holdTriggered = false;
    }

    private static void tapToggle(Minecraft client, ItemStack wand) {
        if (!WandUtils.is_wand(wand)) return;
        boolean canBlast = ((WandItem) wand.getItem()).can_blast;
        WandProps.nextMode(wand, canBlast);
        ClientNetworking.SendWand(wand);
        showModeMessage(client, wand);
    }

    private static void commitMode(ItemStack wand, WandProps.Mode mode) {
        if (!WandUtils.is_wand(wand)) return;
        WandProps.switchMode(wand, mode);
        ClientNetworking.SendWand(wand);
        showModeMessage(Minecraft.getInstance(), wand);
    }

    private static void showModeMessage(Minecraft client, ItemStack wand) {
        if (WandsMod.config.disable_info_messages || client.player == null) return;
        WandProps.Mode mode = WandProps.getMode(wand);
        if (WandProps.hasMultipleActions(mode)) {
            Compat.displayClientMessage(client.player,Compat.translatable(WandProps.getAction(wand).toString()).append(" ").append(Compat.translatable(mode.toString())), true);
        } else {
            Compat.displayClientMessage(client.player,Compat.translatable(mode.toString()), true);
        }
    }

    private static boolean isModeEnabled(WandProps.Mode mode, ItemStack wand) {
        if (mode == WandProps.Mode.VEIN) return WandsMod.config.enable_vein_mode;
        if (mode == WandProps.Mode.BLAST) {
            if (!WandsMod.config.enable_blast_mode) return false;
            if (wand.getItem() instanceof WandItem) return ((WandItem) wand.getItem()).can_blast;
            return false;
        }
        return true;
    }

    private static int getModeKeyCode() {
        var km = WandsModClient.reverseKeys.get(WandsMod.WandKeys.MODE);
        if (km == null) return -1;
        return Compat.getKeyCode(km);
    }

    private static String getModeKeyName() {
        return WandsModClient.getKeyName(WandsMod.WandKeys.MODE);
    }

    private static int getArrowKeyCode(WandsMod.WandKeys key) {
        var km = WandsModClient.reverseKeys.get(key);
        if (km == null) return -1;
        return Compat.getKeyCode(km);
    }

    private static String getShortLabel(WandProps.Mode mode) {
        String translated = Compat.translatable(mode.toString()).getString();
        if (translated.startsWith("wands.modes.")) {
            switch (mode) {
                case DIRECTION: return "Dir";
                case ROW_COL:   return "Row";
                case FILL:      return "Fill";
                case AREA:      return "Area";
                case GRID:      return "Grid";
                case LINE:      return "Line";
                case CIRCLE:    return "Circle";
                case BOX:       return "Box";
                case SPHERE:    return "Sphere";
                case ROCK:      return "Rock";
                case VEIN:      return "Vein";
                case BLAST:     return "Blast";
                case COPY:      return "Copy";
                case PASTE:     return "Paste";
                default:        return mode.name();
            }
        }
        if (translated.length() > 6) return translated.substring(0, 5) + ".";
        return translated;
    }

    private static String getDescription(WandProps.Mode mode) {
        String key = "tooltip.wands.mode." + mode.name().toLowerCase();
        if (mode == WandProps.Mode.ROW_COL) key = "tooltip.wands.mode.row_col";
        String translated = Compat.translatable(key).getString();
        if (translated.equals(key)) return null;
        return translated;
    }

    private static String getDisabledReason(WandProps.Mode mode) {
        if (mode == WandProps.Mode.VEIN) return Compat.translatable("screen.wands.mode_selector.disabled_vein").getString();
        if (mode == WandProps.Mode.BLAST) return Compat.translatable("screen.wands.mode_selector.disabled_blast").getString();
        return Compat.translatable("screen.wands.mode_selector.disabled").getString();
    }

    private static void drawBorder(GuiGraphicsExtractor gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y, x + 1, y + h, color);
        gui.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void updateMouseHighlight(int mouseX, int mouseY) {
        if (usingKeyboardFocus) return;

        Font font = this.font;
        int screenW = this.width;
        int screenH = this.height;

        int gridW = GRID_COLS * TILE_SIZE + (GRID_COLS - 1) * TILE_GAP;
        int gridH = GRID_ROWS * TILE_SIZE + (GRID_ROWS - 1) * TILE_GAP;
        int panelW = gridW + GRID_PADDING * 2;
        int titleHeight = font.lineHeight + 6;
        int hintHeight = font.lineHeight + 6;
        int panelH = GRID_PADDING + titleHeight + gridH + hintHeight + GRID_PADDING;
        int panelX = (screenW - panelW) / 2;
        int panelY = (screenH - panelH) / 2;
        int gridX = panelX + GRID_PADDING;
        int gridY = panelY + GRID_PADDING + titleHeight;

        int relX = mouseX - gridX;
        int relY = mouseY - gridY;

        if (relX < 0 || relY < 0 || relX >= gridW || relY >= gridH) {
            highlightedSlot = -1;
            return;
        }

        int step = TILE_SIZE + TILE_GAP;
        int col = relX / step;
        int row = relY / step;

        int inTileX = relX - col * step;
        int inTileY = relY - row * step;
        if (inTileX > TILE_SIZE || inTileY > TILE_SIZE) {
            highlightedSlot = -1;
            return;
        }

        if (col >= 0 && col < GRID_COLS && row >= 0 && row < GRID_ROWS) {
            int idx = row * GRID_COLS + col;
            if (idx < GRID_SLOTS.length && GRID_SLOTS[idx] != null && isModeEnabled(GRID_SLOTS[idx], wand)) {
                highlightedSlot = idx;
            } else {
                highlightedSlot = -1;
            }
        } else {
            highlightedSlot = -1;
        }
    }

    private void handleArrowKeys(long window) {
        int upKey = getArrowKeyCode(WandsMod.WandKeys.N_INC);
        int downKey = getArrowKeyCode(WandsMod.WandKeys.N_DEC);
        int rightKey = getArrowKeyCode(WandsMod.WandKeys.M_INC);
        int leftKey = getArrowKeyCode(WandsMod.WandKeys.M_DEC);

        boolean moved = false;
        moved |= checkArrowPress(window, upKey, 0, -1);
        moved |= checkArrowPress(window, downKey, 0, 1);
        moved |= checkArrowPress(window, leftKey, -1, 0);
        moved |= checkArrowPress(window, rightKey, 1, 0);

        prevArrowState.clear();
        addIfPressed(window, upKey);
        addIfPressed(window, downKey);
        addIfPressed(window, leftKey);
        addIfPressed(window, rightKey);

        if (moved) {
            clampKeyboardFocus();
            usingKeyboardFocus = true;
            highlightedSlot = keyFocusRow * GRID_COLS + keyFocusCol;
        }
    }

    private boolean checkArrowPress(long window, int keyCode, int dc, int dr) {
        if (keyCode <= 0) return false;
        boolean pressed = Compat.isKeyDown(window, keyCode);
        boolean wasPressed = prevArrowState.contains(keyCode);
        if (pressed && !wasPressed) {
            int newRow = keyFocusRow + dr;
            int newCol = keyFocusCol + dc;
            if (newRow >= 0 && newRow < GRID_ROWS && newCol >= 0 && newCol < GRID_COLS) {
                keyFocusRow = newRow;
                keyFocusCol = newCol;
                return true;
            }
        }
        return false;
    }

    private void addIfPressed(long window, int keyCode) {
        if (keyCode > 0 && Compat.isKeyDown(window, keyCode)) {
            prevArrowState.add(keyCode);
        }
    }

    private void clampKeyboardFocus() {
        int idx = keyFocusRow * GRID_COLS + keyFocusCol;
        if (idx < GRID_SLOTS.length && GRID_SLOTS[idx] != null && isModeEnabled(GRID_SLOTS[idx], wand)) {
            return;
        }
        for (int dist = 1; dist <= 3; dist++) {
            int[][] offsets = {{0, -dist}, {0, dist}, {-dist, 0}, {dist, 0}};
            for (int[] off : offsets) {
                int r = keyFocusRow + off[0];
                int c = keyFocusCol + off[1];
                if (r >= 0 && r < GRID_ROWS && c >= 0 && c < GRID_COLS) {
                    int i = r * GRID_COLS + c;
                    if (i < GRID_SLOTS.length && GRID_SLOTS[i] != null && isModeEnabled(GRID_SLOTS[i], wand)) {
                        keyFocusRow = r;
                        keyFocusCol = c;
                        return;
                    }
                }
            }
        }
    }
}
