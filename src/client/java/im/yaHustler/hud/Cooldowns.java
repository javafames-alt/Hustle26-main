package im.yaHustler.hud;

import im.yaHustler.mixin.CooldownInstanceAccessor;
import im.yaHustler.mixin.ItemCooldownsAccessor;
import im.yaHustler.setting.NumberSetting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class Cooldowns extends HudElement {
    private final List<Entry> entries = new ArrayList<>();
    private int width, height;
    private boolean icons, showTime;
    public Cooldowns(NumberSetting x, NumberSetting y) { super(x, y); }
    @Override
    protected void measure(Minecraft client, boolean editing) {
        var o = HudStyle.options();
        icons = o == null || o.listIcons.enabled();
        showTime = o == null || o.cooldownTime.enabled();
        entries.clear();
        var cooldowns = client.player.getCooldowns();
        var access = (ItemCooldownsAccessor) cooldowns;
        for (var row : access.hustle263$cooldowns().entrySet()) {
            var timer = (CooldownInstanceAccessor) row.getValue();
            int remaining = timer.hustle263$endTime() - access.hustle263$tickCount();
            if (remaining <= 0) continue;
            ItemStack item = ItemStack.EMPTY;
            for (int slot = 0; slot < client.player.getInventory().getContainerSize(); slot++) {
                ItemStack candidate = client.player.getInventory().getItem(slot);
                if (!candidate.isEmpty() && cooldowns.getCooldownGroup(candidate).equals(row.getKey())) {
                    item = candidate; break;
                }
            }
            String name = item.isEmpty() ? row.getKey().getPath().replace('_', ' ') : item.getHoverName().getString();
            entries.add(new Entry(row.getKey(), item, name, HudStyle.duration(remaining)));
        }
        entries.sort(Comparator.comparing(e -> e.id.toString()));
        if (entries.isEmpty() && !editing && (o == null || !o.emptyLists.enabled())) return;
        width = 90;
        for (Entry e : entries) width = Math.max(width, (int)Math.ceil(28 + HudStyle.width(e.name, HudStyle.LIST_FONT)
            + (showTime ? HudStyle.width(e.time, HudStyle.LIST_FONT) : 0)));
        height = HudStyle.LIST_HEADER + entries.size() * HudStyle.LIST_ROW;
        size(width, height);
    }
    @Override
    protected void draw(GuiGraphicsExtractor g, Minecraft client, int x, int y) {
        HudStyle.panel(g, x, y, width, height);
        HudStyle.header(g, x, y, width, "Cooldowns", "clock");
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            float cy = HudStyle.rowCenter(y, i);
            HudStyle.text(g, e.name, x + 6, cy, HudStyle.TEXT, HudStyle.LIST_FONT, false);
            if (showTime) {
                float end = HudStyle.rowEnd(g, x, width, cy, icons);
                HudStyle.text(g, e.time, end - HudStyle.width(e.time, HudStyle.LIST_FONT), cy,
                    HudStyle.MUTED, HudStyle.LIST_FONT, false);
            }
            if (icons && !e.item.isEmpty()) HudStyle.item(g, e.item, x + width - 8.25f, cy, 7);
        }
    }
    private record Entry(Identifier id, ItemStack item, String name, String time) {}
}
