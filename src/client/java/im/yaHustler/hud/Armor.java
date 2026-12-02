package im.yaHustler.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;

public final class Armor {
    private static final Identifier HOTBAR = Identifier.withDefaultNamespace("hud/hotbar");
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public void draw(GuiGraphicsExtractor graphics, Minecraft client) {
        int width = graphics.guiWidth();
        int center = width / 2;
        int x = client.player.getMainArm() == HumanoidArm.LEFT ? center - 177 : center + 95;
        if (x + 82 > width || x < 0) return;
        int y = graphics.guiHeight() - 22;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR, 182, 22, 0, 0, x, y, 81, 22);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR, 182, 22, 181, 0, x + 81, y, 1, 22);
        for (int i = 0; i < SLOTS.length; i++) {
            var stack = client.player.getItemBySlot(SLOTS[i]);
            if (stack.isEmpty()) continue;
            int itemX = x + 3 + i * 20;
            graphics.item(stack, itemX, y + 3);
            graphics.itemDecorations(client.font, stack, itemX, y + 3);
        }
    }
}
