// not rat bro XD
package me.ksyz.accountmanager.gui;

import com.snipinko.SnipinkoConfig;
import me.ksyz.accountmanager.AccountManager;
import me.ksyz.accountmanager.alts.Alt;
import me.ksyz.accountmanager.alts.AltGUI;
import me.ksyz.accountmanager.auth.Account;
import me.ksyz.accountmanager.auth.MicrosoftAuth;
import me.ksyz.accountmanager.auth.SessionManager;
import me.ksyz.accountmanager.utils.Notification;
import myau.util.RoundedUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.lang3.RandomStringUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Uzi-style Alt Manager — replaces GuiAccountManager.
 *
 * Layout:
 *   Left sidebar  (120 px) — header, current user, buttons
 *   Right area              — scrollable grid of alt cards
 *
 * Each alt card is 150 × 50, drawn by AltGUI.
 */
public class AltManagerScreen extends GuiScreen {

    // ── State ─────────────────────────────────────────────────────────────
    private static final ArrayList<Alt> alts = new ArrayList<>();

    private final GuiScreen previousScreen;

    /** Card currently hovered (-1 = none). */
    private int hoveredIdx = -1;
    /** Card currently selected (-1 = none). */
    private int selectedIdx = -1;

    /** Scroll offset in pixels for the right grid area. */
    private int scrollY = 0;

    // Search
    private String searchQuery = "";
    private boolean searchFocused = false;

    // Status / notification banner
    private Notification notification = null;

    // Microsoft auth task
    private String authState = null;
    private ExecutorService executor = null;
    private CompletableFuture<Void> authTask = null;
    private boolean authInProgress = false;

    // ── Layout constants ───────────────────────────────────────────────────
    private static final int SIDEBAR_W  = 120;
    private static final int CARD_W     = AltGUI.W;   // 150
    private static final int CARD_H     = AltGUI.H;   // 50
    private static final int CARD_GAP   = 8;
    private static final int GRID_PAD   = 10;
    private static final int TITLE_H    = 14;
    private static final int ROW_H      = 14;
    private static final int BTN_H      = 16;
    private static final int BTN_W      = 96;

    // ── Sidebar button Y positions (set in initGui) ───────────────────────
    private int btnAddY, btnDeleteY, btnCloseY, btnMsAuthY;
    private int searchBarY;

    public AltManagerScreen(GuiScreen previousScreen) {
        this.previousScreen = previousScreen;
    }

    public AltManagerScreen(GuiScreen previousScreen, Notification notification) {
        this.previousScreen = previousScreen;
        this.notification   = notification;
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────

    @Override
    public void initGui() {
        AccountManager.load();
        syncAlts();
        Keyboard.enableRepeatEvents(true);

        // Sidebar button layout — spaced from top
        int sy = 30;
        searchBarY = sy;        sy += BTN_H + 6;
        btnAddY    = sy;        sy += BTN_H + 4;
        btnMsAuthY = sy;        sy += BTN_H + 4;
        btnDeleteY = sy;        sy += BTN_H + 4;
        btnCloseY  = sy;
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        cancelAuth();
    }

    // ── Sync alts list from AccountManager ────────────────────────────────

    private void syncAlts() {
        alts.clear();
        for (Account acc : AccountManager.accounts) {
            alts.add(new Alt(acc));
        }
    }

    // ── Rendering ─────────────────────────────────────────────────────────

    @Override
    public void drawScreen(int mx, int my, float pt) {
        int theme = SnipinkoConfig.theme.argb(0xFF);

        // Dim background
        drawRect(0, 0, width, height, 0xAA000000);

        // ── Sidebar ──────────────────────────────────────────────────────
        drawSidebar(mx, my, theme);

        // ── Right grid area ───────────────────────────────────────────────
        drawGrid(mx, my, theme);

        // ── Notification banner ───────────────────────────────────────────
        if (notification != null && !notification.isExpired()) {
            drawNotification(theme);
        }

        super.drawScreen(mx, my, pt);
    }

    private void drawSidebar(int mx, int my, int theme) {
        boolean rounded = "glass".equals(SnipinkoConfig.guiStyle);

        // Sidebar background
        int bgColor = rounded ? 0xAA000000 : 0xFF0D0D0D;
        if (rounded) RoundedUtils.drawRoundedRect(0, 0, SIDEBAR_W, height, 0f, bgColor);
        else         drawRect(0, 0, SIDEBAR_W, height, bgColor);

        // Left theme accent line
        drawRect(0, 0, 2, height, theme);

        // Title
        drawRect(0, 0, SIDEBAR_W, TITLE_H + 4, themeBodyColor(theme));
        drawRect(0, 0, SIDEBAR_W, TITLE_H + 4, (0x14 << 24) | (theme & 0x00FFFFFF));
        fontRendererObj.drawStringWithShadow("Alt Manager", 8, 4, -1);

        // Current user
        String user = "\u00a77" + mc.getSession().getUsername();
        fontRendererObj.drawString(user, 8, TITLE_H + 8, -1);

        // ── Search bar ────────────────────────────────────────────────────
        int sbx1 = 8, sbx2 = SIDEBAR_W - 8;
        int sby1 = searchBarY, sby2 = searchBarY + BTN_H;
        int sbBg = searchFocused ? 0xFF1A1A1A : 0xFF141414;
        drawRect(sbx1, sby1, sbx2, sby2, sbBg);
        drawRect(sbx1, sby1, sbx2, sby1 + 1, searchFocused ? theme : 0xFF333333); // top line
        String placeholder = searchQuery.isEmpty() ? "\u00a78search..." : searchQuery + (searchFocused ? "\u00a7f|" : "");
        fontRendererObj.drawString(placeholder, sbx1 + 3, sby1 + 4, searchQuery.isEmpty() ? 0xFF555555 : -1);

        // ── Buttons ───────────────────────────────────────────────────────
        drawButton(8, btnAddY,    BTN_W, BTN_H, "Add (MS Auth)", false, mx, my, theme);
        drawButton(8, btnDeleteY, BTN_W, BTN_H, "Delete",        selectedIdx < 0, mx, my, theme);
        drawButton(8, btnCloseY,  BTN_W, BTN_H, "Close",         false, mx, my, theme);

        // Auth progress label
        if (authInProgress && authTask != null && !authTask.isDone()) {
            fontRendererObj.drawString("\u00a76Authenticating...", 8, btnMsAuthY + 4, -1);
        } else {
            drawButton(8, btnMsAuthY, BTN_W, BTN_H, "Refresh Login", selectedIdx < 0 || authInProgress, mx, my, theme);
        }

        // Alt count
        String countStr = "\u00a77" + filteredAlts().size() + " alt" + (filteredAlts().size() != 1 ? "s" : "");
        fontRendererObj.drawString(countStr, 8, height - 10, -1);
    }

    private void drawGrid(int mx, int my, int theme) {
        int areaX = SIDEBAR_W + GRID_PAD;
        int areaW = width - SIDEBAR_W - GRID_PAD * 2;
        int areaY = GRID_PAD;
        int areaH = height - GRID_PAD * 2;

        // Clip — use scissor to confine cards to the grid area
        ScaledResolution sr = new ScaledResolution(mc);
        int sf = sr.getScaleFactor();
        GL11.glScissor(
            areaX * sf,
            (height - areaY - areaH) * sf,
            areaW * sf,
            areaH * sf
        );
        GL11.glEnable(GL11.GL_SCISSOR_TEST);

        List<Alt> visible = filteredAlts();
        int cols = Math.max(1, (areaW) / (CARD_W + CARD_GAP));

        hoveredIdx = -1;
        for (int i = 0; i < visible.size(); i++) {
            int col = i % cols;
            int row = i / cols;
            float cx = areaX + col * (CARD_W + CARD_GAP);
            float cy = areaY + row * (CARD_H + CARD_GAP) - scrollY;

            // Skip if outside clipped area
            if (cy + CARD_H < areaY || cy > areaY + areaH) continue;

            Alt alt = visible.get(i);
            boolean hov = mx >= cx && mx < cx + CARD_W && my >= cy && my < cy + CARD_H;
            boolean sel = (i == selectedIdx);

            if (hov) hoveredIdx = i;

            alt.getAltGUI().drawAlt(alt, cx, cy, hov);

            // Selected highlight — extra outline
            if (sel) {
                drawOutline(cx, cy, CARD_W, CARD_H, theme);
            }
        }

        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        // Empty state
        if (visible.isEmpty()) {
            String msg = searchQuery.isEmpty()
                ? "\u00a77No alts saved. Click \u00a7fAdd (MS Auth)\u00a77 to add one."
                : "\u00a77No results for \u00a7f\"" + searchQuery + "\"";
            int tw = fontRendererObj.getStringWidth(msg);
            fontRendererObj.drawStringWithShadow(msg,
                areaX + (areaW - tw) / 2f,
                areaY + areaH / 2f - fontRendererObj.FONT_HEIGHT / 2f,
                -1);
        }
    }

    private void drawNotification(int theme) {
        String msg  = notification.getMessage();
        int    tw   = fontRendererObj.getStringWidth(msg);
        int    nx   = width / 2 - tw / 2 - 6;
        int    nw   = tw + 12;
        int    nh   = fontRendererObj.FONT_HEIGHT + 6;
        int    ny   = height - nh - 6;

        boolean rounded = "glass".equals(SnipinkoConfig.guiStyle);
        int bg = 0xCC111111;
        if (rounded) RoundedUtils.drawRoundedRect(nx, ny, nw, nh, 3f, bg);
        else         drawRect(nx, ny, nx + nw, ny + nh, bg);
        drawRect(nx, ny, nx + 2, ny + nh, theme);

        fontRendererObj.drawStringWithShadow(msg, nx + 6, ny + 3, -1);
    }

    // ── Button helpers ────────────────────────────────────────────────────

    private void drawButton(int x, int y, int w, int h, String label, boolean disabled, int mx, int my, int theme) {
        boolean hov    = !disabled && mx >= x && mx < x + w && my >= y && my < y + h;
        int     bg     = disabled ? 0xFF0A0A0A : (hov ? themeBodyColor(theme) : 0xFF141414);
        int     border = disabled ? 0xFF222222 : (hov ? theme : 0xFF333333);
        int     text   = disabled ? 0xFF555555 : -1;

        boolean rounded = "glass".equals(SnipinkoConfig.guiStyle);
        if (rounded) RoundedUtils.drawRoundedRect(x, y, w, h, 3f, bg);
        else         drawRect(x, y, x + w, y + h, bg);

        // Single-pixel top border as accent
        drawRect(x, y, x + w, y + 1, border);

        int lw = fontRendererObj.getStringWidth(label);
        fontRendererObj.drawStringWithShadow(label, x + (w - lw) / 2f, y + (h - fontRendererObj.FONT_HEIGHT) / 2f, text);
    }

    private boolean isButtonHovered(int bx, int by, int bw, int bh, int mx, int my) {
        return mx >= bx && mx < bx + bw && my >= by && my < by + bh;
    }

    private void drawOutline(float x, float y, int w, int h, int color) {
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >>  8) & 0xFF) / 255f;
        float b = ( color        & 0xFF) / 255f;
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();
        GL11.glColor4f(r, g, b, 0.9f);
        GL11.glLineWidth(1.5f);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        GL11.glVertex2f(x,     y);
        GL11.glVertex2f(x + w, y);
        GL11.glVertex2f(x + w, y + h);
        GL11.glVertex2f(x,     y + h);
        GL11.glEnd();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.resetColor();
    }

    // ── Input ─────────────────────────────────────────────────────────────

    @Override
    protected void mouseClicked(int mx, int my, int btn) throws IOException {
        super.mouseClicked(mx, my, btn);

        // Search bar click
        int sbx1 = 8, sbx2 = SIDEBAR_W - 8;
        searchFocused = mx >= sbx1 && mx < sbx2 && my >= searchBarY && my < searchBarY + BTN_H;

        // Sidebar buttons
        if (isButtonHovered(8, btnAddY,    BTN_W, BTN_H, mx, my)) { startMsAuth(); return; }
        if (isButtonHovered(8, btnCloseY,  BTN_W, BTN_H, mx, my)) { mc.displayGuiScreen(previousScreen); return; }
        if (isButtonHovered(8, btnDeleteY, BTN_W, BTN_H, mx, my) && selectedIdx >= 0) {
            deleteSelected(); return;
        }
        if (isButtonHovered(8, btnMsAuthY, BTN_W, BTN_H, mx, my) && selectedIdx >= 0 && !authInProgress) {
            refreshLogin(); return;
        }

        // Grid clicks
        int areaX = SIDEBAR_W + GRID_PAD;
        int areaW = width - SIDEBAR_W - GRID_PAD * 2;
        int areaY = GRID_PAD;
        int cols  = Math.max(1, areaW / (CARD_W + CARD_GAP));

        List<Alt> visible = filteredAlts();
        for (int i = 0; i < visible.size(); i++) {
            int   col = i % cols;
            int   row = i / cols;
            float cx  = areaX + col * (CARD_W + CARD_GAP);
            float cy  = areaY + row * (CARD_H + CARD_GAP) - scrollY;

            if (mx >= cx && mx < cx + CARD_W && my >= cy && my < cy + CARD_H) {
                // ALT+click = instant login
                if (Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU)) {
                    loginAlt(visible.get(i));
                    selectedIdx = -1;
                    return;
                }
                // Normal click behavior
                if (selectedIdx == i) {
                    // Double-click-style: click already selected → login immediately
                    loginAlt(visible.get(i));
                    selectedIdx = -1;
                } else {
                    selectedIdx = i;
                }
                return;
            }
        }

        // Clicked blank space — deselect
        if (mx > SIDEBAR_W) selectedIdx = -1;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int scroll = Mouse.getEventDWheel();
        if (scroll != 0) {
            scrollY -= (scroll > 0 ? 1 : -1) * (CARD_H + CARD_GAP);
            scrollY  = Math.max(0, scrollY);
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE) {
            if (searchFocused && !searchQuery.isEmpty()) {
                searchQuery   = "";
                searchFocused = false;
            } else {
                mc.displayGuiScreen(previousScreen);
            }
            return;
        }

        if (key == Keyboard.KEY_RETURN && selectedIdx >= 0) {
            List<Alt> visible = filteredAlts();
            if (selectedIdx < visible.size()) loginAlt(visible.get(selectedIdx));
            return;
        }

        if (key == Keyboard.KEY_DELETE && selectedIdx >= 0) {
            deleteSelected();
            return;
        }

        if (searchFocused) {
            if (key == Keyboard.KEY_BACK) {
                if (!searchQuery.isEmpty())
                    searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
            } else if (c >= 32) {
                searchQuery += c;
            }
            selectedIdx = -1;
            scrollY     = 0;
        }
    }

    // ── Alt operations ────────────────────────────────────────────────────

    private void loginAlt(Alt alt) {
        // Find the matching Account and run login
        for (int i = 0; i < AccountManager.accounts.size(); i++) {
            Account acc = AccountManager.accounts.get(i);
            if (acc.getUsername().equals(alt.getName())) {
                // Direct session set (access token may already be valid)
                net.minecraft.util.Session session = new net.minecraft.util.Session(
                    acc.getUsername(), "", acc.getAccessToken(), "mojang"
                );
                SessionManager.set(session);
                notification = new me.ksyz.accountmanager.utils.Notification(
                    "\u00a7aLogged in as \u00a7f" + acc.getUsername(), 4000L
                );
                return;
            }
        }
    }

    private void deleteSelected() {
        List<Alt> visible = filteredAlts();
        if (selectedIdx < 0 || selectedIdx >= visible.size()) return;
        Alt target = visible.get(selectedIdx);

        // Remove from AccountManager
        AccountManager.accounts.removeIf(a -> a.getUsername().equals(target.getName()));
        AccountManager.save();
        syncAlts();
        selectedIdx = -1;
    }

    private void refreshLogin() {
        List<Alt> visible = filteredAlts();
        if (selectedIdx < 0 || selectedIdx >= visible.size()) return;
        Alt alt = visible.get(selectedIdx);

        Account account = null;
        for (Account acc : AccountManager.accounts) {
            if (acc.getUsername().equals(alt.getName())) { account = acc; break; }
        }
        if (account == null) return;

        final Account finalAcc = account;
        final String  username = alt.getName();
        authInProgress = true;
        if (executor == null) executor = Executors.newSingleThreadExecutor();

        AtomicReference<String> refreshToken = new AtomicReference<>("");
        AtomicReference<String> accessToken  = new AtomicReference<>("");

        notification = new Notification("\u00a77Refreshing tokens for " + username + "...", -1L);

        authTask = MicrosoftAuth.refreshMSAccessTokens(finalAcc.getRefreshToken(), executor)
            .thenComposeAsync(msTokens -> {
                notification = new Notification("\u00a77Acquiring Xbox token...", -1L);
                refreshToken.set(msTokens.get("refresh_token"));
                return MicrosoftAuth.acquireXboxAccessToken(msTokens.get("access_token"), executor);
            })
            .thenComposeAsync(xboxToken -> {
                notification = new Notification("\u00a77Acquiring XSTS token...", -1L);
                return MicrosoftAuth.acquireXboxXstsToken(xboxToken, executor);
            })
            .thenComposeAsync(xstsData -> {
                notification = new Notification("\u00a77Acquiring MC token...", -1L);
                return MicrosoftAuth.acquireMCAccessToken(xstsData.get("Token"), xstsData.get("uhs"), executor);
            })
            .thenComposeAsync(mcToken -> {
                notification = new Notification("\u00a77Fetching profile...", -1L);
                accessToken.set(mcToken);
                return MicrosoftAuth.login(mcToken, executor);
            })
            .thenAccept(session -> {
                finalAcc.setRefreshToken(refreshToken.get());
                finalAcc.setAccessToken(accessToken.get());
                finalAcc.setUsername(session.getUsername());
                AccountManager.save();
                SessionManager.set(session);
                syncAlts();
                notification = new Notification("\u00a7aLogged in as \u00a7f" + session.getUsername(), 4000L);
                authInProgress = false;
            })
            .exceptionally(err -> {
                notification = new Notification("\u00a7cError: " + err.getMessage(), 5000L);
                authInProgress = false;
                return null;
            });
    }

    private void startMsAuth() {
        mc.displayGuiScreen(new GuiMsAuthScreen(this));
    }

    private void cancelAuth() {
        if (authTask != null && !authTask.isDone()) {
            authTask.cancel(true);
            if (executor != null) executor.shutdownNow();
        }
        authInProgress = false;
    }

    // ── Filtering ─────────────────────────────────────────────────────────

    private List<Alt> filteredAlts() {
        if (searchQuery.isEmpty()) return alts;
        List<Alt> result = new ArrayList<>();
        String q = searchQuery.toLowerCase();
        for (Alt a : alts)
            if (a.getName().toLowerCase().contains(q)) result.add(a);
        return result;
    }

    // ── Static access (used by AltConfig) ─────────────────────────────────

    public static ArrayList<Alt> getAlts() { return alts; }

    // ── Color helpers ─────────────────────────────────────────────────────

    private static int themeBodyColor(int theme) {
        int tr = (theme >> 16) & 0xFF;
        int tg = (theme >>  8) & 0xFF;
        int tb =  theme        & 0xFF;
        return (0xFF << 24) | ((tr / 5) << 16) | ((tg / 5) << 8) | (tb / 5);
    }
}
