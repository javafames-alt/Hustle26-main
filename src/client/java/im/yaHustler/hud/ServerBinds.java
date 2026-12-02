package im.yaHustler.hud;

import im.yaHustler.Hustle26;
import im.yaHustler.mixin.CooldownInstanceAccessor;
import im.yaHustler.mixin.ItemCooldownsAccessor;
import im.yaHustler.module.impl.misc.RWHelper;
import im.yaHustler.setting.NumberSetting;
import im.yaHustler.ui.Draw;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ServerBinds extends HudElement {
    private static final float FONT = 6;
    private static final int HEIGHT = 15, GAP = 3;
    private record Entry(ItemStack icon, String key, int count, float width) {}
    private final List<Entry> entries = new ArrayList<>(3);

    public ServerBinds(NumberSetting x, NumberSetting y) { super(x, y); }

    @Override
    protected void measure(Minecraft client, boolean editing) {
        entries.clear();
        var helper = Hustle26.MODULES.get(RWHelper.class);
        if (helper != null && (helper.enabled() || editing)) {
            var cooldowns = client.player.getCooldowns();
            var access = (ItemCooldownsAccessor) cooldowns;
            for (var bind : helper.hudItemBinds(client, editing)) {
                var cooldown = (CooldownInstanceAccessor) access.hustle263$cooldowns().get(cooldowns.getCooldownGroup(bind.icon()));
                String key = cooldown == null ? bind.key()
                    : HudStyle.duration(cooldown.hustle263$endTime() - access.hustle263$tickCount());
                entries.add(new Entry(bind.icon(), key, bind.count(), 21.6f + HudStyle.width(key, FONT)));
            }
        }
        if (entries.isEmpty() && editing) {
            entries.add(new Entry(Items.HEART_OF_THE_SEA.getDefaultInstance(), "—", 1, 21.6f + HudStyle.width("—", FONT)));
        }
        if (entries.isEmpty()) return;
        double width = entries.stream().mapToDouble(Entry::width).sum() + (entries.size() - 1) * GAP;
        size((int)Math.ceil(width), HEIGHT);
    }

    @Override
    protected void draw(GuiGraphicsExtractor graphics, Minecraft client, int x, int y) {
        float left = x;
        for (Entry entry : entries) {
            HudStyle.panel(graphics, left, y, entry.width, HEIGHT, 1, 3.5f);
            Draw.roundedF(graphics, left + 1.5f, y + 1.5f, 12.6f, 12, 2, 0x12ffffff);
            HudStyle.item(graphics, entry.icon, left + 7.8f, y + 7.5f, 9.6f);
            if (entry.count > 1) {
                String count = Integer.toString(entry.count);
                HudStyle.text(graphics, count, left + 13.5f - HudStyle.width(count, 4), y + 11, HudStyle.TEXT, 4, true);
            }
            HudStyle.text(graphics, entry.key, left + 18.6f, y + 7.5f, HudStyle.TEXT, FONT, false);
            left += entry.width + GAP;
        }
    }
}
