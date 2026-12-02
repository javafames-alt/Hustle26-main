package im.yaHustler.hud;

import im.yaHustler.module.Module;
import im.yaHustler.module.ModuleRegistry;
import im.yaHustler.setting.NumberSetting;
import im.yaHustler.ui.InterfaceAssets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HotKeys extends HudElement {
    private final ModuleRegistry registry;
    private final List<Module> bound = new ArrayList<>();
    private int width, height;
    private boolean showKeys;
    private long measuredRevision = Long.MIN_VALUE;
    public HotKeys(ModuleRegistry registry, NumberSetting x, NumberSetting y) { super(x,y); this.registry=registry; }
    protected void measure(Minecraft mc, boolean editing) {
        var o = HudStyle.options();
        boolean keys = o == null || o.keybindKeys.enabled();
        long revision = registry.revision();
        if (measuredRevision != revision || showKeys != keys) {
            measuredRevision = revision; showKeys = keys;
            bound.clear(); width = 90;
            for (Module module : registry.all()) if (module.hasKey() && module.enabled() && !registry.isHidden(module)) {
                bound.add(module);
                width = Math.max(width, (int)Math.ceil(32 + HudStyle.width(module.name(), HudStyle.LIST_FONT)
                    + (showKeys ? HudStyle.width(module.keyName(), HudStyle.LIST_FONT) : 0)));
            }
        }
        if (bound.isEmpty() && !editing && (o == null || !o.emptyLists.enabled())) return;
        height = HudStyle.LIST_HEADER + bound.size() * HudStyle.LIST_ROW;
        size(width, height);
    }
    protected void draw(GuiGraphicsExtractor g, Minecraft mc, int x, int y) {
        HudStyle.panel(g, x, y, width, height);
        HudStyle.header(g, x, y, width, "Keybinds", "keybinds");
        boolean icons = HudStyle.options().listIcons.enabled();
        for (int i = 0; i < bound.size(); i++) {
            Module m = bound.get(i);
            float cy = HudStyle.rowCenter(y, i);
            HudStyle.text(g, m.name(), x + 6, cy, HudStyle.TEXT, HudStyle.LIST_FONT, false);
            if (showKeys) {
                float end = HudStyle.rowEnd(g, x, width, cy, icons);
                HudStyle.text(g, m.keyName(), end - HudStyle.width(m.keyName(), HudStyle.LIST_FONT), cy,
                    HudStyle.MUTED, HudStyle.LIST_FONT, false);
            }
            if (icons) {
                String icon = switch (m.category()) {
                    case COMBAT -> "combat";
                    case MOVEMENT -> "movement";
                    case PLAYER -> "player";
                    case RENDER -> "visuals";
                    default -> "misc";
                };
                InterfaceAssets.centeredIcon(g, icon, x + width - 8.25f, cy, 6.5f, HudStyle.accent());
            }
        }
    }
}
