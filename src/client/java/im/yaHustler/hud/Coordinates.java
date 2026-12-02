package im.yaHustler.hud;

import im.yaHustler.setting.NumberSetting;
import im.yaHustler.ui.InterfaceAssets;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

public final class Coordinates extends HudElement {
    private static final float FONT = 5.6f;
    private final AnimatedValue speed = new AnimatedValue();
    private LocalPlayer player;
    private String position, bps;
    private int width;

    public Coordinates(NumberSetting x, NumberSetting y) { super(x, y); }

    @Override
    protected void measure(Minecraft mc, boolean editing) {
        if (player != mc.player) {
            player = mc.player;
            speed.reset();
        }
        float blocksPerSecond = speed.update((float)(20 * Math.hypot(player.getX() - player.xo,
            player.getZ() - player.zo)), .1f, System.nanoTime());
        var block = player.blockPosition();
        position = block.getX() + "x " + block.getY() + "y " + block.getZ() + "z";
        bps = String.format(Locale.ROOT, "%.1fbps", blocksPerSecond);
        width = (int)Math.ceil(38 + HudStyle.width(position, FONT) + HudStyle.width(bps, FONT));
        size(width, 16);
    }

    @Override
    protected void draw(GuiGraphicsExtractor g, Minecraft mc, int x, int y) {
        HudStyle.panel(g, x, y, width, 16, 1, 4);
        float cy = y + 8;
        InterfaceAssets.centeredIcon(g, "coords", x + 8.75f, cy, 5.5f, HudStyle.accent());
        HudStyle.text(g, position, x + 15.5f, cy, HudStyle.TEXT, FONT, false);
        float right = x + 23.5f + HudStyle.width(position, FONT);
        InterfaceAssets.centeredIcon(g, "bps", right + 2.75f, cy, 5.5f, HudStyle.accent());
        HudStyle.text(g, bps, right + 9.5f, cy, HudStyle.TEXT, FONT, false);
    }
}
