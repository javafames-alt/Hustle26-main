package im.yaHustler.ui;

import com.mojang.blaze3d.platform.InputConstants;
import im.yaHustler.font.FigmaFont;
import im.yaHustler.module.impl.themes.Theme;
import im.yaHustler.module.impl.themes.ThemeColor;
import im.yaHustler.util.ColorUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class ClickGuiThemeList {
    private static final String CUSTOM = "Своя";
    private static final String DEFAULT = "Стандартная";
    private static final int DEFAULT_ACCENT = ThemeColor.GUI_ACCENT.defaultValue;
    private static final int ROW_HEIGHT = 24;
    private static final List<Entry> PRESETS = List.of(
        new Entry(DEFAULT, DEFAULT_ACCENT, null),
        new Entry("Океан", 0xff2aa8ff, null),
        new Entry("Изумруд", 0xff34d399, null),
        new Entry("Закат", 0xffff705b, null),
        new Entry("Фиолетовая", 0xffa78bfa, null),
        new Entry("Рубиновая", 0xfff43f5e, null),
        new Entry("Золотая", 0xfffabe3c, null),
        new Entry("Кибер", 0xff00f5d4, null),
        new Entry("Лёд", 0xff7dd3fc, null),
        new Entry("Лаванда", 0xffc4b5fd, null),
        new Entry("Лес", 0xff84cc16, null),
        new Entry("Монохром", 0xffd2d2d7, null),
        new Entry("Сакура", 0xfffb71b1, null)
    );

    private record Entry(String name, int color, Theme.Preset saved) {}

    private List<Entry> entries = List.of();
    private int x, y, width, top, bottom;
    private float scroll, visibleScroll, maxScroll, scrollbarHeight, scrollbarTravel, grabOffset;
    private boolean dragging;

    static int accent() {
        return FigmaGuiRenderer.accent();
    }

    void render(GuiGraphicsExtractor graphics, ClickGuiScreen screen, int x, int y, int width, int mx, int my, float elapsed) {
        this.x = x;
        this.y = y;
        this.width = width;
        top = y + 24;
        bottom = y + ClickGuiScreen.PANEL_HEIGHT - 6;
        String themeName = Theme.paletteName();
        List<Entry> list = new ArrayList<>();
        list.add(new Entry(CUSTOM, accent(), null));
        list.addAll(PRESETS);
        for (Theme.Preset preset : Theme.presets()) {
            list.add(new Entry(preset.name(), preset.colors()[ThemeColor.GUI_ACCENT.ordinal()], preset));
        }
        entries = List.copyOf(list);

        maxScroll = Math.max(0, entries.size() * ROW_HEIGHT - (bottom - top));
        scroll = Math.clamp(scroll, 0, maxScroll);
        visibleScroll = dragging ? scroll : ClickGuiModules.approach(visibleScroll, scroll, elapsed, 13);
        screen.drawSurface(graphics, x, y, width, ClickGuiScreen.PANEL_HEIGHT, ClickGuiScreen.PANEL_RADIUS);
        ClickGuiScreen.renderLabel(graphics, "Theme Manager", x + 10, y + 11, ClickGuiScreen.TEXT);
        graphics.enableScissor(x, top, x + width, bottom);
        try {
            for (int i = 0; i < entries.size(); i++) {
                Entry entry = entries.get(i);
                float rowY = top + 4 + i * ROW_HEIGHT - visibleScroll;
                if (rowY + 20 <= top || rowY >= bottom) continue;
                boolean selected = Objects.equals(entry.name, themeName)
                    || DEFAULT.equals(entry.name) && ("Стандарт".equals(themeName) || themeName.isEmpty())
                    || CUSTOM.equals(entry.name) && "Custom Theme".equals(themeName);
                boolean hot = my >= top && my < bottom && mx >= x + 6 && mx < x + width - 8 && my >= rowY && my < rowY + 20;
                Draw.smoothShape(graphics, x + 6, rowY, width - 14, 20, 4, false, hot ? 0xff303032 : ClickGuiScreen.FIELD);
                if (selected) {
                    Draw.smoothShape(graphics, x + 6, rowY, width - 14, 20, 4, true, ColorUtil.alpha(entry.color, 125));
                }
                InterfaceAssets.centeredIcon(graphics, "theme", x + 15, rowY + 10, 9, entry.color);
                Draw.fillF(graphics, x + 25, rowY + 4, .75f, 12, 0x4affffff);
                String title = FigmaFont.fitMedium(entry.name, width - 41, 7.5f / 11);
                FigmaFont.drawMedium(graphics, title, x + 30, rowY + 10 - FigmaFont.mediumHeight(7.5f / 11) / 2,
                    ClickGuiScreen.TEXT, 7.5f / 11);
            }
        } finally {
            graphics.disableScissor();
        }
        if (maxScroll > 0) {
            float viewport = bottom - top;
            scrollbarHeight = Math.max(18, viewport * viewport / (viewport + maxScroll));
            scrollbarTravel = viewport - scrollbarHeight;
            Draw.roundedF(graphics, x + width - 5, scrollbarY(), 2, scrollbarHeight, 1, ColorUtil.alpha(accent(), 135));
        }
    }

    boolean click(ClickGuiScreen screen, double mx, double my, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !Draw.inside(mx, my, x, y, width, ClickGuiScreen.PANEL_HEIGHT)) return false;
        if (my < top || my >= bottom) return true;
        if (maxScroll > 0 && mx >= x + width - 7) {
            float thumbY = scrollbarY();
            grabOffset = my >= thumbY && my < thumbY + scrollbarHeight ? (float) my - thumbY : scrollbarHeight / 2;
            dragging = true;
            drag(my);
            return true;
        }
        float position = (float) my - top - 4 + visibleScroll;
        int index = (int) Math.floor(position / ROW_HEIGHT);
        if (mx < x + 6 || mx >= x + width - 8 || index < 0 || index >= entries.size()
            || position - index * ROW_HEIGHT >= 20) return true;
        Entry entry = entries.get(index);
        if (index == 0) {
            Minecraft.getInstance().gui.setScreen(new ThemePickerScreen(screen));
        } else if (entry.saved != null) {
            Theme.applyPreset(entry.saved);
        } else {
            Theme.applyGuiPalette(entry.name, entry.color, ColorUtil.lerp(entry.color, 0xffffffff, .18f), true);
        }
        return true;
    }

    private float scrollbarY() {
        return top + scrollbarTravel * visibleScroll / maxScroll;
    }

    boolean scroll(double mx, double my, double vertical) {
        if (!Draw.inside(mx, my, x, y, width, ClickGuiScreen.PANEL_HEIGHT)) return false;
        scroll = Math.clamp(scroll - (float) vertical * 12, 0, maxScroll);
        return true;
    }

    boolean drag(double my) {
        if (!dragging) return false;
        scroll = Math.clamp(((float) my - top - grabOffset) / Math.max(1, scrollbarTravel), 0, 1) * maxScroll;
        return true;
    }

    boolean release() {
        if (!dragging) return false;
        dragging = false;
        return true;
    }
}
