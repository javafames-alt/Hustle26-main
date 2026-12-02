package im.yaHustler.hud;

import im.yaHustler.Hustle26;
import im.yaHustler.font.FigmaFont;
import im.yaHustler.module.Module;
import im.yaHustler.setting.NumberSetting;
import im.yaHustler.ui.Draw;
import im.yaHustler.ui.GuiOpacity;
import im.yaHustler.ui.InterfaceAssets;
import im.yaHustler.ui.TextWrap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class Notifications extends HudElement {
    private static final int CARD_HEIGHT = 18, GAP = 3, TEXT_X = 18, MAX_WIDTH = 240;
    private static final float FONT = 6.6f, LINE_HEIGHT = 8f;
    private static final float RADIUS = 4.5f;
    private record Notice(String text, Boolean enabled, ItemStack icon, long born, long end) {
        float progress(long now) {
            float entered = Math.clamp((now - born) / 240f, 0, 1);
            return (1 - (float)Math.pow(1 - entered, 3)) * Math.clamp((end - now) / 180f, 0, 1);
        }
    }
    private record Card(Notice notice, List<String> lines, int width, int height) {}
    private static final Deque<Notice> QUEUE = new ArrayDeque<>();
    private final Map<Module, Boolean> states = new IdentityHashMap<>();
    private final Set<String> warned = new HashSet<>();
    private final Map<EquipmentSlot, ItemStack> armor = new EnumMap<>(EquipmentSlot.class);
    private final List<Card> shown = new ArrayList<>();
    private Object level;
    private int stackWidth;

    public Notifications(NumberSetting x, NumberSetting y) {
        super(x, y);
    }

    public static void post(String text, Boolean enabled) {
        post(text, enabled, ItemStack.EMPTY, 3000);
    }

    private static void post(String text, Boolean enabled, ItemStack icon, long duration) {
        long now = System.currentTimeMillis();
        QUEUE.addLast(new Notice(text, enabled, icon, now, now + duration));
        while (QUEUE.size() > 6) QUEUE.removeFirst();
    }

    public void tick(Minecraft mc) {
        if (mc.player == null) {
            states.clear();
            warned.clear();
            armor.clear();
            QUEUE.clear();
            level = null;
            return;
        }
        if (level != mc.level) {
            level = mc.level;
            states.clear();
            warned.clear();
            armor.clear();
            QUEUE.clear();
        }
        for (Module m : Hustle26.MODULES.all()) {
            Boolean previous = states.put(m, m.enabled());
            if (previous != null && previous != m.enabled() && !m.id().equals("clickgui") && !Hustle26.MODULES.isHidden(m)) {
                post(m.name(), m.enabled());
            }
        }
        var options = HudStyle.options();
        Set<String> current = new HashSet<>();
        if (options.potionWarnings.enabled()) {
            for (var effect : mc.player.getActiveEffects()) {
                String key = effect.getEffect().getRegisteredName();
                current.add(key);
                if (effect.getDuration() > 200) {
                    warned.remove(key);
                } else if (effect.getDuration() > 0 && !effect.isInfiniteDuration() && warned.add(key)) {
                    post(effect.getEffect().value().getDisplayName().getString() + " закончится через " + Math.max(1, effect.getDuration() / 20) + "с", null);
                }
            }
        }
        warned.retainAll(current);
        if (options.armorWarnings.enabled()) checkArmor(mc, options.warningVolume.floatValue());
        else armor.clear();
    }

    private void checkArmor(Minecraft mc, float volume) {
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            ItemStack stack = mc.player.getItemBySlot(slot);
            ItemStack before = armor.getOrDefault(slot, ItemStack.EMPTY);
            int previous = damageLevel(before);
            if (stack.isEmpty()) {
                armor.remove(slot);
                if (previous >= 2 && before.getMaxDamage() - before.getDamageValue() <= 1) {
                    post(before.getHoverName().getString() + " сломано", null, before, 6000);
                    mc.player.playSound(SoundEvents.ITEM_BREAK.value(), volume * .65f, 1.05f);
                }
                continue;
            }
            if (ItemStack.isSameItemSameComponents(before, stack)) continue;
            armor.put(slot, stack.copy());
            int current = damageLevel(stack);
            if (current <= previous) continue;
            String name = stack.getHoverName().getString();
            int percent = (stack.getMaxDamage() - stack.getDamageValue()) * 100 / stack.getMaxDamage();
            post(name + " · " + percent + "%", null, stack.copy(), current == 3 ? 5500 : 4000);
            if (current == 3) mc.player.playSound(SoundEvents.ITEM_BREAK.value(), volume * .65f, 1.15f);
        }
    }

    private static int damageLevel(ItemStack stack) {
        if (!stack.isDamageableItem()) return 0;
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        if (remaining <= 5) return 3;
        if (remaining <= 15) return 2;
        return remaining <= 30 ? 1 : 0;
    }

    @Override
    protected void measure(Minecraft mc, boolean editing) {
        long now = System.currentTimeMillis();
        QUEUE.removeIf(n -> now >= n.end);
        shown.clear();
        for (var n : QUEUE) shown.add(card(n));
        if (shown.isEmpty() && editing) shown.add(card(new Notice("Предпросмотр уведомления", true, ItemStack.EMPTY, now - 500, now + 3000)));
        if (shown.isEmpty()) return;
        int width = 0, height = -GAP;
        for (var card : shown) {
            width = Math.max(width, card.width);
            height += Math.round((card.height + GAP) * card.notice.progress(now));
        }
        stackWidth = width;
        size(stackWidth, Math.max(CARD_HEIGHT, height));
    }

    private static float textWidth(String text) {
        return FigmaFont.width(text, FONT / 11);
    }

    private static String status(Notice n) {
        return n.enabled == null ? "" : n.enabled ? "Enabled" : "Disabled";
    }

    private static Card card(Notice n) {
        String text = n.enabled == null ? n.text : n.text + " " + status(n);
        List<String> lines = TextWrap.lines(text, MAX_WIDTH - TEXT_X - 5, Notifications::textWidth);
        int width = TEXT_X + 5;
        for (String line : lines) width = Math.max(width, TEXT_X + 5 + (int)Math.ceil(textWidth(line)));
        return new Card(n, lines, Math.max(72, width), CARD_HEIGHT + Math.max(0, lines.size() - 1) * (int)LINE_HEIGHT);
    }

    @Override
    protected float radius() {
        return RADIUS;
    }

    @Override
    protected float shadowAlpha() {
        return 0;
    }

    @Override
    protected void draw(GuiGraphicsExtractor g, Minecraft mc, int leftX, int y) {
        long now = System.currentTimeMillis();
        int ry = y;
        for (Card card : shown) {
            int x = leftX + (stackWidth - card.width) / 2;
            Notice n = card.notice;
            float a = n.progress(now);
            if (a <= .001f) continue;
            int accent = Boolean.FALSE.equals(n.enabled) ? 0xffff4f73 : HudStyle.accent();
            g.pose().pushMatrix();
            float zoom = .94f + .06f * a;
            g.pose().translate(x + card.width / 2f, ry + card.height / 2f);
            g.pose().scale(zoom, zoom);
            g.pose().translate(-x - card.width / 2f, -ry - card.height / 2f);
            float previous = GuiOpacity.push(a);
            try {
                var options = HudStyle.options();
                if (options != null && options.shadows.enabled()) {
                    Draw.shadow(g, x, ry, card.width, card.height, RADIUS, options.shadowStrength.floatValue() / 100, options.shadowSize.floatValue());
                }
                HudStyle.panel(g, x, ry, card.width, card.height, 1, RADIUS);
                float cy = ry + card.height / 2f;
                if (n.icon.isEmpty()) {
                    String icon = n.enabled == null ? "info" : n.enabled ? "checkmark" : "hud/x";
                    InterfaceAssets.centeredIcon(g, icon, x + 8.7f, cy, 7, accent);
                } else {
                    HudStyle.item(g, n.icon, x + 8.7f, cy, 7);
                }
                float lineY = cy - (card.lines.size() - 1) * LINE_HEIGHT / 2;
                String status = status(n);
                for (String line : card.lines) {
                    boolean colored = !status.isEmpty() && line.endsWith(status);
                    String prefix = colored ? line.substring(0, line.length() - status.length()) : line;
                    HudStyle.text(g, prefix, x + TEXT_X, lineY, HudStyle.TEXT, FONT, false);
                    if (colored) HudStyle.text(g, status, x + TEXT_X + textWidth(prefix), lineY, accent, FONT, false);
                    lineY += LINE_HEIGHT;
                }
            } finally {
                GuiOpacity.restore(previous);
                g.pose().popMatrix();
            }
            ry += Math.round((card.height + GAP) * a);
        }
    }
}
