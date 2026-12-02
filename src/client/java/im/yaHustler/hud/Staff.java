package im.yaHustler.hud;

import im.yaHustler.font.FigmaFont;
import im.yaHustler.font.MsdfPipeline;
import im.yaHustler.setting.NumberSetting;
import im.yaHustler.ui.Draw;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class Staff extends HudElement {
    private static final Pattern ROLE = Pattern.compile(
        "(?iu)(?<![\\p{L}\\p{N}_])(?:helper|хелпер|помощник|moderator|moder|mod|модератор|модер|мод|administrator|admin|администратор|админ|curator|куратор|owner|владелец|создатель|support|поддержка|trainee|стаж[её]р|staff)(?:\\+)?(?![\\p{L}\\p{N}_])");

    private record Entry(PlayerInfo player, String name, String role, int color) {}
    private final List<Entry> entries = new ArrayList<>();
    private Object connection;
    private long nextRefresh;
    private int width;

    public Staff(NumberSetting x, NumberSetting y) { super(x, y); }

    @Override
    protected void measure(Minecraft mc, boolean editing) {
        long now = System.nanoTime();
        if (connection != mc.getConnection() || now >= nextRefresh) {
            connection = mc.getConnection();
            nextRefresh = now + 250_000_000L;
            refresh(mc);
        }
        if (editing || !entries.isEmpty() || HudStyle.options().emptyLists.enabled()) {
            size(width, HudStyle.LIST_HEADER + entries.size() * HudStyle.LIST_ROW);
        }
    }

    private void refresh(Minecraft mc) {
        entries.clear();
        width = 90;
        if (mc.getConnection() == null) return;
        for (PlayerInfo player : mc.getConnection().getOnlinePlayers()) {
            String name = player.getProfile().name();
            String display = player.getTabListDisplayName() == null ? "" : player.getTabListDisplayName().getString();
            var team = mc.level.getScoreboard().getPlayersTeam(name);
            if (team != null) display = team.getPlayerPrefix().getString() + " " + display;
            var matcher = ROLE.matcher(display);
            if (!matcher.find()) continue;
            String role = matcher.group().toUpperCase(Locale.ROOT);
            int color = role.startsWith("ADMIN") || role.startsWith("АДМИН") ? 0xffff5050
                : role.startsWith("MOD") || role.startsWith("МОД") ? 0xff5ab4ff : HudStyle.accent();
            entries.add(new Entry(player, name, role, color));
            width = Math.max(width, (int)Math.ceil(37 + HudStyle.width(name, HudStyle.LIST_FONT)
                + HudStyle.width(role, HudStyle.LIST_FONT)));
        }
        entries.sort(Comparator.comparing(Entry::name, String.CASE_INSENSITIVE_ORDER));
    }

    @Override
    protected void draw(GuiGraphicsExtractor g, Minecraft mc, int x, int y) {
        int height = HudStyle.LIST_HEADER + entries.size() * HudStyle.LIST_ROW;
        HudStyle.panel(g, x, y, width, height);
        HudStyle.header(g, x, y, width, "Staffs", "staff");
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            float cy = HudStyle.rowCenter(y, i);
            var skin = entry.player.getSkin().body().texturePath();
            g.pose().pushMatrix();
            g.pose().translate(x + 6, cy - 4);
            g.blit(MsdfPipeline.head(), skin, 0, 0, 8, 8, 8, 8, 8, 8, 64, 64, 0xffffffff);
            if (entry.player.showHat()) g.blit(MsdfPipeline.head(), skin, 0, 0, 40, 8, 8, 8, 8, 8, 64, 64, 0xffffffff);
            g.pose().popMatrix();
            float roleX = x + width - 16.25f - HudStyle.width(entry.role, HudStyle.LIST_FONT);
            String name = FigmaFont.fit(entry.name, (int)(roleX - x - 21), HudStyle.LIST_FONT / 11);
            HudStyle.text(g, name, x + 17, cy, HudStyle.TEXT, HudStyle.LIST_FONT, false);
            HudStyle.text(g, entry.role, roleX, cy, entry.color, HudStyle.LIST_FONT, false);
            int latency = entry.player.getLatency();
            int color = latency < 80 ? 0xff5bd584 : latency < 160 ? 0xfff5be46 : 0xffff5a5a;
            Draw.circle(g, x + width - 8.25f, cy, 2, color);
        }
    }
}
