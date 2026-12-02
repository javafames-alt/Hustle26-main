package im.yaHustler.hud;

import im.yaHustler.setting.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.effect.MobEffectInstance;

public final class Potions extends HudElement {
    private record Entry(MobEffectInstance effect, String name, String level, String time) {}

    private final List<Entry> entries = new ArrayList<>();
    private int width, height;
    private boolean icons, showTime;

    public Potions(NumberSetting x, NumberSetting y) { super(x, y); }

    @Override
    protected void measure(Minecraft client, boolean editing) {
        var options = HudStyle.options();
        icons = options.listIcons.enabled();
        showTime = options.potionTime.enabled();
        entries.clear();
        float contentWidth = 90;
        for (MobEffectInstance effect : client.player.getActiveEffects()) {
            if (!effect.showIcon()) continue;
            String name = effect.getEffect().value().getDisplayName().getString();
            String level = effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "";
            String time = effect.isInfiniteDuration() ? "∞" : HudStyle.duration(effect.getDuration());
            entries.add(new Entry(effect, name, level, time));
            contentWidth = Math.max(contentWidth, 28 + HudStyle.width(name + level, HudStyle.LIST_FONT)
                + (showTime ? HudStyle.width(time, HudStyle.LIST_FONT) : 0));
        }
        if (entries.isEmpty() && !editing && !options.emptyLists.enabled()) return;
        width = (int)Math.ceil(contentWidth);
        height = HudStyle.LIST_HEADER + entries.size() * HudStyle.LIST_ROW;
        size(width, height);
    }

    @Override
    protected void draw(GuiGraphicsExtractor g, Minecraft client, int x, int y) {
        HudStyle.panel(g, x, y, width, height);
        HudStyle.header(g, x, y, width, "Potions", "effects");
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            float cy = HudStyle.rowCenter(y, i);
            boolean harmful = !entry.effect.getEffect().value().isBeneficial();
            int nameColor = harmful ? 0xffeb3d46 : HudStyle.TEXT;
            int detailColor = harmful ? 0xffb23039 : HudStyle.MUTED;
            HudStyle.text(g, entry.name, x + 6, cy, nameColor, HudStyle.LIST_FONT, false);
            HudStyle.text(g, entry.level, x + 6 + HudStyle.width(entry.name, HudStyle.LIST_FONT), cy,
                detailColor, HudStyle.LIST_FONT, false);
            if (showTime) {
                float end = HudStyle.rowEnd(g, x, width, cy, icons);
                HudStyle.text(g, entry.time, end - HudStyle.width(entry.time, HudStyle.LIST_FONT), cy,
                    detailColor, HudStyle.LIST_FONT, false);
            }
            if (icons) {
                g.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(entry.effect.getEffect()),
                    x + width - 12, Math.round(cy - 3.5f), 7, 7);
            }
        }
    }
}
