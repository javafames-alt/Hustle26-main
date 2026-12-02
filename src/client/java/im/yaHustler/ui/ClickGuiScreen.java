package im.yaHustler.ui;

import com.mojang.blaze3d.platform.InputConstants;
import im.yaHustler.Hustle26;
import im.yaHustler.font.FigmaFont;
import im.yaHustler.module.ModuleRegistry;
import im.yaHustler.module.impl.render.ClickGui;
import im.yaHustler.util.ColorUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ClickGuiScreen extends Screen {
    static final int PANEL_HEIGHT = 350;
    static final int PANEL_RADIUS = 8;
    static final int PANEL_FILL = 0xff0a0a0c;
    static final int FIELD = 0xd21f1f21;
    static final int OUTLINE = 0x12ffffff;
    static final int TEXT = 0xffffffff;
    static final int MUTED = 0xffbfc3cd;
    private static final int THEME_WIDTH = 125;
    private static final int SEARCH_WIDTH = 140;
    private static final int FOOTER_HEIGHT = 20;
    private static final int MIN_LAYOUT_WIDTH = THEME_WIDTH + ClickGuiModules.TOTAL_WIDTH + 30;
    private static final float FONT = 8f / 11;

    private enum Page {
        MODULES("Модули", "settings"),
        COSMETICS("Косметика", "user"),
        CONFIGS("Конфиги", "config"),
        EVENTS("События", "activity"),
        BOTS("Боты", "monitor");

        final String label;
        final String icon;

        Page(String label, String icon) {
            this.label = label;
            this.icon = icon;
        }
    }

    private final ModuleRegistry registry;
    private final ClickGuiModules modules;
    private final ClickGuiThemeList themes = new ClickGuiThemeList();
    private final GuiCosmeticsPage cosmetics = new GuiCosmeticsPage();
    private final GuiEventsPage events = new GuiEventsPage();
    private final GuiMotion motion = new GuiMotion();
    private GuiMotion.Frame frame = GuiMotion.initialFrame();
    private GuiConfigsPage configs;
    private Page page = Page.MODULES;
    private SmoothSearchBox search;
    private SmoothSearchBox profileName;
    private float baseScale = 1;
    private int x, y, themeX;
    private long lastFrame;
    private boolean favoritesOnly;
    private boolean creatingProfile;
    private String createError = "";

    public ClickGuiScreen(ModuleRegistry registry) {
        super(Component.literal("ClickGUI"));
        this.registry = registry;
        modules = new ClickGuiModules(registry, this);
    }

    ClickGui options() {
        return registry.get(ClickGui.class);
    }

    float layoutScale() {
        var options = options();
        float requested = options == null ? .9f : options.scale.floatValue();
        float horizontal = width * requested / 960f;
        float vertical = height / (PANEL_HEIGHT + 64f);
        return Math.max(.01f, Math.min(horizontal, Math.min(vertical, width / (float) MIN_LAYOUT_WIDTH)));
    }

    private int footerY() { return y + PANEL_HEIGHT + 5; }
    private int searchX() { return x + (ClickGuiModules.TOTAL_WIDTH - SEARCH_WIDTH) / 2; }
    private int dialogX() { return x + (ClickGuiModules.TOTAL_WIDTH - 240) / 2; }
    private int dialogY() { return y + (PANEL_HEIGHT - 98) / 2; }
    private int contentX() { return x + 10; }
    private int contentY() { return y + 26; }
    private int contentWidth() { return ClickGuiModules.TOTAL_WIDTH - 20; }
    private int contentHeight() { return PANEL_HEIGHT - 36; }
    int logicalHeight() { return Math.round(height / baseScale); }

    private void updateLayout() {
        baseScale = layoutScale();
        int logicalWidth = Math.round(width / baseScale);
        themeX = 10;
        x = Math.max(themeX + THEME_WIDTH + 8, (logicalWidth - ClickGuiModules.TOTAL_WIDTH) / 2);
        y = Math.max(12, (logicalHeight() - PANEL_HEIGHT) / 2);
        if (search != null) {
            search.setX(searchX() + 6);
            search.setY(footerY());
            profileName.setX(dialogX() + 12);
            profileName.setY(dialogY() + 31);
        }
    }

    @Override
    protected void init() {
        String query = search == null ? "" : search.getValue();
        String profileQuery = profileName == null ? "" : profileName.getValue();
        if (search != null) search.setFocused(false);
        if (profileName != null) profileName.setFocused(false);
        search = new SmoothSearchBox(0, 0, SEARCH_WIDTH - 24, FOOTER_HEIGHT, "Поиск", "Search");
        search.useFigmaFont();
        search.textScale(7.5f / 11);
        search.setValue(query);
        search.setResponder(value -> modules.resetScroll());
        search.visible = search.active = !creatingProfile;
        addRenderableWidget(search);

        profileName = new SmoothSearchBox(0, 0, 216, 20, "Имя конфига", "Название конфига");
        profileName.useFigmaFont();
        profileName.setValue(profileQuery);
        profileName.visible = profileName.active = creatingProfile;
        addRenderableWidget(profileName);
        updateLayout();
    }

    public GuiTransform transform() {
        return new GuiTransform(baseScale, 0, 0)
            .animated(frame.scale(), frame.offsetY(), width / (2 * baseScale), height / (2 * baseScale));
    }

    public boolean blurEnabled() { return options() != null && options().blur.enabled(); }
    public float blurStrength() { return (options() == null ? 14 : options().blurStrength.floatValue()) * backdropOpacity(); }
    public float optionsOpacity() { return options() == null ? 1f : options().opacity.floatValue(); }
    public void setOptionsOpacity(float opacity) { if (options() != null) options().opacity.set((double) opacity); }
    public boolean themeBlur() { return options() != null && options().themeBlur.enabled(); }
    public int glassShaderMode() { return options() == null ? 0 : options().glassShader.modes().indexOf(options().glassShader.get()); }
    public float glassShaderStrength() {
        return (options() == null ? .75f : options().shaderStrength.floatValue() / 100f) * backdropOpacity() * optionsOpacity();
    }
    public float glassShaderSpeed() { return options() == null ? 1f : options().shaderSpeed.floatValue(); }
    public float backdropOpacity() { return frame.opacity(); }
    public float backdropRadius() { return PANEL_RADIUS * transform().scale(); }
    public float windowRight() { return transform().screenX(x + ClickGuiModules.TOTAL_WIDTH); }
    public float windowTop() { return transform().screenY(y); }

    public float[][] backdropSurfaces() {
        List<float[]> surfaces = new ArrayList<>();
        surfaces.add(surface(themeX, y, THEME_WIDTH, PANEL_HEIGHT, PANEL_RADIUS));
        if (page == Page.MODULES) {
            for (int i = 0; i < ClickGuiModules.CATEGORIES.size(); i++) {
                surfaces.add(surface(x + i * ClickGuiModules.PANEL_STEP, y, ClickGuiModules.PANEL_WIDTH, PANEL_HEIGHT, PANEL_RADIUS));
            }
        } else {
            surfaces.add(surface(x, y, ClickGuiModules.TOTAL_WIDTH, PANEL_HEIGHT, PANEL_RADIUS));
        }
        surfaces.add(surface(searchX(), footerY(), SEARCH_WIDTH, FOOTER_HEIGHT, 6));
        if (minecraft != null) {
            if (minecraft.gui.screen() instanceof ThemePickerScreen picker && picker.backdropScreen() == this) {
                surfaces.add(picker.popupSurface());
            } else if (minecraft.gui.screen() instanceof HudEditorScreen editor && editor.backdropScreen() == this) {
                surfaces.add(editor.popupSurface());
            }
        }
        return surfaces.toArray(float[][]::new);
    }

    private float[] surface(int sx, int sy, int w, int h, int radius) {
        GuiTransform transform = transform();
        float scale = transform.scale();
        return new float[]{transform.screenX(sx), transform.screenY(sy), w * scale, h * scale, radius * scale};
    }

    public void drawSurface(GuiGraphicsExtractor graphics, float sx, float sy, float w, float h, float radius) {
        var style = options();
        if (style != null && style.shadow.enabled()) {
            Draw.shadow(graphics, sx, sy + 2, w, h, radius, style.shadowStrength.floatValue() / 100, style.shadowSize.floatValue());
        }
        int fill = blurEnabled() ? 0xdc0a0a0c : PANEL_FILL;
        Draw.roundedF(graphics, sx, sy, w, h, radius, ColorUtil.alpha(fill, Math.round((fill >>> 24) * optionsOpacity())));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        if (minecraft.level == null) super.extractBackground(graphics, mx, my, delta);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        frame = motion.frame(now);
        if (frame.finished()) {
            super.onClose();
            return;
        }
        updateLayout();
        float elapsed = lastFrame == 0 ? 0f : Math.clamp((now - lastFrame) / 1e9f, 0, .1f);
        lastFrame = now;
        float previous = GuiOpacity.push(backdropOpacity());
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), GuiOpacity.color(0x59000000));
        GuiTransform transform = transform();
        int mx = (int) Math.floor(transform.uiX(mouseX));
        int my = (int) Math.floor(transform.uiY(mouseY));
        graphics.pose().pushMatrix();
        graphics.pose().translate(transform.offsetX(), transform.offsetY());
        graphics.pose().scale(transform.scale(), transform.scale());
        try {
            themes.render(graphics, this, themeX, y, THEME_WIDTH, mx, my, elapsed);
            if (page == Page.MODULES) {
                modules.render(graphics, x, y, mx, my, elapsed, search.getValue(), favoritesOnly);
            } else {
                drawPage(graphics, mx, my);
            }
            drawFooter(graphics, mx, my);
            if (creatingProfile) drawCreate(graphics, mx, my);
            super.extractRenderState(graphics, mx, my, delta);
        } finally {
            graphics.pose().popMatrix();
            GuiOpacity.restore(previous);
        }
    }

    private void drawPage(GuiGraphicsExtractor graphics, int mx, int my) {
        drawSurface(graphics, x, y, ClickGuiModules.TOTAL_WIDTH, PANEL_HEIGHT, PANEL_RADIUS);
        renderLabel(graphics, page.label, x + 10, y + 11, TEXT);
        int cx = contentX(), cy = contentY(), cw = contentWidth(), ch = contentHeight();
        graphics.enableScissor(cx, cy, cx + cw, cy + ch);
        try {
            switch (page) {
                case COSMETICS -> cosmetics.draw(graphics, cx, cy, cw, ch, search.getValue(), mx, my);
                case CONFIGS -> configs.draw(graphics, cx, cy, cw, ch, search.getValue(), mx, my);
                case EVENTS -> events.draw(graphics, cx, cy, cw, ch, search.getValue(), mx, my);
                default -> { }
            }
        } finally {
            graphics.disableScissor();
        }
    }

    static void renderLabel(GuiGraphicsExtractor graphics, String label, float x, float centerY, int color) {
        FigmaFont.drawMedium(graphics, label, x, centerY - FigmaFont.mediumHeight(FONT) / 2, color, FONT);
    }

    private void drawFooter(GuiGraphicsExtractor graphics, int mx, int my) {
        int fy = footerY();
        drawSurface(graphics, searchX(), fy, SEARCH_WIDTH, FOOTER_HEIGHT, 6);
        InterfaceAssets.centeredIcon(graphics, "search", searchX() + SEARCH_WIDTH - 10, fy + 10, 9, TEXT);
        String tooltip = null;
        for (Page shortcut : Page.values()) {
            int sx = themeX + shortcut.ordinal() * 25;
            boolean hot = Draw.inside(mx, my, sx, fy, FOOTER_HEIGHT, FOOTER_HEIGHT);
            footerButton(graphics, shortcut.icon, sx, fy, hot, page == shortcut);
            if (hot) tooltip = shortcut.label;
        }
        if (page == Page.MODULES) {
            int favoriteX = searchX() + SEARCH_WIDTH + 5;
            boolean hot = Draw.inside(mx, my, favoriteX, fy, FOOTER_HEIGHT, FOOTER_HEIGHT);
            footerButton(graphics, "like", favoriteX, fy, hot, favoritesOnly);
            if (hot) tooltip = "Избранные модули";
        }
        if (tooltip != null) renderLabel(graphics, tooltip, mx + 8, my + 11, TEXT);
    }

    private void footerButton(GuiGraphicsExtractor graphics, String icon, int x, int y, boolean hovered, boolean active) {
        Draw.rounded(graphics, x, y, FOOTER_HEIGHT, FOOTER_HEIGHT, 6, hovered ? 0xff252527 : PANEL_FILL);
        InterfaceAssets.centeredIcon(graphics, icon, x + 10, y + 10, 10, active ? ClickGuiThemeList.accent() : TEXT);
    }

    private void navigate(Page next) {
        if (next == Page.BOTS) {
            minecraft.gui.setScreen(new BotScreen(this));
            return;
        }
        if (next == page) return;
        cosmetics.release();
        modules.finishInteraction();
        page = next;
        search.setValue("");
        if (next == Page.CONFIGS) {
            if (configs == null) configs = new GuiConfigsPage(registry);
            else configs.refresh();
        }
        if (next == Page.EVENTS) events.open();
    }

    private void createProfile() {
        creatingProfile = true;
        createError = "";
        profileName.setValue("");
        profileName.visible = profileName.active = true;
        search.visible = search.active = false;
        focus(profileName);
    }

    private void closeCreate() {
        creatingProfile = false;
        profileName.visible = profileName.active = false;
        search.visible = search.active = true;
        focus(null);
    }

    private void saveCreatedProfile() {
        createError = configs.create(profileName.getValue().strip());
        if (createError.isEmpty()) closeCreate();
    }

    private void drawCreate(GuiGraphicsExtractor graphics, int mx, int my) {
        int dx = dialogX(), dy = dialogY();
        Draw.shadow(graphics, dx, dy, 240, 98, 8, .8f, 8);
        Draw.rounded(graphics, dx, dy, 240, 98, 8, PANEL_FILL);
        renderLabel(graphics, "Создать конфиг", dx + 12, dy + 17, TEXT);
        Draw.rounded(graphics, dx + 12, dy + 31, 216, 20, 4, FIELD);
        if (!createError.isEmpty()) renderLabel(graphics, createError, dx + 12, dy + 60, 0xffff8890);
        drawDialogButton(graphics, "Создать", dx + 12, dy + 71, mx, my);
        drawDialogButton(graphics, "Отмена", dx + 124, dy + 71, mx, my);
    }

    private static void drawDialogButton(GuiGraphicsExtractor graphics, String label, int x, int y, int mx, int my) {
        Draw.rounded(graphics, x, y, 104, 19, 4, Draw.inside(mx, my, x, y, 104, 19) ? 0xff343436 : FIELD);
        renderLabel(graphics, label, x + (104 - FigmaFont.width(label, FONT)) / 2, y + 9.5f, TEXT);
    }

    private void focus(SmoothSearchBox widget) {
        search.setFocused(widget == search);
        profileName.setFocused(widget == profileName);
        setFocused(widget);
    }

    private MouseButtonEvent localEvent(MouseButtonEvent event) {
        GuiTransform transform = transform();
        return new MouseButtonEvent(transform.uiX(event.x()), transform.uiY(event.y()), event.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent raw, boolean doubleClick) {
        if (motion.closing() || modules.captureMouse(raw.button())) return true;
        MouseButtonEvent event = localEvent(raw);
        double mx = event.x(), my = event.y();
        boolean left = event.button() == InputConstants.MOUSE_BUTTON_LEFT;
        if (creatingProfile) {
            if (left && Draw.inside(mx, my, dialogX() + 12, dialogY() + 71, 104, 19)) saveCreatedProfile();
            else if (left && Draw.inside(mx, my, dialogX() + 124, dialogY() + 71, 104, 19)) closeCreate();
            else return super.mouseClicked(event, doubleClick);
            return true;
        }
        if (left && Draw.inside(mx, my, searchX(), footerY(), SEARCH_WIDTH, FOOTER_HEIGHT)) {
            if (search.isMouseOver(mx, my)) return super.mouseClicked(event, doubleClick);
            focus(search);
            return true;
        }
        focus(null);
        if (left) {
            for (Page shortcut : Page.values()) {
                if (Draw.inside(mx, my, themeX + shortcut.ordinal() * 25, footerY(), FOOTER_HEIGHT, FOOTER_HEIGHT)) {
                    navigate(shortcut);
                    return true;
                }
            }
            if (page == Page.MODULES && Draw.inside(mx, my, searchX() + SEARCH_WIDTH + 5, footerY(), FOOTER_HEIGHT, FOOTER_HEIGHT)) {
                favoritesOnly = !favoritesOnly;
                modules.resetScroll();
                return true;
            }
        }
        if (themes.click(this, mx, my, event.button())) return true;
        if (page == Page.MODULES && modules.click(mx, my, event.button())) return true;
        if (Draw.inside(mx, my, contentX(), contentY(), contentWidth(), contentHeight())) {
            return switch (page) {
                case COSMETICS -> cosmetics.click(mx, my, event.button());
                case CONFIGS -> left && configs.click(mx, my, this::createProfile);
                case EVENTS -> left && events.click(mx, my);
                default -> false;
            };
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent raw, double dx, double dy) {
        MouseButtonEvent event = localEvent(raw);
        if (motion.closing()) return true;
        if (themes.drag(event.y()) || modules.drag(event.x())) return true;
        float scale = transform().scale();
        if (page == Page.COSMETICS && cosmetics.drag(event.x(), event.y(), dx / scale, dy / scale)) return true;
        return super.mouseDragged(event, dx / scale, dy / scale);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent raw) {
        MouseButtonEvent event = localEvent(raw);
        if (themes.release() || modules.release(event.button()) || cosmetics.release()) return true;
        return super.mouseReleased(event);
    }

    public boolean resizeGesture(double vertical) {
        boolean ctrl = InputConstants.isKeyDown(InputConstants.KEY_LCONTROL) || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL);
        boolean alt = InputConstants.isKeyDown(InputConstants.KEY_LALT) || InputConstants.isKeyDown(InputConstants.KEY_RALT);
        if (!ctrl || !alt || vertical == 0 || options() == null) return false;
        options().scale.set(options().scale.get() - Math.signum(vertical) * .05);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (motion.closing() || creatingProfile || resizeGesture(vertical)) return true;
        GuiTransform transform = transform();
        double mx = transform.uiX(mouseX), my = transform.uiY(mouseY);
        if (themes.scroll(mx, my, vertical)) return true;
        if (page == Page.MODULES && modules.scroll(mx, my, vertical)) return true;
        if (Draw.inside(mx, my, contentX(), contentY(), contentWidth(), contentHeight())) {
            switch (page) {
                case COSMETICS -> cosmetics.scroll(mx, my, vertical);
                case CONFIGS -> configs.scroll(vertical);
                case EVENTS -> events.scroll(vertical);
                default -> { return super.mouseScrolled(mx, my, horizontal, vertical); }
            }
            return true;
        }
        return super.mouseScrolled(mx, my, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (motion.closing() || modules.captureKey(event.key())) return true;
        int key = event.key();
        if (creatingProfile) {
            if (key == InputConstants.KEY_ESCAPE) closeCreate();
            else if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) saveCreatedProfile();
            else return super.keyPressed(event);
            return true;
        }
        if (key == InputConstants.KEY_ESCAPE) {
            if (modules.closeDropdown()) return true;
            if (search.isFocused() || !search.getValue().isEmpty()) {
                search.setValue("");
                focus(null);
                return true;
            }
            if (page != Page.MODULES) {
                navigate(Page.MODULES);
                return true;
            }
        }
        if (Hustle26.OPEN_GUI.matches(event)) {
            onClose();
            return true;
        }
        if (event.hasControlDown() && key == InputConstants.KEY_F) {
            focus(search);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        if (creatingProfile) closeCreate();
        cosmetics.release();
        themes.release();
        modules.finishInteraction();
        if (search != null) focus(null);
        motion.closeFrame(System.nanoTime());
    }

    @Override
    public void removed() {
        cosmetics.release();
        themes.release();
        modules.finishInteraction();
        if (search != null) focus(null);
        super.removed();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
