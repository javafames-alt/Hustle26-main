package im.yaHustler.ui;

import static im.yaHustler.ui.ClickGuiModules.inside;
import static im.yaHustler.ui.ClickGuiScreen.FIELD;
import static im.yaHustler.ui.ClickGuiScreen.MUTED;
import static im.yaHustler.ui.ClickGuiScreen.OUTLINE;
import static im.yaHustler.ui.ClickGuiScreen.TEXT;

import com.mojang.blaze3d.platform.InputConstants;
import im.yaHustler.font.FigmaFont;
import im.yaHustler.setting.BooleanSetting;
import im.yaHustler.setting.ColorSetting;
import im.yaHustler.setting.ItemSetting;
import im.yaHustler.setting.KeySetting;
import im.yaHustler.setting.ModeSetting;
import im.yaHustler.setting.NumberSetting;
import im.yaHustler.setting.Setting;
import im.yaHustler.setting.TextSetting;
import im.yaHustler.util.ColorUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class ClickGuiSettings {
    private static final float FONT = 6.5f / 11;
    private static final int CHIP_HEIGHT = 12;
    private static final int CHIP_STEP = 15;
    private static final int DROPDOWN_HEIGHT = 13;
    private static final int CONTROL_WIDTH = 52;

    private record Chip(String option, int x, int y, int width) {}
    private record Hit(Setting<?> setting, String option, int x, int y, int width, int height) {
        boolean contains(double mx, double my) { return inside(mx, my, x, y, width, height); }
    }

    private final ClickGuiScreen screen;
    private final List<Hit> hits = new ArrayList<>();
    private ModeSetting dropdown;
    private Hit anchor;
    private int dropdownX, dropdownY, dropdownWidth, dropdownRows, dropdownScroll;
    private NumberSetting draggingSlider;
    private Hit slider;
    private KeySetting binding;

    ClickGuiSettings(ClickGuiScreen screen) {
        this.screen = screen;
    }

    void beginFrame() {
        hits.clear();
        anchor = null;
    }

    private boolean oldStyle() {
        return screen.options() != null && screen.options().settingStyle.is("Старый");
    }

    int measure(List<Setting<?>> settings, int width) {
        int height = 0;
        for (Setting<?> setting : settings) {
            if (!setting.visible()) continue;
            if (setting instanceof BooleanGroup group) group.refresh();
            height += height(setting, width);
        }
        return height;
    }

    private int height(Setting<?> setting, int width) {
        return switch (setting) {
            case NumberSetting ignored -> oldStyle() ? 20 : 22;
            case ModeSetting mode -> {
                if (oldStyle()) yield 19;
                List<Chip> options = chips(mode, width);
                yield options.isEmpty() ? 0 : options.getLast().y + CHIP_STEP + 1;
            }
            case BooleanSetting ignored -> oldStyle() ? 18 : 16;
            default -> 18;
        };
    }

    private List<Chip> chips(ModeSetting mode, int width) {
        int left = 5, right = width - 5, x = left, y = 13;
        List<Chip> chips = new ArrayList<>();
        for (String option : mode.modes()) {
            int chipWidth = Math.min(right - left, Math.round(FigmaFont.width(option, FONT)) + 10);
            if (x + chipWidth > right) {
                x = left;
                y += CHIP_STEP;
            }
            chips.add(new Chip(option, x, y, chipWidth));
            x += chipWidth + 3;
        }
        return chips;
    }

    void render(GuiGraphicsExtractor graphics, List<Setting<?>> settings, int x, int startY, int width,
                int top, int bottom, float opacity, boolean opened, int mx, int my) {
        if (top >= bottom) return;
        graphics.enableScissor(x, top, x + width, bottom);
        float previous = GuiOpacity.push(opacity);
        try {
            int y = startY;
            for (Setting<?> setting : settings) {
                if (!setting.visible()) continue;
                int height = height(setting, width);
                if (height <= 0) continue;
                if (y + height > top && y < bottom) {
                    renderSetting(graphics, setting, x, y, width, height, opened ? top : bottom, bottom, mx, my);
                }
                y += height;
                if (y >= bottom) break;
            }
        } finally {
            GuiOpacity.restore(previous);
            graphics.disableScissor();
        }
    }

    private void renderSetting(GuiGraphicsExtractor graphics, Setting<?> setting, int x, int y, int w, int h,
                               int top, int bottom, int mx, int my) {
        var info = SettingPresentation.of(setting);
        String label = info.label();
        switch (setting) {
            case NumberSetting number -> {
                renderNumber(graphics, number, label, info.unit(), x, y, w, top, bottom);
            }
            case BooleanSetting bool -> {
                text(graphics, label, x + 5, y + h / 2f, w - 30, TEXT);
                int tx = x + w - 21;
                float ty = y + h / 2f;
                if (oldStyle()) {
                    int color = bool.enabled() ? 0xff59ff78 : 0xffff555f;
                    Draw.roundedF(graphics, tx + 2, ty - 5, 10, 10, 2, ColorUtil.alpha(color, 24));
                    InterfaceAssets.centeredIcon(graphics, bool.enabled() ? "checkmark" : "x", tx + 7, ty, 6, color);
                } else {
                    Draw.roundedF(graphics, tx, ty - 4.5f, 16, 9, 3.5f, bool.enabled() ? TEXT : 0xff383838);
                    Draw.roundedF(graphics, tx + (bool.enabled() ? 8.5f : 1.5f), ty - 3, 6, 6, 2.5f, bool.enabled() ? 0xff121212 : 0xff7a7a7a);
                }
                register(bool, null, x, y, w, h, top, bottom);
            }
            case ModeSetting mode -> {
                if (oldStyle()) {
                    int bx = x + w - CONTROL_WIDTH - 5;
                    text(graphics, label, x + 5, y + h / 2f, bx - x - 8, TEXT);
                    field(graphics, bx, y + 3, CONTROL_WIDTH, 13, mode == dropdown || inside(mx, my, bx, y + 3, CONTROL_WIDTH, 13));
                    text(graphics, mode.get(), bx + 4, y + 9.5f, CONTROL_WIDTH - 15, TEXT);
                    InterfaceAssets.centeredIcon(graphics, mode == dropdown ? "arrow_up" : "arrow", bx + CONTROL_WIDTH - 7, y + 9.5f, 5, MUTED);
                    Hit hit = register(mode, null, bx, y + 3, CONTROL_WIDTH, 13, top, bottom);
                    if (mode == dropdown) anchor = hit;
                } else {
                    int valueWidth = Math.min(w / 2 - 7, (int) Math.ceil(FigmaFont.width(mode.get(), FONT)));
                    text(graphics, label, x + 5, y + 6, w - valueWidth - 14, TEXT);
                    text(graphics, mode.get(), x + w - valueWidth - 5, y + 6, valueWidth, MUTED);
                    for (Chip chip : chips(mode, w)) {
                        int cx = x + chip.x, cy = y + chip.y;
                        boolean selected = mode.is(chip.option);
                        boolean hot = inside(mx, my, cx, cy, chip.width, CHIP_HEIGHT) && my >= top && my < bottom;
                        int color = selected ? 0xffe6e6e6 : hot ? 0xff49494b : 0xff383838;
                        Draw.smoothShape(graphics, cx, cy, chip.width, CHIP_HEIGHT, 3, false, color);
                        text(graphics, chip.option, cx + 5, cy + CHIP_HEIGHT / 2f, chip.width - 10, selected ? 0xff151515 : TEXT);
                        register(mode, chip.option, cx, cy, chip.width, CHIP_HEIGHT, top, bottom);
                    }
                }
            }
            case ColorSetting color -> {
                text(graphics, label, x + 5, y + h / 2f, w - 30, TEXT);
                int bx = x + w - 20;
                field(graphics, bx, y + 3, 15, 11, inside(mx, my, bx, y + 3, 15, 11));
                Draw.rounded(graphics, bx + 2, y + 5, 11, 7, 2, color.color());
                register(color, null, bx - 2, y, 19, h, top, bottom);
            }
            case KeySetting key -> renderValue(graphics, key, label, key == binding ? "…" : key.label(), x, y, w, h, top, bottom, mx, my);
            case TextSetting text -> renderValue(graphics, text, label, text.get().isEmpty() ? "Изменить" : text.get(), x, y, w, h, top, bottom, mx, my);
            case ItemSetting item -> renderValue(graphics, item, label, item.label(), x, y, w, h, top, bottom, mx, my);
            default -> text(graphics, label, x + 5, y + h / 2f, w - 10, MUTED);
        }
    }

    private void renderNumber(GuiGraphicsExtractor graphics, NumberSetting number, String label, String unit, int x, int y, int w, int top, int bottom) {
        boolean old = oldStyle();
        String value = screen.options() != null && number == screen.options().scale
            ? Math.round(number.floatValue() * 100) + "%" : number.display() + unit;
        int left = old ? x + w - 62 : x + 5;
        int trackWidth = old ? 31 : w - 35;
        int center = y + (old ? 10 : 16);
        text(graphics, label, x + 5, old ? center : y + 5.5f, old ? w - 72 : w - 10, TEXT);
        field(graphics, left, center - 2, trackWidth, 4, false);
        float filled = (float) number.progress() * trackWidth;
        Draw.roundedF(graphics, left, center - 2, filled, 4, 1, ClickGuiThemeList.accent());
        Draw.roundedF(graphics, left + Math.clamp(filled - 3, 0, trackWidth - 6), center - 3, 6, 6, 2, TEXT);
        int right = x + w - 27;
        field(graphics, right, center - 5, 22, 10, false);
        text(graphics, value, right + 2, center, 18, MUTED);
        register(number, null, left, center - 4, trackWidth, 8, top, bottom);
    }

    private void renderValue(GuiGraphicsExtractor graphics, Setting<?> setting, String label, String value,
                             int x, int y, int width, int height, int top, int bottom, int mx, int my) {
        int bx = x + width - CONTROL_WIDTH - 5;
        text(graphics, label, x + 5, y + height / 2f, bx - x - 8, TEXT);
        field(graphics, bx, y + 3, CONTROL_WIDTH, height - 6, inside(mx, my, bx, y, CONTROL_WIDTH, height));
        text(graphics, value, bx + 4, y + height / 2f, CONTROL_WIDTH - 8, setting == binding ? ClickGuiThemeList.accent() : MUTED);
        register(setting, null, bx, y, CONTROL_WIDTH, height, top, bottom);
    }

    private Hit register(Setting<?> setting, String option, int x, int y, int width, int height, int top, int bottom) {
        if (y < top || y + height > bottom) return null;
        Hit hit = new Hit(setting, option, x, y, width, height);
        hits.add(hit);
        return hit;
    }

    private static void text(GuiGraphicsExtractor graphics, String value, float x, float centerY, int maxWidth, int color) {
        if (maxWidth <= 0) return;
        FigmaFont.drawRegular(graphics, FigmaFont.fitRegular(value, maxWidth, FONT), x, centerY - FigmaFont.height(FONT) / 2, color, FONT);
    }

    private static void field(GuiGraphicsExtractor graphics, int x, int y, int w, int h, boolean hot) {
        Draw.smoothShape(graphics, x, y, w, h, 2, false, hot ? 0xff454547 : FIELD);
        Draw.smoothShape(graphics, x, y, w, h, 2, true, OUTLINE);
    }

    boolean renderDropdown(GuiGraphicsExtractor graphics, int mx, int my) {
        if (dropdown == null) return false;
        if (anchor == null || dropdown.modes().isEmpty()) {
            closeDropdown();
            return false;
        }
        List<String> options = dropdown.modes();
        dropdownWidth = Math.clamp((int) Math.ceil(options.stream().mapToDouble(o -> FigmaFont.width(o, FONT)).max().orElse(0)) + 16,
            CONTROL_WIDTH, 140);
        dropdownRows = Math.min(9, options.size());
        dropdownScroll = Math.clamp(dropdownScroll, 0, options.size() - dropdownRows);
        dropdownX = anchor.x + anchor.width - dropdownWidth;
        int bottom = anchor.y + anchor.height + 2;
        int h = dropdownRows * DROPDOWN_HEIGHT + 2;
        dropdownY = bottom + h <= screen.logicalHeight() - 3 ? bottom : anchor.y - h - 2;
        Draw.rounded(graphics, dropdownX, dropdownY, dropdownWidth, h, 4, 0xff1f1f21);
        for (int i = 0; i < dropdownRows; i++) {
            int y = dropdownY + 1 + i * DROPDOWN_HEIGHT;
            String value = options.get(i + dropdownScroll);
            boolean selected = dropdown.is(value);
            if (selected || inside(mx, my, dropdownX, y, dropdownWidth, DROPDOWN_HEIGHT)) {
                Draw.rounded(graphics, dropdownX + 2, y + 1, dropdownWidth - 4, DROPDOWN_HEIGHT - 2, 2,
                    selected ? ColorUtil.alpha(ClickGuiThemeList.accent(), 65) : 0xff343436);
            }
            text(graphics, value, dropdownX + 5, y + DROPDOWN_HEIGHT / 2f, dropdownWidth - 15, selected ? ClickGuiThemeList.accent() : TEXT);
            if (selected) InterfaceAssets.centeredIcon(graphics, "checkmark", dropdownX + dropdownWidth - 7, y + DROPDOWN_HEIGHT / 2f, 5, TEXT);
        }
        return overDropdown(mx, my);
    }

    private boolean overDropdown(double mx, double my) {
        return dropdown != null && anchor != null && inside(mx, my, dropdownX, dropdownY, dropdownWidth, dropdownRows * DROPDOWN_HEIGHT + 2);
    }

    boolean click(double mx, double my, int button) {
        boolean left = button == InputConstants.MOUSE_BUTTON_LEFT;
        boolean middle = button == InputConstants.MOUSE_BUTTON_MIDDLE;
        if (overDropdown(mx, my)) {
            if (left) {
                List<String> options = dropdown.modes();
                int index = dropdownScroll + Math.clamp((int) (my - dropdownY - 1) / DROPDOWN_HEIGHT, 0, dropdownRows - 1);
                if (index < options.size()) dropdown.set(options.get(index));
                if (!(dropdown instanceof BooleanGroup)) closeDropdown();
            }
            return true;
        }
        Hit hit = hits.stream().filter(h -> h.contains(mx, my)).findFirst().orElse(null);
        if (hit == null || hit.setting != dropdown) closeDropdown();
        if (hit == null || !left && !middle || !hit.setting.visible()) return false;
        return switch (hit.setting) {
            case BooleanSetting bool -> {
                if (left) bool.toggle();
                yield left;
            }
            case NumberSetting number -> {
                if (middle) number.set(number.defaultValue());
                else if (screen.options() != null && number == screen.options().scale) number.setProgress((mx - hit.x) / hit.width, true);
                else {
                    draggingSlider = number;
                    slider = hit;
                    drag(mx);
                }
                yield true;
            }
            case ModeSetting mode -> {
                if (!left) yield false;
                if (hit.option != null) mode.set(hit.option);
                else if (mode == dropdown) closeDropdown();
                else {
                    dropdown = mode;
                    dropdownScroll = 0;
                }
                yield true;
            }
            case KeySetting key -> {
                binding = key;
                yield true;
            }
            case ColorSetting color -> {
                if (left) Minecraft.getInstance().gui.setScreen(new ThemePickerScreen(screen, color));
                yield left;
            }
            case TextSetting text -> {
                if (left) Minecraft.getInstance().gui.setScreen(new TextSettingScreen(screen, text));
                yield left;
            }
            case ItemSetting item -> {
                var player = Minecraft.getInstance().player;
                if (left && player != null) item.capture(player.getMainHandItem());
                yield left;
            }
            default -> false;
        };
    }

    boolean drag(double mx) {
        if (draggingSlider == null) return false;
        draggingSlider.setProgress((mx - slider.x) / slider.width, false);
        return true;
    }

    boolean releaseSlider() {
        if (draggingSlider == null) return false;
        draggingSlider.set(draggingSlider.get());
        draggingSlider = null;
        slider = null;
        return true;
    }

    boolean scroll(double mx, double my, double vertical) {
        if (!overDropdown(mx, my)) return false;
        dropdownScroll = Math.clamp(dropdownScroll - (int) Math.signum(vertical) * 3, 0, Math.max(0, dropdown.modes().size() - dropdownRows));
        return true;
    }

    boolean captureMouse(int button) {
        if (binding == null) return false;
        binding.set(-100 - button);
        binding = null;
        return true;
    }

    boolean captureKey(int key) {
        if (binding == null) return false;
        binding.set(ClickGuiModules.unbindKey(key) ? -1 : key);
        binding = null;
        return true;
    }

    boolean closeDropdown() {
        if (dropdown == null) return false;
        dropdown = null;
        anchor = null;
        return true;
    }

    void finishInteraction() {
        releaseSlider();
        closeDropdown();
        binding = null;
    }
}
