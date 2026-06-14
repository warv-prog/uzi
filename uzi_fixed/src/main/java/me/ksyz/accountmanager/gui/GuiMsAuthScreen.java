// not rat bro XD
package me.ksyz.accountmanager.gui;

import com.snipinko.SnipinkoConfig;
import me.ksyz.accountmanager.AccountManager;
import me.ksyz.accountmanager.alts.Alt;
import me.ksyz.accountmanager.auth.Account;
import me.ksyz.accountmanager.auth.MicrosoftAuth;
import me.ksyz.accountmanager.auth.SessionManager;
import me.ksyz.accountmanager.utils.Notification;
import me.ksyz.accountmanager.utils.SystemUtils;
import myau.util.RoundedUtils;
import net.minecraft.client.gui.GuiScreen;
import org.apache.commons.lang3.RandomStringUtils;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.net.URI;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Uzi-style Microsoft OAuth screen.
 * Opens the MS login link, then polls for the auth code in the background.
 */
public class GuiMsAuthScreen extends GuiScreen {

    private final GuiScreen returnScreen;
    private final String    state;

    private String            status       = null;
    private String            errorDetail  = null;
    private boolean           openEnabled  = true;
    private boolean           success      = false;
    private ExecutorService   executor     = null;
    private CompletableFuture<Void> task   = null;

    // Layout
    private static final int PANEL_W = 260;
    private static final int PANEL_H = 100;
    private static final int BTN_W   = 100;
    private static final int BTN_H   = 16;

    public GuiMsAuthScreen(GuiScreen returnScreen) {
        this.returnScreen = returnScreen;
        this.state        = RandomStringUtils.randomAlphanumeric(8);
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(false);

        if (task == null) {
            URI url = MicrosoftAuth.getMSAuthLink(state);
            SystemUtils.setClipboard(url != null ? url.toString() : "");
            status = "\u00a7fLogin link copied to clipboard!";

            if (executor == null) executor = Executors.newSingleThreadExecutor();

            AtomicReference<String> refreshToken = new AtomicReference<>("");
            AtomicReference<String> accessToken  = new AtomicReference<>("");

            task = MicrosoftAuth.acquireMSAuthCode(state, executor)
                .thenComposeAsync(code -> {
                    openEnabled = false;
                    status = "\u00a77Acquiring Microsoft access tokens...";
                    return MicrosoftAuth.acquireMSAccessTokens(code, executor);
                })
                .thenComposeAsync(msTokens -> {
                    status = "\u00a77Acquiring Xbox access token...";
                    refreshToken.set(msTokens.get("refresh_token"));
                    return MicrosoftAuth.acquireXboxAccessToken(msTokens.get("access_token"), executor);
                })
                .thenComposeAsync(xboxToken -> {
                    status = "\u00a77Acquiring Xbox XSTS token...";
                    return MicrosoftAuth.acquireXboxXstsToken(xboxToken, executor);
                })
                .thenComposeAsync(xstsData -> {
                    status = "\u00a77Acquiring Minecraft access token...";
                    return MicrosoftAuth.acquireMCAccessToken(xstsData.get("Token"), xstsData.get("uhs"), executor);
                })
                .thenComposeAsync(mcToken -> {
                    status = "\u00a77Fetching Minecraft profile...";
                    accessToken.set(mcToken);
                    return MicrosoftAuth.login(mcToken, executor);
                })
                .thenAccept(session -> {
                    status = null;
                    Account acc = new Account(refreshToken.get(), accessToken.get(), session.getUsername());
                    // Preserve existing unban data if account already saved
                    for (Account existing : AccountManager.accounts) {
                        if (existing.getUsername().equals(session.getUsername())) {
                            acc.setUnban(existing.getUnban());
                            break;
                        }
                    }
                    AccountManager.accounts.add(acc);
                    AccountManager.save();
                    SessionManager.set(session);
                    success = true;
                })
                .exceptionally(err -> {
                    openEnabled = false;
                    status      = "\u00a7cAuthentication failed.";
                    errorDetail = err.getCause() != null ? err.getCause().getMessage() : err.getMessage();
                    return null;
                });
        }
    }

    @Override
    public void onGuiClosed() {
        if (task != null && !task.isDone()) {
            task.cancel(true);
            if (executor != null) executor.shutdownNow();
        }
    }

    @Override
    public void updateScreen() {
        if (success) {
            mc.displayGuiScreen(new AltManagerScreen(
                returnScreen,
                new Notification("\u00a7aSuccessfully added \u00a7f" + mc.getSession().getUsername(), 4000L)
            ));
            success = false;
        }
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        int theme = SnipinkoConfig.theme.argb(0xFF);

        // Fullscreen dim
        drawRect(0, 0, width, height, 0xAA000000);

        // Centre panel
        int px = width  / 2 - PANEL_W / 2;
        int py = height / 2 - PANEL_H / 2;

        boolean rounded = "glass".equals(SnipinkoConfig.guiStyle);
        int panelBg = rounded ? 0xBB000000 : 0xFF0D0D0D;
        if (rounded) RoundedUtils.drawRoundedRect(px, py, PANEL_W, PANEL_H, 5f, panelBg);
        else         drawRect(px, py, px + PANEL_W, py + PANEL_H, panelBg);

        // Title bar
        int titleH = 16;
        drawRect(px, py, px + PANEL_W, py + titleH, themeBodyColor(theme));
        drawRect(px, py, px + PANEL_W, py + titleH, (0x22 << 24) | (theme & 0x00FFFFFF));
        drawRect(px, py, px + 2,       py + PANEL_H, theme); // left accent
        String title = "Microsoft Authentication";
        fontRendererObj.drawStringWithShadow(title,
            px + PANEL_W / 2f - fontRendererObj.getStringWidth(title) / 2f,
            py + (titleH - fontRendererObj.FONT_HEIGHT) / 2f, -1);

        // Status text
        if (status != null) {
            String s = status;
            fontRendererObj.drawStringWithShadow(s,
                px + PANEL_W / 2f - fontRendererObj.getStringWidth(s) / 2f,
                py + titleH + 10, -1);
        }

        // Error detail
        if (errorDetail != null) {
            String e = "\u00a7c" + errorDetail;
            int ew = fontRendererObj.getStringWidth(e);
            if (ew > PANEL_W - 8)
                e = fontRendererObj.trimStringToWidth(e, PANEL_W - 8) + "\u2026";
            fontRendererObj.drawString(e,
                (int)(px + PANEL_W / 2f - fontRendererObj.getStringWidth(e) / 2f),
                py + titleH + 24, -1);
        }

        // Buttons row
        int btnY  = py + PANEL_H - BTN_H - 8;
        int openX = px + PANEL_W / 2 - BTN_W - 4;
        int canX  = px + PANEL_W / 2 + 4;

        drawButton(openX, btnY, BTN_W, BTN_H, "Open Browser", !openEnabled, mx, my, theme);
        drawButton(canX,  btnY, BTN_W, BTN_H, "Cancel",       false,        mx, my, theme);

        super.drawScreen(mx, my, pt);
    }

    @Override
    protected void mouseClicked(int mx, int my, int btn) throws IOException {
        super.mouseClicked(mx, my, btn);
        int px   = width  / 2 - PANEL_W / 2;
        int py   = height / 2 - PANEL_H / 2;
        int btnY = py + PANEL_H - BTN_H - 8;
        int openX = px + PANEL_W / 2 - BTN_W - 4;
        int canX  = px + PANEL_W / 2 + 4;

        if (openEnabled && isHov(openX, btnY, BTN_W, BTN_H, mx, my)) {
            SystemUtils.openWebLink(MicrosoftAuth.getMSAuthLink(state));
        }
        if (isHov(canX, btnY, BTN_W, BTN_H, mx, my)) {
            mc.displayGuiScreen(new AltManagerScreen(returnScreen));
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE)
            mc.displayGuiScreen(new AltManagerScreen(returnScreen));
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private void drawButton(int x, int y, int w, int h, String label, boolean disabled, int mx, int my, int theme) {
        boolean hov    = !disabled && isHov(x, y, w, h, mx, my);
        int     bg     = disabled ? 0xFF0A0A0A : (hov ? themeBodyColor(theme) : 0xFF141414);
        int     border = disabled ? 0xFF222222 : (hov ? theme : 0xFF333333);
        int     text   = disabled ? 0xFF555555 : -1;
        boolean rounded = "glass".equals(SnipinkoConfig.guiStyle);
        if (rounded) RoundedUtils.drawRoundedRect(x, y, w, h, 3f, bg);
        else         drawRect(x, y, x + w, y + h, bg);
        drawRect(x, y, x + w, y + 1, border);
        int lw = fontRendererObj.getStringWidth(label);
        fontRendererObj.drawStringWithShadow(label,
            x + (w - lw) / 2f, y + (h - fontRendererObj.FONT_HEIGHT) / 2f, text);
    }

    private static boolean isHov(int x, int y, int w, int h, int mx, int my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int themeBodyColor(int theme) {
        int tr = (theme >> 16) & 0xFF;
        int tg = (theme >>  8) & 0xFF;
        int tb =  theme        & 0xFF;
        return (0xFF << 24) | ((tr / 5) << 16) | ((tg / 5) << 8) | (tb / 5);
    }
}
