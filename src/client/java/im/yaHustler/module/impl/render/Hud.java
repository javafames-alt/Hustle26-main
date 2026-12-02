package im.yaHustler.module.impl.render;

import im.yaHustler.Hustle26;
import im.yaHustler.hud.Armor;
import im.yaHustler.hud.Coordinates;
import im.yaHustler.hud.Cooldowns;
import im.yaHustler.hud.HotKeys;
import im.yaHustler.hud.HudElement;
import im.yaHustler.hud.Notifications;
import im.yaHustler.hud.Potions;
import im.yaHustler.hud.ServerBinds;
import im.yaHustler.hud.Staff;
import im.yaHustler.hud.TargetHud;
import im.yaHustler.hud.Watermark;
import im.yaHustler.hud.WorldTimers;
import im.yaHustler.module.Category;
import im.yaHustler.module.ModuleInfo;
import im.yaHustler.port.PortModule;
import im.yaHustler.port.event.EventPacketReceive;
import im.yaHustler.setting.BooleanSetting;
import im.yaHustler.setting.ModeSetting;
import im.yaHustler.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;

@ModuleInfo(id = "hud", name = "HUD", category = Category.RENDER,
    description = "Игровые панели. Открой чат, чтобы переместить их или изменить размер.")
public final class Hud extends PortModule {
    private static final String ELEMENTS = "Элементы";
    public final BooleanSetting watermark = add(new BooleanSetting("Watermark", true).inMenuGroup(ELEMENTS));
    public final BooleanSetting potions = add(new BooleanSetting("Potions", true).inMenuGroup(ELEMENTS));
    public final BooleanSetting hotkeys = add(new BooleanSetting("KeyBinds", true).inMenuGroup(ELEMENTS));
    public final BooleanSetting serverBinds = add(new BooleanSetting("Server Binds", true).inMenuGroup(ELEMENTS));
    public final BooleanSetting targetHud = add(new BooleanSetting("TargetHUD", true).inMenuGroup(ELEMENTS));
    public final BooleanSetting cooldowns = add(new BooleanSetting("Cooldowns", true).inMenuGroup(ELEMENTS));
    public final BooleanSetting structures = add(new BooleanSetting("Structures", true).inMenuGroup(ELEMENTS));
    public final BooleanSetting shadows = add(new BooleanSetting("HUD Shadow", false));
    public final NumberSetting shadowStrength = add(new NumberSetting("HUD Shadow Strength", 65, 0, 100, 1).visibleWhen(shadows::enabled));
    public final NumberSetting shadowSize = add(new NumberSetting("HUD Shadow Size", 6, 2, 20, .5).visibleWhen(shadows::enabled));
    public final BooleanSetting blur = add(new BooleanSetting("HUD Blur", false));
    public final BooleanSetting themeBlur = add(new BooleanSetting("Theme Blur", false).visibleWhen(blur::enabled));
    public final NumberSetting blurRadius = add(new NumberSetting("Blur Radius", 12, 1, 30, 1).visibleWhen(blur::enabled));
    public final NumberSetting opacity = add(new NumberSetting("Background Opacity", 100, 0, 100, 1));
    public final BooleanSetting watermarkLogo = add(new BooleanSetting("Watermark Logo", true).visibleWhen(watermark::enabled));
    public final BooleanSetting watermarkFps = add(new BooleanSetting("Watermark FPS", true).visibleWhen(watermark::enabled));
    public final BooleanSetting watermarkPing = add(new BooleanSetting("Watermark PING", false).visibleWhen(watermark::enabled));
    public final BooleanSetting listIcons = add(new BooleanSetting("HUD List Icons", true));
    public final BooleanSetting emptyLists = add(new BooleanSetting("Show Empty HUD Lists", false));
    public final BooleanSetting potionTime = add(new BooleanSetting("Potion Duration", true).visibleWhen(potions::enabled));
    public final BooleanSetting keybindKeys = add(new BooleanSetting("Keybind Keys", true).visibleWhen(hotkeys::enabled));
    public final BooleanSetting cooldownTime = add(new BooleanSetting("Cooldown Time", true).visibleWhen(cooldowns::enabled));
    public final BooleanSetting targetEquipment = add(new BooleanSetting("Target Equipment", true).visibleWhen(targetHud::enabled));
    public final BooleanSetting targetHealth = add(new BooleanSetting("Target Health", true).visibleWhen(targetHud::enabled));
    public final BooleanSetting dragTilt = add(new BooleanSetting("HUD Drag Tilt", false));
    public final BooleanSetting dragGuides = add(new BooleanSetting("HUD Drag Guides", true));
    public final BooleanSetting dragSnap = add(new BooleanSetting("HUD Snap", true));
    public final BooleanSetting armor = add(new BooleanSetting("Armor", true).inMenuGroup(ELEMENTS));
    public final BooleanSetting staff = add(new BooleanSetting("Staff", true).inMenuGroup(ELEMENTS));
    public final BooleanSetting notifications = add(new BooleanSetting("Notifications", true).inMenuGroup(ELEMENTS));
    public final BooleanSetting totem = add(new BooleanSetting("Totem Indicator", true).visibleWhen(() -> false));
    public final BooleanSetting coordinates = add(new BooleanSetting("Coordinates", true).inMenuGroup(ELEMENTS));
    public final BooleanSetting customHotbar = add(new BooleanSetting("Custom Hotbar", true).visibleWhen(() -> false));
    public final BooleanSetting music = add(new BooleanSetting("Music", true).visibleWhen(() -> false));
    public final BooleanSetting arrayList = add(new BooleanSetting("ArrayList", true).visibleWhen(() -> false));
    public final BooleanSetting potionWarnings = add(new BooleanSetting("Potion Ending Warnings", true).visibleWhen(notifications::enabled));
    public final BooleanSetting armorWarnings = add(new BooleanSetting("Armor Warnings", true).visibleWhen(notifications::enabled));
    public final NumberSetting warningVolume = add(new NumberSetting("Warning Volume", .5, .1, 1, .1)
        .visibleWhen(() -> notifications.enabled() && armorWarnings.enabled()));
    public final BooleanSetting totemWarnings = add(new BooleanSetting("Totem Pop Notifications", true).visibleWhen(notifications::enabled));
    public final BooleanSetting musicLyrics = add(new BooleanSetting("Music Lyrics", true).visibleWhen(() -> false));
    public final BooleanSetting musicCover = add(new BooleanSetting("Music Cover", true).visibleWhen(() -> false));
    public final BooleanSetting musicSource = add(new BooleanSetting("Music Source", true).visibleWhen(() -> false));
    public final ModeSetting arrayListSide = add(new ModeSetting("ArrayList Side", "Left", "Right", "Left").visibleWhen(() -> false));
    public final NumberSetting arrayListFont = add(new NumberSetting("ArrayList Font Size", 8, 7, 9, .1).visibleWhen(() -> false));
    public final NumberSetting arrayListSpacing = add(new NumberSetting("ArrayList Row Height", 10, 10, 13, .5).visibleWhen(() -> false));
    public final NumberSetting arrayListGradient = add(new NumberSetting("ArrayList Gradient Offset", 10, 5, 50, 1).visibleWhen(() -> false));
    public final NumberSetting arrayListSpeed = add(new NumberSetting("ArrayList Speed", 60, 5, 100, 1).visibleWhen(() -> false));
    public final BooleanSetting hideRenderList = add(new BooleanSetting("ArrayList Hide Render", true).visibleWhen(() -> false));
    public final BooleanSetting arrayListCombat = add(new BooleanSetting("ArrayList Combat", true).visibleWhen(() -> false));
    public final BooleanSetting arrayListMovement = add(new BooleanSetting("ArrayList Movement", true).visibleWhen(() -> false));
    public final BooleanSetting arrayListPlayer = add(new BooleanSetting("ArrayList Player", true).visibleWhen(() -> false));
    public final BooleanSetting arrayListMisc = add(new BooleanSetting("ArrayList Misc", false).visibleWhen(() -> false));
    private final Watermark watermarkElement = element(new Watermark(positionX("watermark.x", 10), position("watermark.y", 10)), "watermarkElement");
    private final Potions potionsElement = element(new Potions(positionX("potions.x", 110), position("potions.y", 50)), "potionsElement");
    private final TargetHud targetElement = element(new TargetHud(positionX("target.x", 180), position("target.y", 220)), "targetElement");
    private final HotKeys hotkeysElement = element(new HotKeys(Hustle26.MODULES, positionX("hotkeys.x", 10), position("hotkeys.y", 50)), "hotkeysElement");
    private final ServerBinds serverBindsElement = element(new ServerBinds(positionX("serverBinds.x", 10),
        position("serverBinds.y", 120)), "Server Binds");
    private final Cooldowns cooldownsElement = element(new Cooldowns(positionX("cooldowns.x", 210), position("cooldowns.y", 50)), "cooldownsElement");
    private final Staff staffElement = element(new Staff(positionX("staff.x", 310), position("staff.y", 50)), "Staff");
    private final Notifications notificationsElement = element(new Notifications(positionX("notifications.x", HudElement.CENTER), position("notifications.y", 120)), "Notifications");
    private final Coordinates coordinatesElement = element(new Coordinates(positionX("coordinates.x", 10), position("coordinates.y", 220)), "Coordinates");
    private final Armor armorElement = new Armor();
    private final WorldTimers structuresElement = element(new WorldTimers(positionX("structures.x", 310),
        position("structures.y", 120)), "Structures");
    private final List<HudElement> active = new java.util.ArrayList<>(10);
    private HudElement dragged;
    private double dragOffsetX, dragOffsetY;

    public Hud() { setEnabled(true); }

    private NumberSetting position(String name, double value) {
        return add(new NumberSetting(name, value, 0, 8192, 1).visibleWhen(() -> false));
    }
    private NumberSetting positionX(String name, double value) {
        return add(new NumberSetting(name, value, HudElement.RIGHT, 8192, 1).visibleWhen(() -> false));
    }
    private <T extends HudElement> T element(T element, String name) {
        element.scaleSetting(add(new NumberSetting(name + ".scale", 1, .4, 2.5, .05).visibleWhen(() -> false)));
        return element;
    }
    @Override public void tick(Minecraft client) {
        notificationsElement.tick(client);
        if (structures.enabled()) structuresElement.tick(client);
        else structuresElement.clear();
    }
    @Override public void onPacketReceive(EventPacketReceive event) {
        Minecraft client = Minecraft.getInstance();
        if (!structures.enabled() || client.level == null) return;
        if (event.getPacket() instanceof ClientboundBlockUpdatePacket packet) {
            structuresElement.acceptBlock(client.level, packet.getPos(), packet.getBlockState());
        } else if (event.getPacket() instanceof ClientboundSectionBlocksUpdatePacket packet) {
            packet.runUpdates((pos, state) -> structuresElement.acceptBlock(client.level, pos, state));
        }
    }
    @Override protected void onDisable() {
        structuresElement.clear();
        if (dragged != null) {
            dragged.savePosition();
            dragged = null;
        }
    }
    public boolean replacesVanillaEffects() { return enabled() && potions.enabled(); }
    private List<HudElement> active() {
        active.clear();
        if (!enabled()) return active;
        if (staff.enabled()) active.add(staffElement);
        if (notifications.enabled()) active.add(notificationsElement);
        if (targetHud.enabled()) active.add(targetElement);
        if (hotkeys.enabled()) active.add(hotkeysElement);
        if (serverBinds.enabled()) active.add(serverBindsElement);
        if (cooldowns.enabled()) active.add(cooldownsElement);
        if (potions.enabled() && !NoRender.noEffectIcons()) active.add(potionsElement);
        if (watermark.enabled()) active.add(watermarkElement);
        if (coordinates.enabled()) active.add(coordinatesElement);
        if (structures.enabled()) active.add(structuresElement);
        return active;
    }
    public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        if (!enabled() || client.player == null || client.level == null) return;
        if (armor.enabled() && !NoRender.noHotbar() && !client.player.isSpectator()) armorElement.draw(g, client);
        boolean editing = client.gui.screen() instanceof ChatScreen || client.gui.screen() instanceof im.yaHustler.ui.HudEditorScreen;
        if (!editing && dragged != null) { dragged.savePosition(); dragged = null; }
        List<HudElement> elements = active();
        for (int i = elements.size() - 1; i >= 0; i--) {
            HudElement element = elements.get(i);
            if (element != dragged) element.extractRenderState(g, client, editing, false, shadows.enabled());
        }
        if (dragged != null && elements.contains(dragged)) dragged.extractRenderState(g, client, editing, true, shadows.enabled());
    }
    public boolean openElementSettings(double mx, double my) {
        if(im.yaHustler.ui.GuiVisibility.hidesHud()) return false;
        for (HudElement element : active()) {
            if (!element.contains(mx, my)) continue;
            List<im.yaHustler.setting.Setting<?>> settings = new java.util.ArrayList<>(); settings.add(element.scaleSetting());
            settings.addAll(List.of(opacity, blur));
            if (element == notificationsElement) settings.addAll(List.of(potionWarnings, armorWarnings, warningVolume, totemWarnings));
            if (element == watermarkElement) settings.addAll(List.of(watermarkLogo, watermarkFps, watermarkPing));
            if (element == potionsElement) settings.addAll(List.of(listIcons, emptyLists, potionTime));
            if (element == hotkeysElement) settings.addAll(List.of(listIcons, emptyLists, keybindKeys));
            if (element == cooldownsElement) settings.addAll(List.of(listIcons, emptyLists, cooldownTime));
            if (element == targetElement) settings.addAll(List.of(targetEquipment, targetHealth));
            Minecraft mc = Minecraft.getInstance();
            mc.gui.setScreen(new im.yaHustler.ui.HudEditorScreen(mc.gui.screen(), element.getClass().getSimpleName(), settings, (int)mx, (int)my));
            return true;
        }
        return false;
    }
    public boolean beginDrag(double mx, double my) {
        if(im.yaHustler.ui.GuiVisibility.hidesHud()) return false;
        for (HudElement element : active()) {
            if (!element.contains(mx, my)) continue;
            dragged = element;
            dragged.beginDrag();
            dragOffsetX = mx - element.x();
            dragOffsetY = my - element.y();
            return true;
        }
        return false;
    }
    public boolean resizeElement(double mx, double my, double vertical) {
        if (vertical == 0 || im.yaHustler.ui.GuiVisibility.hidesHud()) return false;
        for (HudElement element : active()) {
            if (!element.contains(mx, my)) continue;
            NumberSetting scale = element.scaleSetting();
            scale.set(Math.clamp(scale.get() + Math.copySign(.05, vertical), .5, 2));
            return true;
        }
        return false;
    }
    public boolean drag(double mx, double my, int screenWidth, int screenHeight) {
        if (dragged == null) return false;
        int nx = (int)Math.round(mx - dragOffsetX), ny = (int)Math.round(my - dragOffsetY);
        if (dragSnap.enabled()) {
            nx = snap(nx, dragged.width(), screenWidth);
            ny = snap(ny, dragged.height(), screenHeight);
        }
        dragged.dragTo(nx, ny, screenWidth, screenHeight, false);
        return true;
    }
    public boolean endDrag(double mx, double my, int screenWidth, int screenHeight) {
        if (dragged == null) return false;
        drag(mx, my, screenWidth, screenHeight);
        dragged.savePosition();
        dragged = null;
        return true;
    }
    private static int snap(int position, int size, int screen) {
        if (Math.abs(position + size / 2f - screen / 2f) < 4) return Math.round((screen - size) / 2f);
        if (Math.abs(position - 6) < 4) return 6;
        if (Math.abs(position + size - screen + 6) < 4) return screen - size - 6;
        return position;
    }
}

