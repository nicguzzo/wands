package net.nicguzzo.wands.client.screens;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
//?if >= 1.21.11 {
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.nicguzzo.wands.WandsMod;
import net.nicguzzo.wands.client.WandsModClient;
import net.nicguzzo.wands.client.handbook.HandbookCompat;
import net.nicguzzo.wands.client.handbook.HandbookLoader;
import net.nicguzzo.wands.client.handbook.HandbookModel.*;
import net.nicguzzo.wands.client.handbook.HandbookPaginator;
import net.nicguzzo.wands.client.handbook.media.HandbookImageCache;
import net.nicguzzo.wands.compat.Compat;
import net.nicguzzo.wands.compat.RcId;
import net.nicguzzo.wands.wand.WandProps;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * Classic two-page open parchment handbook screen with 6 left-side protruding bookmark tabs,
 * auto-paginated Markdown spreads, live keybind badges, clickable links, 14-mode icon grid,
 * 3x3 crafting recipe cards, static/animated WebP images, Back history, and live Search.
 */
public class HandbookScreen extends Screen {

    // ===== Book geometry (320 x 216 open parchment book) =====
    public static final int BOOK_W = 320;
    public static final int BOOK_H = 216;
    public static final int LEFT_PAGE_OFFSET_X = 18;
    public static final int RIGHT_PAGE_OFFSET_X = 170;
    public static final int PAGE_TOP_OFFSET_Y = 22;
    public static final int PAGE_W = HandbookPaginator.PAGE_CONTENT_W; // 132
    public static final int PAGE_H = HandbookPaginator.PAGE_CONTENT_H; // 166

    // Left-side bookmark tabs
    public static final int TAB_START_OFFSET_Y = 18;
    public static final int TAB_STRIDE = 28;
    public static final int TAB_W = 28;
    public static final int TAB_H = 24;
    public static final int TAB_TEX_W = 96;
    public static final int TAB_TEX_H = 144;

    // Widgets atlas (128 x 128)
    public static final int WIDGETS_TEX_W = 128;
    public static final int WIDGETS_TEX_H = 128;
    private static final int RECIPE_TEX_U = 0;
    private static final int RECIPE_TEX_V = 40;
    private static final int RECIPE_TEX_W = 114;
    private static final int RECIPE_TEX_H = 58;

    // Textures
    private static final RcId TEX_BOOK = RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/handbook/book_background.png");
    private static final RcId TEX_TABS = RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/handbook/bookmark_tabs.png");
    private static final RcId TEX_WIDGETS = RcId.fromNamespaceAndPath(WandsMod.MOD_ID, "textures/gui/handbook/widgets.png");

    // Warm parchment ink palette
    private static final int COLOR_SCRIM = 0x80000000;
    private static final int COLOR_HEADING = 0xFF26160B;
    private static final int COLOR_HEADING_RULE = 0x668C6B48;
    private static final int COLOR_BODY = 0xFF3B2A1A;
    private static final int COLOR_MUTED = 0xFF745B42;
    private static final int COLOR_LINK = 0xFF1D4D78;
    private static final int COLOR_LINK_HOVER = 0xFF0E2F50;
    private static final int COLOR_CODE_BG = 0x55B89B72;
    private static final int COLOR_CODE_TEXT = 0xFF4A2511;
    private static final int COLOR_KEY_BG = 0xFFEFE2C6;
    private static final int COLOR_KEY_BORDER = 0xFF8C7250;
    private static final int COLOR_KEY_SHADOW = 0xFFC5B08A;
    private static final int COLOR_KEY_TEXT = 0xFF2B1C0E;
    private static final int COLOR_KEY_UNBOUND_TEXT = 0xFF7D6A54;
    private static final int COLOR_CALLOUT_BG = 0x33A87C40;
    private static final int COLOR_CALLOUT_BAR = 0xFF9C6625;
    private static final int COLOR_TABLE_HEADER_BG = 0x448E6E46;
    private static final int COLOR_TABLE_ROW_ALT = 0x1E8E6E46;
    private static final int COLOR_TABLE_GRID = 0x557B5E3E;
    private static final int COLOR_TILE_BG = 0x33B08E60;
    private static final int COLOR_TILE_HOVER = 0x66C99E4E;
    private static final int COLOR_TILE_BORDER = 0x888A6B46;
    private static final int COLOR_TILE_BORDER_HOVER = 0xFF6B4214;
    private static final int COLOR_IMG_FRAME = 0xAA6E5337;
    private static final int COLOR_SEARCH_ROW_HOVER = 0x44C89B42;

    // Session persistence across opens
    private static String lastChapterId = null;
    private static int lastSpreadIndex = 0;

    // Navigation state
    private final Screen parentScreen;
    private final String requestedChapterId;
    private final String requestedAnchorId;
    private final WandProps.Mode requestedMode;

    private CompiledBook book;
    private final HandbookImageCache imageCache = new HandbookImageCache();

    private int chapterIndex = 0;
    private int spreadIndex = 0;
    private final Deque<NavState> history = new ArrayDeque<>();

    // Search UI
    private boolean searchActive = false;
    private EditBox searchBox;
    private String searchQuery = "";
    private List<SearchEntry> searchResults = Collections.emptyList();

    // Per-frame interactive hit boxes & hover state
    private final List<HitAction> hitActions = new ArrayList<>();
    private List<Component> pendingTooltip = null;
    private int pendingTooltipX = 0;
    private int pendingTooltipY = 0;
    private boolean cursorIsHand = false;

    private int bookX;
    private int bookY;

    private static final class NavState {
        final int chapterIndex;
        final int spreadIndex;

        NavState(int chapterIndex, int spreadIndex) {
            this.chapterIndex = chapterIndex;
            this.spreadIndex = spreadIndex;
        }
    }

    private static final class HitAction {
        final int x, y, w, h;
        final Runnable onClick;

        HitAction(int x, int y, int w, int h, Runnable onClick) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.onClick = onClick;
        }

        boolean contains(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    public HandbookScreen(Screen parentScreen, String chapterId, String anchorId, WandProps.Mode mode) {
        super(Compat.translatable("screen.wands.handbook"));
        this.parentScreen = parentScreen;
        this.requestedChapterId = chapterId;
        this.requestedAnchorId = anchorId;
        this.requestedMode = mode;
    }

    public static void openLast(Screen parent) {
        HandbookCompat.openScreen(new HandbookScreen(parent, null, null, null));
    }

    public static void openForMode(Screen parent, WandProps.Mode mode) {
        HandbookCompat.openScreen(new HandbookScreen(parent, null, null, mode));
    }

    public static void openAt(Screen parent, String chapterId, String anchorId) {
        HandbookCompat.openScreen(new HandbookScreen(parent, chapterId, anchorId, null));
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    protected void init() {
        super.init();
        computeLayout();

        // Reload book data on init (fast < 3ms; gives free F3+T & language-switch hot reload)
        imageCache.disposeAll();
        this.book = HandbookLoader.loadFromClient(this.font, imageCache);

        // Apply initial navigation target once (preserve current page across window resizes)
        if (history.isEmpty() && !searchActive) {
            applyInitialNavigation();
        }
        clampIndices();

        // Search EditBox (hidden unless searchActive)
        searchBox = new EditBox(this.font,
                bookX + LEFT_PAGE_OFFSET_X,
                bookY + PAGE_TOP_OFFSET_Y,
                PAGE_W, 14,
                Compat.translatable("handbook.wands.search_placeholder"));
        searchBox.setMaxLength(48);
        searchBox.setValue(searchQuery);
        searchBox.setHint(Compat.translatable("handbook.wands.search_placeholder"));
        searchBox.setTextColor(0xFFFFFFFF);
        searchBox.setCanLoseFocus(true);
        searchBox.setVisible(searchActive);
        searchBox.setResponder(q -> {
            this.searchQuery = q;
            refreshSearchResults();
        });
        this.addRenderableWidget(searchBox);
        if (searchActive) {
            this.setFocused(searchBox);
            searchBox.setFocused(true);
            refreshSearchResults();
        }
    }

    private void computeLayout() {
        this.bookX = Math.max(26, (this.width - BOOK_W) / 2);
        this.bookY = Math.max(6, (this.height - BOOK_H) / 2);
    }

    private void applyInitialNavigation() {
        if (book == null || book.chapters.isEmpty()) return;

        if (requestedMode != null) {
            AnchorTarget t = book.modeTargets.get(requestedMode.name().toUpperCase(Locale.ROOT));
            if (t != null) {
                this.chapterIndex = t.chapterIndex;
                this.spreadIndex = t.spreadIndex;
                rememberLocation();
                return;
            }
        }

        if (requestedChapterId != null && !requestedChapterId.isEmpty()) {
            String link = (requestedAnchorId != null && !requestedAnchorId.isEmpty())
                    ? requestedChapterId + "#" + requestedAnchorId
                    : requestedChapterId;
            AnchorTarget t = book.resolveLink(0, link);
            if (t != null) {
                this.chapterIndex = t.chapterIndex;
                this.spreadIndex = t.spreadIndex;
                rememberLocation();
                return;
            }
        }

        if (lastChapterId != null) {
            for (int i = 0; i < book.chapters.size(); i++) {
                if (book.chapters.get(i).def.id.equalsIgnoreCase(lastChapterId)) {
                    this.chapterIndex = i;
                    this.spreadIndex = lastSpreadIndex;
                    clampIndices();
                    return;
                }
            }
        }
        this.chapterIndex = 0;
        this.spreadIndex = 0;
    }

    private void clampIndices() {
        if (book == null || book.chapters.isEmpty()) {
            chapterIndex = 0;
            spreadIndex = 0;
            return;
        }
        chapterIndex = Math.max(0, Math.min(chapterIndex, book.chapters.size() - 1));
        PaginatedChapter ch = book.chapters.get(chapterIndex);
        int maxSpread = Math.max(0, ch.spreads.size() - 1);
        spreadIndex = Math.max(0, Math.min(spreadIndex, maxSpread));
    }

    private void rememberLocation() {
        if (book != null && chapterIndex >= 0 && chapterIndex < book.chapters.size()) {
            lastChapterId = book.chapters.get(chapterIndex).def.id;
            lastSpreadIndex = spreadIndex;
        }
    }

    private void navigateTo(int targetChapter, int targetSpread, boolean pushHistory) {
        if (book == null || book.chapters.isEmpty()) return;
        if (pushHistory && (targetChapter != chapterIndex || targetSpread != spreadIndex)) {
            history.push(new NavState(chapterIndex, spreadIndex));
            while (history.size() > 32) {
                history.removeLast();
            }
        }
        setSearchActive(false);
        this.chapterIndex = targetChapter;
        this.spreadIndex = targetSpread;
        clampIndices();
        rememberLocation();
    }

    private void navigateBack() {
        if (history.isEmpty()) return;
        NavState prev = history.pop();
        setSearchActive(false);
        this.chapterIndex = prev.chapterIndex;
        this.spreadIndex = prev.spreadIndex;
        clampIndices();
        rememberLocation();
    }

    private void setSearchActive(boolean active) {
        this.searchActive = active;
        if (searchBox != null) {
            searchBox.setVisible(active);
            searchBox.setFocused(active);
            this.setFocused(active ? searchBox : null);
            if (active) {
                refreshSearchResults();
            }
        }
    }

    private void refreshSearchResults() {
        if (book == null) {
            searchResults = Collections.emptyList();
            return;
        }
        if (searchQuery == null || searchQuery.trim().isEmpty()) {
            // Show top entries (chapter roots / main sections) as quick suggestions
            List<SearchEntry> defaults = new ArrayList<>();
            for (SearchEntry e : book.searchIndex) {
                if (defaults.size() >= 10) break;
                defaults.add(e);
            }
            searchResults = defaults;
        } else {
            searchResults = book.search(searchQuery, 12);
        }
    }

    private void turnPage(int delta) {
        if (searchActive || book == null || book.chapters.isEmpty()) return;
        PaginatedChapter ch = book.chapters.get(chapterIndex);
        int next = spreadIndex + delta;
        if (next >= 0 && next < ch.spreads.size()) {
            spreadIndex = next;
            rememberLocation();
        }
    }

    @Override
    public void onClose() {
        HandbookCompat.releaseCursor();
        cursorIsHand = false;
        imageCache.disposeAll();
        if (parentScreen != null) {
            HandbookCompat.openScreen(parentScreen);
        } else {
            super.onClose();
        }
    }

    // ===== Rendering =====

    //?if >= 26.4 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor gui) {
        renderBookBody(gui, gui.mouseX(), gui.mouseY());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui) {
        super.extractRenderState(gui);
        renderDeferredTooltip(gui);
    }
    *///?} else if >= 26.1 {
    @Override
    public void extractBackground(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        renderBookBody(gui, mouseX, mouseY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        super.extractRenderState(gui, mouseX, mouseY, delta);
        renderDeferredTooltip(gui);
    }
    //?} else {
    /*@Override
    public void render(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        renderBookBody(gui, mouseX, mouseY);
        super.render(gui, mouseX, mouseY, delta);
        renderDeferredTooltip(gui);
    }
    *///?}

    //?if >= 1.21.1 < 26.1 {
    /*@Override
    public void renderBackground(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        // Rendered inside renderBookBody
    }
    *///?}

    private void renderBookBody(GuiGraphicsExtractor gui, int mouseX, int mouseY) {
        computeLayout();
        if (searchBox != null) {
            searchBox.setX(bookX + LEFT_PAGE_OFFSET_X);
            searchBox.setY(bookY + PAGE_TOP_OFFSET_Y);
        }

        hitActions.clear();
        pendingTooltip = null;

        // Dim backdrop
        gui.fill(0, 0, this.width, this.height, COLOR_SCRIM);

        // 1. Left-side protruding bookmark tabs (drawn behind book edge so they tuck neatly under cover)
        renderBookmarkTabs(gui, mouseX, mouseY);

        // 2. Open two-page parchment book background
        Compat.blit(gui, TEX_BOOK, bookX, bookY, 0, 0, BOOK_W, BOOK_H, BOOK_W, BOOK_H);

        if (book == null || book.chapters.isEmpty()) {
            String err = Compat.translatable("handbook.wands.content_not_found").getString();
            gui.text(this.font, err, bookX + LEFT_PAGE_OFFSET_X, bookY + PAGE_TOP_OFFSET_Y, COLOR_BODY, false);
            updateCursor(gui, mouseX, mouseY);
            return;
        }

        // 3. Top chrome (Back button, chapter header, Search toggle)
        renderTopChrome(gui, mouseX, mouseY);

        // 4. Page content OR Search overlay
        if (searchActive) {
            renderSearchView(gui, mouseX, mouseY);
        } else {
            PaginatedChapter ch = book.chapters.get(chapterIndex);
            BookSpread spread = ch.spreads.get(spreadIndex);
            if (spread.left != null) {
                renderPage(gui, spread.left, bookX + LEFT_PAGE_OFFSET_X, bookY + PAGE_TOP_OFFSET_Y, mouseX, mouseY);
            }
            if (spread.right != null) {
                renderPage(gui, spread.right, bookX + RIGHT_PAGE_OFFSET_X, bookY + PAGE_TOP_OFFSET_Y, mouseX, mouseY);
            }
            // 5. Bottom footer (Prev/Next arrows + page numbers)
            renderFooter(gui, ch, spread, mouseX, mouseY);
        }

        updateCursor(gui, mouseX, mouseY);
    }

    private void renderDeferredTooltip(GuiGraphicsExtractor gui) {
        if (pendingTooltip != null && !pendingTooltip.isEmpty()) {
            Compat.renderComponentTooltip(gui, this.font, pendingTooltip, pendingTooltipX, pendingTooltipY);
        }
    }

    private void setTooltip(List<Component> lines, int mx, int my) {
        this.pendingTooltip = lines;
        this.pendingTooltipX = mx;
        this.pendingTooltipY = my;
    }

    private void renderBookmarkTabs(GuiGraphicsExtractor gui, int mouseX, int mouseY) {
        if (book == null) return;
        for (int i = 0; i < book.chapters.size(); i++) {
            PaginatedChapter ch = book.chapters.get(i);
            boolean active = (!searchActive && i == chapterIndex);
            int tabY = bookY + TAB_START_OFFSET_Y + i * TAB_STRIDE;

            // Generous hover hitbox across protruding tab region
            boolean hovered = mouseX >= bookX - 24 && mouseX < bookX + 3 && mouseY >= tabY && mouseY < tabY + TAB_H;
            int protrude = active ? 24 : (hovered ? 21 : 18);
            int tabX = bookX - protrude;

            int colorRow = Math.floorMod(ch.def.tabColorIndex, 6);
            int col = active ? 2 : (hovered ? 1 : 0);
            int u = col * TAB_W;
            int v = colorRow * TAB_H;

            Compat.blit(gui, TEX_TABS, tabX, tabY, u, v, TAB_W, TAB_H, TAB_TEX_W, TAB_TEX_H);

            // Chapter 16x16 icon
            RcId iconId = RcId.tryParse(ch.def.iconTexture);
            if (iconId != null) {
                HandbookCompat.blitFullScaled(gui, iconId, tabX + 4, tabY + 4, 16, 16, 16, 16);
            }

            final int targetCh = i;
            hitActions.add(new HitAction(tabX, tabY, protrude + 4, TAB_H, () -> navigateTo(targetCh, 0, true)));

            if (hovered) {
                setTooltip(Collections.singletonList(Compat.literal(ch.title)), mouseX, mouseY);
            }
        }
    }

    private void renderTopChrome(GuiGraphicsExtractor gui, int mouseX, int mouseY) {
        int topY = bookY + 8;

        // Back button (left side)
        if (!history.isEmpty() && !searchActive) {
            int bx = bookX + 16;
            boolean hovered = mouseX >= bx && mouseX < bx + 14 && mouseY >= topY && mouseY < topY + 12;
            Compat.blit(gui, TEX_WIDGETS, bx, topY, hovered ? 14 : 0, 24, 14, 12, WIDGETS_TEX_W, WIDGETS_TEX_H);
            hitActions.add(new HitAction(bx, topY, 14, 12, this::navigateBack));
            if (hovered) {
                setTooltip(Collections.singletonList(Compat.translatable("handbook.wands.back")), mouseX, mouseY);
            }
        }

        // Subtle chapter title on left header
        String headerLabel = searchActive
                ? Compat.translatable("handbook.wands.search_title").getString()
                : book.chapters.get(chapterIndex).title;
        int labelX = (!history.isEmpty() && !searchActive) ? (bookX + 34) : (bookX + LEFT_PAGE_OFFSET_X);
        String clippedHeader = this.font.plainSubstrByWidth(headerLabel, 114);
        gui.text(this.font, clippedHeader, labelX, topY + 2, COLOR_MUTED, false);

        // Search toggle button (top-right of right page)
        int sx = bookX + BOOK_W - 30;
        boolean searchHover = mouseX >= sx && mouseX < sx + 14 && mouseY >= topY && mouseY < topY + 12;
        if (searchActive) {
            Compat.blit(gui, TEX_WIDGETS, sx + 1, topY, searchHover ? 68 : 56, 24, 12, 12, WIDGETS_TEX_W, WIDGETS_TEX_H);
            hitActions.add(new HitAction(sx, topY, 14, 12, () -> setSearchActive(false)));
            if (searchHover) {
                setTooltip(Collections.singletonList(Compat.translatable("handbook.wands.close_search")), mouseX, mouseY);
            }
        } else {
            Compat.blit(gui, TEX_WIDGETS, sx, topY, searchHover ? 42 : 28, 24, 14, 12, WIDGETS_TEX_W, WIDGETS_TEX_H);
            hitActions.add(new HitAction(sx, topY, 14, 12, () -> setSearchActive(true)));
            if (searchHover) {
                setTooltip(Collections.singletonList(Compat.translatable("handbook.wands.search")), mouseX, mouseY);
            }
        }
    }

    private void renderFooter(GuiGraphicsExtractor gui, PaginatedChapter ch, BookSpread spread, int mouseX, int mouseY) {
        int arrowY = bookY + BOOK_H - 22;
        int pageNumY = bookY + BOOK_H - 20;

        // Prev arrow (bottom-left)
        if (spreadIndex > 0) {
            int px = bookX + 18;
            boolean hovered = mouseX >= px && mouseX < px + 20 && mouseY >= arrowY && mouseY < arrowY + 12;
            Compat.blit(gui, TEX_WIDGETS, px, arrowY, hovered ? 20 : 0, 0, 20, 12, WIDGETS_TEX_W, WIDGETS_TEX_H);
            hitActions.add(new HitAction(px, arrowY, 20, 12, () -> turnPage(-1)));
            if (hovered) {
                setTooltip(Collections.singletonList(Compat.translatable("handbook.wands.prev_page")), mouseX, mouseY);
            }
        }

        // Next arrow (bottom-right)
        if (spreadIndex + 1 < ch.spreads.size()) {
            int nx = bookX + BOOK_W - 38;
            boolean hovered = mouseX >= nx && mouseX < nx + 20 && mouseY >= arrowY && mouseY < arrowY + 12;
            Compat.blit(gui, TEX_WIDGETS, nx, arrowY, hovered ? 20 : 0, 12, 20, 12, WIDGETS_TEX_W, WIDGETS_TEX_H);
            hitActions.add(new HitAction(nx, arrowY, 20, 12, () -> turnPage(1)));
            if (hovered) {
                setTooltip(Collections.singletonList(Compat.translatable("handbook.wands.next_page")), mouseX, mouseY);
            }
        }

        // Page numbers
        if (spread.left != null) {
            String leftNum = spread.left.pageNumber + " / " + ch.totalPages;
            int w = this.font.width(leftNum);
            gui.text(this.font, leftNum, bookX + LEFT_PAGE_OFFSET_X + (PAGE_W - w) / 2, pageNumY, COLOR_MUTED, false);
        }
        if (spread.right != null) {
            String rightNum = spread.right.pageNumber + " / " + ch.totalPages;
            int w = this.font.width(rightNum);
            gui.text(this.font, rightNum, bookX + RIGHT_PAGE_OFFSET_X + (PAGE_W - w) / 2, pageNumY, COLOR_MUTED, false);
        }
    }

    private void renderSearchView(GuiGraphicsExtractor gui, int mouseX, int mouseY) {
        int lx = bookX + LEFT_PAGE_OFFSET_X;
        int rx = bookX + RIGHT_PAGE_OFFSET_X;
        int topY = bookY + PAGE_TOP_OFFSET_Y;

        // Left page: EditBox sits at (lx, topY, 132, 14); results below it starting at topY + 20
        if (searchResults.isEmpty()) {
            String noRes = Compat.translatable("handbook.wands.no_results").getString();
            gui.text(this.font, noRes, lx, topY + 24, COLOR_MUTED, false);
            return;
        }

        int rowH = 26;
        int leftMax = 5;  // fits below EditBox (20 + 5*26 = 150 <= 166)
        int rightMax = 6; // fits full right page (6*26 = 156 <= 166)

        for (int i = 0; i < searchResults.size() && i < leftMax + rightMax; i++) {
            SearchEntry entry = searchResults.get(i);
            int ex = (i < leftMax) ? lx : rx;
            int ey = (i < leftMax) ? (topY + 20 + i * rowH) : (topY + (i - leftMax) * rowH);

            boolean hovered = mouseX >= ex - 2 && mouseX < ex + PAGE_W + 2 && mouseY >= ey && mouseY < ey + rowH - 2;
            if (hovered) {
                gui.fill(ex - 2, ey, ex + PAGE_W + 2, ey + rowH - 2, COLOR_SEARCH_ROW_HOVER);
            }
            gui.fill(ex, ey + rowH - 3, ex + PAGE_W, ey + rowH - 2, COLOR_HEADING_RULE);

            // Title (bold)
            String titleTrim = this.font.plainSubstrByWidth(entry.title, PAGE_W - 2);
            gui.text(this.font, Compat.literal(titleTrim).withStyle(ChatFormatting.BOLD),
                    ex + 1, ey + 2, hovered ? COLOR_LINK_HOVER : COLOR_LINK, false);

            // Chapter + snippet
            String sub = entry.chapterTitle + (entry.snippet.isEmpty() ? "" : " - " + entry.snippet);
            String subTrim = this.font.plainSubstrByWidth(sub, PAGE_W - 2);
            gui.text(this.font, subTrim, ex + 1, ey + 13, COLOR_MUTED, false);

            hitActions.add(new HitAction(ex - 2, ey, PAGE_W + 4, rowH - 2,
                    () -> navigateTo(entry.chapterIndex, entry.spreadIndex, true)));
        }
    }

    private void renderPage(GuiGraphicsExtractor gui, BookPage page, int pageX, int pageY, int mouseX, int mouseY) {
        int lineH = this.font.lineHeight;
        int stepH = lineH + HandbookPaginator.LINE_GAP;

        for (LayoutElement elem : page.elements) {
            int ey = pageY + elem.y();

            if (elem instanceof HeadingElement he) {
                int yCursor = ey;
                for (String line : he.lines) {
                    MutableComponent comp = Compat.literal(line).withStyle(ChatFormatting.BOLD);
                    gui.text(this.font, comp, pageX, yCursor, COLOR_HEADING, false);
                    yCursor += stepH;
                }
                if (he.level == 1) {
                    gui.fill(pageX, yCursor, pageX + PAGE_W, yCursor + 1, COLOR_HEADING_RULE);
                }
            } else if (elem instanceof RichLinesElement rle) {
                int baseX = pageX + rle.indentPx;
                int contentY = ey;
                if (rle.isCallout) {
                    gui.fill(baseX, ey, pageX + PAGE_W, ey + rle.height, COLOR_CALLOUT_BG);
                    gui.fill(baseX, ey, baseX + 2, ey + rle.height, COLOR_CALLOUT_BAR);
                    baseX += 5;
                    contentY += 2;
                }
                if (!rle.bulletPrefix.isEmpty()) {
                    gui.text(this.font, rle.bulletPrefix, baseX, contentY, COLOR_HEADING, false);
                    baseX += this.font.width(rle.bulletPrefix + " ") + 1;
                }
                int ly = contentY;
                for (MeasuredLine line : rle.lines) {
                    renderMeasuredLine(gui, line, baseX, ly, mouseX, mouseY);
                    ly += line.height;
                }
            } else if (elem instanceof ImageElement ie) {
                int ix = pageX + ie.drawX;
                int iy = ey + 2;
                gui.fill(ix - 1, iy - 1, ix + ie.drawW + 1, iy + ie.drawH + 1, COLOR_IMG_FRAME);
                RcId texId = RcId.tryParse(ie.textureId);
                boolean drawn = imageCache.render(gui, texId, ix, iy, ie.drawW, ie.drawH);
                if (!drawn) {
                    gui.fill(ix, iy, ix + ie.drawW, iy + ie.drawH, 0x337A5E3E);
                    String missing = Compat.translatable("handbook.wands.missing_image").getString();
                    int mw = this.font.width(missing);
                    gui.text(this.font, missing, ix + (ie.drawW - mw) / 2, iy + (ie.drawH - lineH) / 2, COLOR_MUTED, false);
                }

                // Interactive play/pause toggle on hover for animated WebP images
                if (texId != null && imageCache.isAnimated(texId)) {
                    boolean hovered = mouseX >= ix && mouseX < ix + ie.drawW && mouseY >= iy && mouseY < iy + ie.drawH;
                    hitActions.add(new HitAction(ix, iy, ie.drawW, ie.drawH, () -> imageCache.togglePause(texId)));
                    if (hovered || imageCache.isPaused(texId)) {
                        int badgeU = imageCache.isPaused(texId) ? 80 : 90;
                        Compat.blit(gui, TEX_WIDGETS, ix + ie.drawW - 12, iy + 2, badgeU, 24, 10, 10, WIDGETS_TEX_W, WIDGETS_TEX_H);
                    }
                    if (hovered) {
                        setTooltip(Collections.singletonList(
                                Compat.translatable(imageCache.isPaused(texId)
                                        ? "handbook.wands.anim_resume"
                                        : "handbook.wands.anim_pause")), mouseX, mouseY);
                    }
                }

                int cy = iy + ie.drawH + 3;
                for (String cap : ie.captionLines) {
                    int cw = this.font.width(cap);
                    gui.text(this.font, Compat.literal(cap).withStyle(ChatFormatting.ITALIC),
                            pageX + (PAGE_W - cw) / 2, cy, COLOR_MUTED, false);
                    cy += stepH;
                }
            } else if (elem instanceof TableElement te) {
                renderTable(gui, te, pageX, ey, mouseX, mouseY);
            } else if (elem instanceof RecipeElement re) {
                renderRecipe(gui, re, pageX, ey, mouseX, mouseY);
            } else if (elem instanceof ModeGridElement mge) {
                renderModeGrid(gui, mge, pageX, ey, mouseX, mouseY);
            } else if (elem instanceof SpotlightElement se) {
                renderSpotlight(gui, se, pageX, ey, mouseX, mouseY);
            }
        }
    }

    private void renderMeasuredLine(GuiGraphicsExtractor gui, MeasuredLine line, int startX, int y,
                                    int mouseX, int mouseY) {
        int lineH = this.font.lineHeight;
        for (PositionedSpan ps : line.spans) {
            int sx = startX + ps.x;
            Span s = ps.span;
            switch (s.kind) {
                case KEY_BADGE: {
                    int bw = ps.width - 2;
                    int bx = sx + 1;
                    int by = y - 1;
                    int bh = lineH + 1;
                    boolean unbound = Compat.translatable("handbook.wands.unbound").getString().equalsIgnoreCase(s.text);
                    gui.fill(bx, by, bx + bw, by + bh, COLOR_KEY_BORDER);
                    gui.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, COLOR_KEY_BG);
                    gui.fill(bx + 1, by + bh - 2, bx + bw - 1, by + bh - 1, COLOR_KEY_SHADOW);
                    gui.text(this.font, s.text, bx + HandbookPaginator.KEY_BADGE_PAD_X, y,
                            unbound ? COLOR_KEY_UNBOUND_TEXT : COLOR_KEY_TEXT, false);
                    if (unbound && mouseX >= bx && mouseX < bx + bw && mouseY >= by && mouseY < by + bh) {
                        setTooltip(Collections.singletonList(Compat.translatable("handbook.wands.unbound_tip")), mouseX, mouseY);
                    }
                    break;
                }
                case CODE: {
                    gui.fill(sx, y - 1, sx + ps.width, y + lineH, COLOR_CODE_BG);
                    gui.text(this.font, s.text, sx + HandbookPaginator.CODE_PAD_X, y, COLOR_CODE_TEXT, false);
                    break;
                }
                case INLINE_ITEM: {
                    Item item = Compat.getItemById(s.target);
                    if (item != null && item != Items.AIR) {
                        ItemStack stack = new ItemStack(item);
                        HandbookCompat.renderScaledItem(gui, stack, sx, y - 1, 0.625f);
                        if (mouseX >= sx && mouseX < sx + ps.width && mouseY >= y - 1 && mouseY < y + lineH + 1) {
                            setTooltip(Collections.singletonList(stack.getHoverName()), mouseX, mouseY);
                        }
                    }
                    gui.text(this.font, s.text, sx + HandbookPaginator.INLINE_ITEM_ICON_W, y, COLOR_HEADING, false);
                    break;
                }
                case LINK: {
                    boolean hovered = mouseX >= sx && mouseX < sx + ps.width && mouseY >= y - 1 && mouseY < y + lineH + 1;
                    MutableComponent comp = formatSpan(s);
                    gui.text(this.font, comp, sx, y, hovered ? COLOR_LINK_HOVER : COLOR_LINK, false);
                    if (hovered) {
                        gui.fill(sx, y + lineH - 1, sx + ps.width, y + lineH, COLOR_LINK_HOVER);
                    }
                    final String dest = s.target;
                    hitActions.add(new HitAction(sx, y - 1, ps.width, lineH + 2, () -> {
                        AnchorTarget target = book.resolveLink(chapterIndex, dest);
                        if (target != null) {
                            navigateTo(target.chapterIndex, target.spreadIndex, true);
                        }
                    }));
                    break;
                }
                default: {
                    gui.text(this.font, formatSpan(s), sx, y, COLOR_BODY, false);
                    break;
                }
            }
        }
    }

    private MutableComponent formatSpan(Span s) {
        MutableComponent comp = Compat.literal(s.text);
        if (s.bold) comp = comp.withStyle(ChatFormatting.BOLD);
        if (s.italic) comp = comp.withStyle(ChatFormatting.ITALIC);
        return comp;
    }

    private void renderTable(GuiGraphicsExtractor gui, TableElement te, int pageX, int startY,
                             int mouseX, int mouseY) {
        int ry = startY;
        int cellPadX = 3;
        int cellPadY = 2;

        // Top border
        gui.fill(pageX, ry, pageX + PAGE_W, ry + 1, COLOR_TABLE_GRID);

        int bodyIndex = 0;
        for (TableRowLayout row : te.rows) {
            if (row.isHeader) {
                gui.fill(pageX, ry, pageX + PAGE_W, ry + row.height, COLOR_TABLE_HEADER_BG);
            } else {
                if ((bodyIndex & 1) == 1) {
                    gui.fill(pageX, ry, pageX + PAGE_W, ry + row.height, COLOR_TABLE_ROW_ALT);
                }
                bodyIndex++;
            }

            int cx = pageX;
            for (int c = 0; c < te.colWidths.length; c++) {
                int cw = te.colWidths[c];
                if (c > 0) {
                    gui.fill(cx, ry, cx + 1, ry + row.height, COLOR_TABLE_GRID);
                }
                if (c < row.cells.size()) {
                    int ly = ry + cellPadY;
                    for (MeasuredLine line : row.cells.get(c)) {
                        renderMeasuredLine(gui, line, cx + cellPadX, ly, mouseX, mouseY);
                        ly += line.height;
                    }
                }
                cx += cw;
            }
            ry += row.height;
            gui.fill(pageX, ry, pageX + PAGE_W, ry + 1, COLOR_TABLE_GRID);
        }
    }

    private void renderRecipe(GuiGraphicsExtractor gui, RecipeElement re, int pageX, int startY,
                              int mouseX, int mouseY) {
        int stepH = this.font.lineHeight + HandbookPaginator.LINE_GAP;
        int y = startY;

        if (!re.title.isEmpty()) {
            int tw = this.font.width(re.title);
            gui.text(this.font, Compat.literal(re.title).withStyle(ChatFormatting.BOLD),
                    pageX + (PAGE_W - tw) / 2, y, COLOR_HEADING, false);
            y += stepH + 1;
        }

        int cardX = pageX + (PAGE_W - RECIPE_TEX_W) / 2;
        int cardY = y + 2;
        Compat.blit(gui, TEX_WIDGETS, cardX, cardY, RECIPE_TEX_U, RECIPE_TEX_V,
                RECIPE_TEX_W, RECIPE_TEX_H, WIDGETS_TEX_W, WIDGETS_TEX_H);

        RecipeDef def = book.recipes.get(re.recipeId);
        if (def == null) {
            String miss = Compat.translatable("handbook.wands.missing_recipe", re.recipeId).getString();
            gui.text(this.font, this.font.plainSubstrByWidth(miss, PAGE_W), pageX, cardY + 24, COLOR_MUTED, false);
            return;
        }

        long cycleTick = HandbookImageCache.monotonicMillis() / 1200L;

        // 3x3 ingredient slots (inside widgets.png recipe frame: origin (3, 2), stride 18)
        for (int s = 0; s < Math.min(9, def.slots.size()); s++) {
            List<String> candidates = def.slots.get(s);
            if (candidates.isEmpty()) continue;
            String itemId = candidates.get((int) (cycleTick % candidates.size()));
            Item item = Compat.getItemById(itemId);
            if (item == null || item == Items.AIR) continue;

            int col = s % 3;
            int row = s / 3;
            int ix = cardX + 4 + col * 18;
            int iy = cardY + 3 + row * 18;
            ItemStack stack = new ItemStack(item);
            gui.item(stack, ix, iy);

            if (mouseX >= ix - 1 && mouseX < ix + 17 && mouseY >= iy - 1 && mouseY < iy + 17) {
                setTooltip(Collections.singletonList(stack.getHoverName()), mouseX, mouseY);
            }
        }

        // Output slot (inside widgets.png recipe frame: output slot inner icon at (91, 21))
        Item outItem = Compat.getItemById(def.outputItem);
        if (outItem != null && outItem != Items.AIR) {
            int ox = cardX + 91;
            int oy = cardY + 21;
            ItemStack outStack = new ItemStack(outItem, def.outputCount);
            gui.item(outStack, ox, oy);
            if (def.outputCount > 1) {
                String countStr = String.valueOf(def.outputCount);
                gui.text(this.font, countStr, ox + 17 - this.font.width(countStr), oy + 9, 0xFFFFFFFF, true);
            }
            if (mouseX >= ox - 2 && mouseX < ox + 18 && mouseY >= oy - 2 && mouseY < oy + 18) {
                setTooltip(Collections.singletonList(outStack.getHoverName()), mouseX, mouseY);
            }
        }
    }

    private void renderModeGrid(GuiGraphicsExtractor gui, ModeGridElement mge, int pageX, int startY,
                                int mouseX, int mouseY) {
        for (int i = 0; i < mge.entries.size(); i++) {
            ModeGridEntry entry = mge.entries.get(i);
            int col = i % mge.cols;
            int row = i / mge.cols;
            int tx = pageX + col * (mge.tileW + mge.gap);
            int ty = startY + row * (mge.tileH + mge.gap);

            boolean hovered = mouseX >= tx && mouseX < tx + mge.tileW && mouseY >= ty && mouseY < ty + mge.tileH;
            int border = hovered ? COLOR_TILE_BORDER_HOVER : COLOR_TILE_BORDER;
            int bg = hovered ? COLOR_TILE_HOVER : COLOR_TILE_BG;

            gui.fill(tx, ty, tx + mge.tileW, ty + mge.tileH, border);
            gui.fill(tx + 1, ty + 1, tx + mge.tileW - 1, ty + mge.tileH - 1, bg);

            RcId iconId = RcId.tryParse(entry.iconTexture);
            if (iconId != null) {
                int iconX = tx + (mge.tileW - 14) / 2;
                int iconY = ty + 3;
                HandbookCompat.blitFullScaled(gui, iconId, iconX, iconY, 14, 14, 16, 16);
            }

            String label = this.font.plainSubstrByWidth(entry.label, mge.tileW - 4);
            int lw = this.font.width(label);
            gui.text(this.font, label, tx + (mge.tileW - lw) / 2, ty + mge.tileH - 10,
                    hovered ? COLOR_HEADING : COLOR_BODY, false);

            final String link = entry.targetLink;
            hitActions.add(new HitAction(tx, ty, mge.tileW, mge.tileH, () -> {
                AnchorTarget target = book.resolveLink(chapterIndex, link);
                if (target != null) {
                    navigateTo(target.chapterIndex, target.spreadIndex, true);
                }
            }));

            if (hovered) {
                setTooltip(Collections.singletonList(Compat.literal(entry.label)), mouseX, mouseY);
            }
        }
    }

    private void renderSpotlight(GuiGraphicsExtractor gui, SpotlightElement se, int pageX, int startY,
                                 int mouseX, int mouseY) {
        int stepH = this.font.lineHeight + HandbookPaginator.LINE_GAP;
        gui.fill(pageX, startY, pageX + PAGE_W, startY + se.height, COLOR_TILE_BORDER);
        gui.fill(pageX + 1, startY + 1, pageX + PAGE_W - 1, startY + se.height - 1, COLOR_TILE_BG);

        // Icon box
        int ix = pageX + 5;
        int iy = startY + (se.height - 16) / 2;
        Item item = Compat.getItemById(se.itemId);
        if (item != null && item != Items.AIR) {
            ItemStack stack = new ItemStack(item);
            gui.item(stack, ix, iy);
            if (mouseX >= ix - 2 && mouseX < ix + 18 && mouseY >= iy - 2 && mouseY < iy + 18) {
                setTooltip(Collections.singletonList(stack.getHoverName()), mouseX, mouseY);
            }
        }

        int tx = pageX + 26;
        int ty = startY + 4;
        String titleStr = this.font.plainSubstrByWidth(se.title, PAGE_W - 30);
        gui.text(this.font, Compat.literal(titleStr).withStyle(ChatFormatting.BOLD), tx, ty, COLOR_HEADING, false);
        ty += stepH;
        for (String sub : se.subtitleLines) {
            gui.text(this.font, sub, tx, ty, COLOR_MUTED, false);
            ty += stepH;
        }
    }

    private void updateCursor(GuiGraphicsExtractor gui, int mouseX, int mouseY) {
        boolean overInteractive = false;
        for (HitAction act : hitActions) {
            if (act.contains(mouseX, mouseY)) {
                overInteractive = true;
                break;
            }
        }
        //?if >= 26.4 {
        /*if (overInteractive) {
            gui.requestCursor(com.mojang.blaze3d.platform.cursor.CursorTypes.POINTING_HAND);
        }
        *///?} else {
        if (overInteractive != cursorIsHand) {
            cursorIsHand = overInteractive;
            HandbookCompat.setHandCursor(overInteractive);
        }
        //?}
    }

    // ===== Input Handling =====

    @Override
    //?if >= 1.21.11 {
    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        int mouseX = (int) mouseButtonEvent.x();
        int mouseY = (int) mouseButtonEvent.y();
        int button = Compat.mouseButton(mouseButtonEvent.button());
    //?} else {
    /*public boolean mouseClicked(double dMouseX, double dMouseY, int button) {
        int mouseX = (int) dMouseX;
        int mouseY = (int) dMouseY;
    *///?}
        if (searchActive && searchBox != null) {
            int sx = searchBox.getX();
            int sy = searchBox.getY();
            if (mouseX >= sx && mouseX < sx + searchBox.getWidth() && mouseY >= sy && mouseY < sy + searchBox.getHeight()) {
                if (button == 1) {
                    searchBox.setValue("");
                }
                this.setFocused(searchBox);
                searchBox.setFocused(true);
                //?if >= 1.21.11 {
                searchBox.mouseClicked(mouseButtonEvent, bl);
                //?} else {
                /*searchBox.mouseClicked(dMouseX, dMouseY, button);
                *///?}
                return true;
            }
        }

        if (button == 0) {
            // Check interactive targets in reverse draw order
            for (int i = hitActions.size() - 1; i >= 0; i--) {
                HitAction act = hitActions.get(i);
                if (act.contains(mouseX, mouseY)) {
                    act.onClick.run();
                    return true;
                }
            }
        } else if (button == 3 || button == 1) {
            // Mouse back button (or right-click outside search box) navigates back if history exists
            if (!history.isEmpty() && !searchActive) {
                navigateBack();
                return true;
            }
        }

        return super.mouseClicked(
                //?if >= 1.21.11 {
                mouseButtonEvent, bl
                //?} else {
                /*dMouseX, dMouseY, button
                *///?}
        );
    }

    //?if >= 1.20.2 {
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!searchActive) {
            if (scrollY < 0) {
                turnPage(1);
                return true;
            } else if (scrollY > 0) {
                turnPage(-1);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
    //?} else {
    /*@Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (!searchActive) {
            if (scrollY < 0) {
                turnPage(1);
                return true;
            } else if (scrollY > 0) {
                turnPage(-1);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollY);
    }
    *///?}

    @Override
    //?if >= 1.21.11 {
    public boolean keyPressed(KeyEvent keyEvent) {
        int keyCode = keyEvent.key();
        if (searchActive && searchBox != null) {
            if (keyCode == Compat.KEY_ESCAPE) {
                setSearchActive(false);
                return true;
            }
            if ((keyCode == Compat.KEY_ENTER || keyCode == Compat.KEY_KP_ENTER) && !searchResults.isEmpty()) {
                SearchEntry first = searchResults.get(0);
                navigateTo(first.chapterIndex, first.spreadIndex, true);
                return true;
            }
            if (searchBox.isFocused()) {
                searchBox.keyPressed(keyEvent);
                return true;
            }
        }
        if (Compat.hasControlDown() && keyCode == HandbookCompat.KEY_F) {
            setSearchActive(!searchActive);
            return true;
        }
        if (keyCode == Compat.KEY_ESCAPE
                || (WandsModClient.handbook_km != null && WandsModClient.handbook_km.matches(keyEvent))) {
            onClose();
            return true;
        }
        if (keyCode == HandbookCompat.KEY_LEFT || keyCode == HandbookCompat.KEY_PAGE_UP) {
            turnPage(-1);
            return true;
        }
        if (keyCode == HandbookCompat.KEY_RIGHT || keyCode == HandbookCompat.KEY_PAGE_DOWN) {
            turnPage(1);
            return true;
        }
        if (keyCode == HandbookCompat.KEY_BACKSPACE && !history.isEmpty()) {
            navigateBack();
            return true;
        }
        return super.keyPressed(keyEvent);
    }
    //?} else {
    /*public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchActive && searchBox != null) {
            if (keyCode == Compat.KEY_ESCAPE) {
                setSearchActive(false);
                return true;
            }
            if ((keyCode == Compat.KEY_ENTER || keyCode == Compat.KEY_KP_ENTER) && !searchResults.isEmpty()) {
                SearchEntry first = searchResults.get(0);
                navigateTo(first.chapterIndex, first.spreadIndex, true);
                return true;
            }
            if (searchBox.isFocused()) {
                searchBox.keyPressed(keyCode, scanCode, modifiers);
                return true;
            }
        }
        if (Compat.hasControlDown() && keyCode == HandbookCompat.KEY_F) {
            setSearchActive(!searchActive);
            return true;
        }
        if (keyCode == Compat.KEY_ESCAPE
                || (WandsModClient.handbook_km != null && WandsModClient.handbook_km.matches(keyCode, scanCode))) {
            onClose();
            return true;
        }
        if (keyCode == HandbookCompat.KEY_LEFT || keyCode == HandbookCompat.KEY_PAGE_UP) {
            turnPage(-1);
            return true;
        }
        if (keyCode == HandbookCompat.KEY_RIGHT || keyCode == HandbookCompat.KEY_PAGE_DOWN) {
            turnPage(1);
            return true;
        }
        if (keyCode == HandbookCompat.KEY_BACKSPACE && !history.isEmpty()) {
            navigateBack();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    *///?}

    @Override
    //?if >= 1.21.11 {
    public boolean charTyped(CharacterEvent charEvent) {
        if (searchActive && searchBox != null && searchBox.isFocused()) {
            return searchBox.charTyped(charEvent);
        }
        return super.charTyped(charEvent);
    }
    //?} else {
    /*public boolean charTyped(char codePoint, int modifiers) {
        if (searchActive && searchBox != null && searchBox.isFocused()) {
            return searchBox.charTyped(codePoint, modifiers);
        }
        return super.charTyped(codePoint, modifiers);
    }
    *///?}
}
