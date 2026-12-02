package im.yaHustler.hud;

import im.yaHustler.font.FigmaFont;
import im.yaHustler.module.impl.render.Optimization;
import im.yaHustler.setting.NumberSetting;
import im.yaHustler.ui.InterfaceAssets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Watermark extends HudElement {
    private static final float FONT = 6.5f, ICON = 6.5f, ICON_GAP = 4f, GAP = 8f, PADDING = 7f;
    private static final int HEIGHT = 18;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private record Metric(String icon, String text, String suffix) {
        float width() {
            return ICON + (text.isEmpty() ? 0 : ICON_GAP + HudStyle.width(text, FONT))
                + (suffix.isEmpty() ? 0 : 2 + HudStyle.width(suffix, FONT));
        }
    }

    private final List<Metric> metrics = new ArrayList<>(5);
    private int panelWidth;

    public Watermark(NumberSetting x, NumberSetting y) { super(x, y); }

    @Override
    protected void measure(Minecraft client, boolean editing) {
        var options = HudStyle.options();
        metrics.clear();
        if (options.watermarkLogo.enabled()) metrics.add(new Metric("brand", "", ""));
        String player = FigmaFont.fit(client.player.getName().getString(), 90, FONT / 11);
        metrics.add(new Metric("user", player, ""));
        if (options.watermarkFps.enabled()) {
            metrics.add(new Metric("fps", Integer.toString(Optimization.displayedFps(client)), "fps"));
        }
        if (options.watermarkPing.enabled()) {
            var info = client.getConnection() == null ? null : client.getConnection().getPlayerInfo(client.player.getUUID());
            if (info != null) metrics.add(new Metric("wifi", Integer.toString(info.getLatency()), "ms"));
        }
        metrics.add(new Metric("clock", LocalTime.now().format(CLOCK), ""));
        float total = PADDING * 2 + (metrics.size() - 1) * GAP;
        for (Metric metric : metrics) total += metric.width();
        panelWidth = (int)Math.ceil(total);
        size(panelWidth, HEIGHT);
    }

    @Override
    protected void draw(GuiGraphicsExtractor g, Minecraft client, int x, int y) {
        HudStyle.panel(g, x, y, panelWidth, HEIGHT);
        float left = x + PADDING, cy = y + HEIGHT / 2f;
        for (Metric metric : metrics) {
            if (metric.icon.equals("brand")) {
                InterfaceAssets.icon(g, metric.icon, left, cy - ICON / 2, ICON, HudStyle.accent());
            } else {
                InterfaceAssets.centeredIcon(g, metric.icon, left + ICON / 2, cy, ICON, HudStyle.accent());
            }
            float textX = left + ICON + ICON_GAP;
            HudStyle.text(g, metric.text, textX, cy, HudStyle.TEXT, FONT, false);
            HudStyle.text(g, metric.suffix, textX + HudStyle.width(metric.text, FONT) + 2, cy, HudStyle.MUTED, FONT, false);
            left += metric.width() + GAP;
        }
    }
}
