package im.yaHustler.hud;

import im.yaHustler.Hustle26;
import im.yaHustler.font.FigmaFont;
import im.yaHustler.module.impl.render.Hud;
import im.yaHustler.ui.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HudStyle {
    static final int PANEL = 0xff0c0d11, FIELD = 0xff18191e, TEXT = 0xfff2f1f6, MUTED = 0xffa0a2af;
    static final int LIST_HEADER = 23, LIST_ROW = 11;
    static final float LIST_FONT = 5.6f;
    static Hud options() { return Hustle26.MODULES.get(Hud.class); }
    static int panelColor() { Hud o = options(); return InterfaceTheme.tint(PANEL, o != null && o.themeBlur.enabled(), .08f); }
    static int fieldColor() { return FIELD; }
    static int accent() { return FigmaGuiRenderer.accent(); }
    static int textColor() { return TEXT; }
    static int mutedColor() { return MUTED; }
    static boolean blur() { Hud o = options(); return o != null && o.blur.enabled(); }
    public static int panelFill(boolean blurred, float alpha) {
        Hud o = options();
        return panelFill(blurred, alpha, o != null && o.themeBlur.enabled());
    }
    public static int panelFill(boolean blurred, float alpha, boolean themeTint) {
        Hud o = options();
        float opacity = o == null ? .85f : o.opacity.floatValue() / 100;
        return InterfaceTheme.alpha(InterfaceTheme.tint(PANEL, themeTint, .08f), alpha * opacity * (blurred ? .68f : 1));
    }
    public static float blurStrength() { Hud o = options(); return o == null ? 12 : o.blurRadius.floatValue(); }
    public static float blurTint() { Hud o = options(); return o == null || o.themeBlur.enabled() ? .12f : 0; }
    static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) { panel(g, x, y, w, h, 1); }
    static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) { panel(g, x, y, w, h, alpha, 4.5f); }
    static void panel(GuiGraphicsExtractor g, float x, float y, float w, float h, float alpha, float radius) {
        boolean blurred = blur();
        if (blurred) HudBackdrop.add(g, x, y, w, h, radius);
        int fill = panelFill(blurred, alpha);
        Draw.roundedF(g, x, y, w, h, radius, fill);
    }
    static void header(GuiGraphicsExtractor g, int x, int y, int w, String title, String icon) {
        boolean icons = options() == null || options().listIcons.enabled();
        if (icons) InterfaceAssets.centeredIcon(g, icon, x + w - 8.25f, y + 9.25f, 6.5f, accent());
        text(g, title, x + 6, y + 9.25f, TEXT, 6.2f, false);
        Draw.fillF(g, x + 5, y + 17.75f, w - 10, .5f, 0x0fffffff);
    }
    static float rowCenter(int y, int index) {
        return y + 25.4f + index * LIST_ROW;
    }
    static float rowEnd(GuiGraphicsExtractor g, int x, int width, float centerY, boolean icon) {
        if (!icon) return x + width - 6;
        Draw.fillF(g, x + width - 15, centerY - 1, .5f, 2, 0x0fffffff);
        return x + width - 17.5f;
    }
    static void text(GuiGraphicsExtractor g, String value, float x, float midY, int color, float size, boolean bold) {
        float scale = size / 11, ty = midY - FigmaFont.mediumHeight(scale) / 2;
        if (bold) FigmaFont.drawMedium(g, value, x, ty, color, scale); else FigmaFont.draw(g, value, x, ty, color, scale);
    }
    static float width(String text, float size) { return FigmaFont.width(text, size / 11); }
    static String duration(int ticks) {
        int seconds = Math.max(0, (int)Math.ceil(ticks / 20d));
        return seconds < 60 ? seconds + "s" : seconds / 60 + "m " + seconds % 60 + "s";
    }
    static void item(GuiGraphicsExtractor g, net.minecraft.world.item.ItemStack stack, float centerX, float centerY, float size) {
        g.pose().pushMatrix();
        g.pose().translate(centerX - size / 2, centerY - size / 2);
        g.pose().scale(size / 16, size / 16);
        g.item(stack, 0, 0);
        g.pose().popMatrix();
    }

    static void arc(GuiGraphicsExtractor g, float cx, float cy, float radius, float progress, int color) {
        int segments = Math.clamp(Math.round(radius * 3), 12, 32);
        float turn = (float)(2 * Math.PI / segments);
        float remaining = Math.clamp(progress, 0, 1) * segments;
        if (remaining <= 0) return;
        g.pose().pushMatrix();
        try {
            g.pose().translate(cx, cy);
            for (; remaining > 0; remaining -= 1) {
                Draw.fillF(g, -.05f, -radius - .75f, radius * turn * Math.min(1, remaining) + .10f, 1.5f, color);
                g.pose().rotate(turn);
            }
        } finally { g.pose().popMatrix(); }
    }
}
