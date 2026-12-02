package im.yaHustler.ui;

import com.mojang.blaze3d.platform.InputConstants;
import im.yaHustler.font.FigmaFont;
import im.yaHustler.module.Category;
import im.yaHustler.module.Module;
import im.yaHustler.module.ModuleRegistry;
import im.yaHustler.module.impl.render.ClickGui;
import im.yaHustler.setting.Setting;
import im.yaHustler.util.ColorUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class ClickGuiModules {
    static final List<Category> CATEGORIES = List.of(Category.COMBAT, Category.MOVEMENT, Category.RENDER, Category.PLAYER, Category.MISC);
    static final int PANEL_WIDTH = 140;
    static final int PANEL_STEP = PANEL_WIDTH + 6;
    static final int TOTAL_WIDTH = (CATEGORIES.size() - 1) * PANEL_STEP + PANEL_WIDTH;
    private static final int CARD_WIDTH = PANEL_WIDTH - 16;
    private static final int CARD_HEIGHT = 20;
    private static final int CARD_GAP = 3;
    private static final Set<Module> EXPANDED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Comparator<Module> BY_NAME = Comparator.comparing(Module::name, String.CASE_INSENSITIVE_ORDER);

    private static final class Card {
        final Module module;
        final List<Setting<?>> settings;
        float expand, enabled, x, y, height;
        int settingsHeight;

        Card(Module module) {
            this.module = module;
            settings = BooleanGroup.combine(module.settings());
            expand = EXPANDED.contains(module) ? 1f : 0f;
            enabled = module.enabled() ? 1f : 0f;
        }
    }

    private static final class Panel {
        final Category category;
        List<Card> cards = List.of();
        int x, y;
        float scroll, visibleScroll, maxScroll;

        Panel(Category category) { this.category = category; }
        int top() { return y + 24; }
        int bottom() { return y + ClickGuiScreen.PANEL_HEIGHT - 4; }
        boolean contains(double mx, double my) {
            return Draw.inside(mx, my, x, y, PANEL_WIDTH, ClickGuiScreen.PANEL_HEIGHT);
        }
        boolean containsRows(double mx, double my) {
            return Draw.inside(mx, my, x, top(), PANEL_WIDTH, bottom() - top());
        }
    }

    private final ModuleRegistry registry;
    private final ClickGuiScreen screen;
    private final ClickGuiSettings settings;
    private final List<Panel> panels = CATEGORIES.stream().map(Panel::new).toList();
    private final Map<Module, Card> cards = new IdentityHashMap<>();
    private long revision = -1;
    private String query;
    private boolean favorites;
    private Module bindTarget;

    ClickGuiModules(ModuleRegistry registry, ClickGuiScreen screen) {
        this.registry = registry;
        this.screen = screen;
        settings = new ClickGuiSettings(screen);
    }

    private void refresh(String nextQuery, boolean favoritesOnly) {
        long nextRevision = registry.revision();
        if (revision == nextRevision && favorites == favoritesOnly && Objects.equals(query, nextQuery)) return;
        if (revision != nextRevision) cards.keySet().retainAll(registry.all());
        for (Panel panel : panels) {
            panel.cards = registry.visible(panel.category, nextQuery, favoritesOnly).stream()
                .sorted(BY_NAME).map(module -> cards.computeIfAbsent(module, Card::new)).toList();
        }
        revision = nextRevision;
        query = nextQuery;
        favorites = favoritesOnly;
    }

    void render(GuiGraphicsExtractor graphics, int x, int y, int mx, int my, float elapsed, String query, boolean favoritesOnly) {
        refresh(query, favoritesOnly);
        settings.beginFrame();
        Card hoveredCard = null;
        for (int i = 0; i < panels.size(); i++) {
            Panel panel = panels.get(i);
            panel.x = x + i * PANEL_STEP;
            panel.y = y;
            Card hovered = renderPanel(graphics, panel, mx, my, elapsed);
            if (hovered != null) hoveredCard = hovered;
        }
        if (!settings.renderDropdown(graphics, mx, my) && hoveredCard != null && !hoveredCard.module.description().isBlank()) {
            float scale = 12f / 11;
            String tooltip = FigmaFont.fitRegular(hoveredCard.module.description(), TOTAL_WIDTH, scale);
            FigmaFont.drawRegular(graphics, tooltip, x + (TOTAL_WIDTH - FigmaFont.width(tooltip, scale)) / 2,
                y - 25, ClickGuiScreen.TEXT, scale);
        }
    }

    private Card renderPanel(GuiGraphicsExtractor graphics, Panel panel, int mx, int my, float elapsed) {
        screen.drawSurface(graphics, panel.x, panel.y, PANEL_WIDTH, ClickGuiScreen.PANEL_HEIGHT, ClickGuiScreen.PANEL_RADIUS);
        ClickGuiScreen.renderLabel(graphics, panel.category.label, panel.x + 10, panel.y + 11, ClickGuiScreen.TEXT);
        FigmaGuiRenderer.icon(graphics, panel.category, panel.x + PANEL_WIDTH - 15, panel.y + 8, 8, ClickGuiScreen.TEXT);

        float total = 0;
        for (Card card : panel.cards) {
            card.expand = approach(card.expand, EXPANDED.contains(card.module) ? 1 : 0, elapsed, 19);
            card.enabled = approach(card.enabled, card.module.enabled() ? 1 : 0, elapsed, 21);
            card.settingsHeight = card.expand == 0 ? 0 : settings.measure(card.settings, CARD_WIDTH);
            card.height = CARD_HEIGHT + card.settingsHeight * card.expand;
            total += card.height + CARD_GAP;
        }
        panel.maxScroll = Math.max(0, total + 4 - (panel.bottom() - panel.top()));
        panel.scroll = Math.clamp(panel.scroll, 0, panel.maxScroll);
        panel.visibleScroll = Math.clamp(approach(panel.visibleScroll, panel.scroll, elapsed, 15), 0, panel.maxScroll);

        Card hovered = null;
        boolean overPanel = panel.containsRows(mx, my);
        float nextY = panel.y + 28 - panel.visibleScroll;
        graphics.enableScissor(panel.x, panel.top(), panel.x + PANEL_WIDTH, panel.bottom());
        try {
            for (Card card : panel.cards) {
                card.x = panel.x + 8;
                card.y = nextY;
                nextY += card.height + CARD_GAP;
                if (card.y + card.height <= panel.top() || card.y >= panel.bottom()) continue;
                boolean headerHot = overPanel && inside(mx, my, card.x, card.y, CARD_WIDTH, CARD_HEIGHT);
                renderCard(graphics, card, headerHot, panel.top(), panel.bottom(), mx, my);
                if (headerHot) hovered = card;
            }
        } finally {
            graphics.disableScissor();
        }
        if (panel.cards.isEmpty() && !query.isBlank()) {
            ClickGuiScreen.renderLabel(graphics, "Ничего не найдено", panel.x + 10, panel.y + 38, ClickGuiScreen.MUTED);
        }
        return hovered;
    }

    private void renderCard(GuiGraphicsExtractor graphics, Card card, boolean hot, int top, int bottom, int mx, int my) {
        var options = screen.options();
        float radius = options == null ? 4 : options.cornerRadius.floatValue();
        String background = options == null ? "Тема" : options.moduleBackground.get();
        int accent = ClickGuiThemeList.accent();
        int base = hot ? 0xff2a2a2c : ClickGuiScreen.FIELD;
        if (card.height <= 120) {
            Draw.smoothShape(graphics, card.x, card.y, CARD_WIDTH, Math.round(card.height), radius, false, base);
            Draw.smoothShape(graphics, card.x, card.y, CARD_WIDTH, Math.round(card.height), radius, true,
                ColorUtil.lerp(ClickGuiScreen.OUTLINE, ColorUtil.alpha(accent, 96), "Сплошной".equals(background) ? 0 : card.enabled));
        } else {
            Draw.roundedF(graphics, card.x, card.y, CARD_WIDTH, card.height, radius, base);
        }
        int highlight = switch (background) {
            case "Сплошной" -> 0;
            case "Оттенок" -> Math.round(15 + 41 * card.enabled);
            default -> Math.round(145 * card.enabled);
        };
        if (highlight > 0) {
            int color = ColorUtil.alpha(accent, highlight);
            if (card.expand == 0) Draw.roundedF(graphics, card.x, card.y, CARD_WIDTH, CARD_HEIGHT, radius, color);
            else Draw.roundedGradient(graphics, card.x, card.y, CARD_WIDTH, CARD_HEIGHT, radius, color, color, false);
        }

        boolean expandable = card.settings.stream().anyMatch(Setting::visible);
        int right = (int) card.x + CARD_WIDTH - (expandable ? 16 : 5);
        if (card.module.favorite()) {
            InterfaceAssets.centeredIcon(graphics, "like", right - 4, card.y + 10, 6, accent);
            right -= 10;
        }
        if (card.module == bindTarget || card.module.hasKey() && hot) {
            String label = card.module == bindTarget ? "…" : card.module.keyName();
            float font = 6f / 11;
            int width = Math.min(42, Math.round(FigmaFont.width(label, font)) + 6);
            right -= width;
            Draw.roundedF(graphics, right, card.y + 4, width, 12, 2, 0x66000000);
            FigmaFont.draw(graphics, FigmaFont.fit(label, width - 6, font), right + 3, card.y + 10 - FigmaFont.height(font) / 2f, ClickGuiScreen.TEXT, font);
            right -= 3;
        }
        String label = FigmaFont.fitMedium(card.module.name(), Math.max(10, right - (int) card.x - 6), 8f / 11);
        int labelColor = "Тема".equals(background) ? ClickGuiScreen.TEXT : ColorUtil.lerp(ClickGuiScreen.MUTED, ClickGuiScreen.TEXT, card.enabled);
        ClickGuiScreen.renderLabel(graphics, label, card.x + 6, card.y + 9.5f, labelColor);
        if (expandable) {
            InterfaceAssets.centeredIcon(graphics, card.expand > .5f ? "arrow_up" : "arrow",
                card.x + CARD_WIDTH - 10, card.y + 10, 6, ClickGuiScreen.TEXT);
        }
        if (card.settingsHeight > 0) {
            settings.render(graphics, card.settings, (int)card.x, Math.round(card.y) + CARD_HEIGHT, CARD_WIDTH,
                Math.max(top, Math.round(card.y) + CARD_HEIGHT), Math.min(bottom, Math.round(card.y + card.height)), card.expand,
                EXPANDED.contains(card.module), mx, my);
        }
    }

    boolean click(double mx, double my, int button) {
        if (settings.click(mx, my, button)) return true;
        for (Panel panel : panels) {
            if (!panel.containsRows(mx, my)) continue;
            for (Card card : panel.cards) {
                if (!inside(mx, my, card.x, card.y, CARD_WIDTH, CARD_HEIGHT)) continue;
                switch (button) {
                    case InputConstants.MOUSE_BUTTON_MIDDLE -> bindTarget = card.module;
                    case InputConstants.MOUSE_BUTTON_RIGHT -> toggleSettings(panel, card);
                    case InputConstants.MOUSE_BUTTON_LEFT -> {
                        if (InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT)) {
                            card.module.setFavorite(!card.module.favorite());
                        } else if (card.module instanceof ClickGui
                            || mx > card.x + CARD_WIDTH - 18 && card.settings.stream().anyMatch(Setting::visible)) {
                            toggleSettings(panel, card);
                        } else {
                            card.module.toggle();
                        }
                    }
                    default -> { return false; }
                }
                return true;
            }
        }
        return false;
    }

    private void toggleSettings(Panel panel, Card card) {
        if (EXPANDED.remove(card.module) || card.settings.stream().noneMatch(Setting::visible)) return;
        EXPANDED.add(card.module);
        int expandedHeight = CARD_HEIGHT + settings.measure(card.settings, CARD_WIDTH);
        float overflow = card.y + Math.min(expandedHeight + 4, panel.bottom() - panel.top()) - panel.bottom();
        panel.scroll = panel.visibleScroll + Math.max(0, overflow);
    }

    boolean scroll(double mx, double my, double vertical) {
        if (settings.scroll(mx, my, vertical)) return true;
        for (Panel panel : panels) {
            if (panel.contains(mx, my)) {
                panel.scroll = Math.clamp(panel.scroll - (float) vertical * 23, 0, panel.maxScroll);
                return true;
            }
        }
        return false;
    }

    void resetScroll() {
        for (Panel panel : panels) panel.scroll = panel.visibleScroll = 0;
        settings.closeDropdown();
    }

    boolean drag(double mx) { return settings.drag(mx); }
    boolean release(int button) { return button == InputConstants.MOUSE_BUTTON_LEFT && settings.releaseSlider(); }
    boolean closeDropdown() { return settings.closeDropdown(); }

    boolean captureMouse(int button) {
        if (settings.captureMouse(button)) return true;
        if (bindTarget == null) return false;
        if (button > InputConstants.MOUSE_BUTTON_LEFT && button <= 8) bindTarget.setKey(-100 - button);
        bindTarget = null;
        return true;
    }

    boolean captureKey(int key) {
        if (settings.captureKey(key)) return true;
        if (bindTarget == null) return false;
        bindTarget.setKey(unbindKey(key) ? -1 : key);
        bindTarget = null;
        return true;
    }

    static boolean unbindKey(int key) {
        return key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_DELETE || key == InputConstants.KEY_BACKSPACE;
    }

    void finishInteraction() {
        bindTarget = null;
        settings.finishInteraction();
    }

    static float approach(float value, float target, float elapsed, float rate) {
        float next = value + (target - value) * (1 - (float) Math.exp(-elapsed * rate));
        return Math.abs(next - target) < .01f ? target : next;
    }

    static boolean inside(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
