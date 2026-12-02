package im.yaHustler.hud;

import im.yaHustler.setting.NumberSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class WorldTimers extends HudElement {
    private static final String REMAINING = " закончится через ";
    private static final int HEIGHT = 12, GAP = 2;
    private static final float FONT = 5.6f;

    private record Preset(String name, Set<Block> blocks, Block optional, int trapSeconds, boolean dragon) {
        boolean matches(Set<Block> placed) {
            return blocks.equals(placed) || optional != null && placed.contains(optional)
                && placed.size() == blocks.size() + 1 && placed.containsAll(blocks);
        }
    }

    private record Timer(Preset preset, AABB area, long expires) {}
    private record Entry(String name, String time, ItemStack icon, float width) {}

    private static class Presets {
        static final List<Preset> ALL = List.of(
            trap("Обычная трапка", 15, Blocks.ANDESITE, Blocks.ANDESITE_STAIRS, Blocks.COBBLESTONE, Blocks.DEAD_TUBE_CORAL_BLOCK),
            trap("Драконья трапка", 30, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.LODESTONE, Blocks.NETHERITE_BLOCK, Blocks.POLISHED_BASALT, Blocks.POLISHED_BLACKSTONE,
                    Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.RESPAWN_ANCHOR, Blocks.SMOOTH_STONE_SLAB),
            trap("Жемчужная трапка", 15, Blocks.DARK_PRISMARINE, Blocks.DARK_PRISMARINE_SLAB, Blocks.DARK_PRISMARINE_STAIRS, Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS, Blocks.SEA_LANTERN),
            trap("Мистическая трапка", 15, Blocks.END_STONE, Blocks.END_STONE_BRICK_WALL, Blocks.END_STONE_BRICKS, block("purple_stained_glass"), Blocks.PURPUR_BLOCK,
                    Blocks.PURPUR_PILLAR, Blocks.PURPUR_STAIRS),
            trap("Призрачная трапка", 15, Blocks.CHISELED_QUARTZ_BLOCK, Blocks.DIORITE, Blocks.QUARTZ_PILLAR, Blocks.QUARTZ_STAIRS, Blocks.SEA_LANTERN,
                    Blocks.SMOOTH_QUARTZ_SLAB, block("white_stained_glass")),
            trap("Кошмарная трапка", 15, Blocks.BLACKSTONE, Blocks.BLACKSTONE_SLAB, Blocks.BONE_BLOCK, Blocks.CHISELED_QUARTZ_BLOCK, Blocks.POLISHED_BASALT),
            trap("Зловещая трапка", 15, Blocks.INFESTED_CHISELED_STONE_BRICKS, Blocks.INFESTED_CRACKED_STONE_BRICKS, Blocks.INFESTED_MOSSY_STONE_BRICKS, Blocks.INFESTED_STONE_BRICKS, Blocks.LODESTONE,
                    Blocks.STONE_BRICK_SLAB, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_WALL),
            trap("Смертельная трапка", 15, Blocks.CHISELED_NETHER_BRICKS, Blocks.MAGMA_BLOCK, Blocks.NETHER_BRICKS, Blocks.RED_NETHER_BRICK_STAIRS, Blocks.RED_NETHER_BRICK_WALL, Blocks.RED_NETHER_BRICKS),
            trap("Жестокая трапка", 15, Blocks.BLACKSTONE, Blocks.BLACKSTONE_SLAB, Blocks.CRYING_OBSIDIAN, Blocks.GILDED_BLACKSTONE, Blocks.NETHERITE_BLOCK,
                    Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICKS),
            trap("Ледяная трапка", 15, Blocks.ICE, Blocks.PACKED_ICE, Blocks.SNOW, Blocks.SNOW_BLOCK, block("white_concrete")),
            trap("Коварная трапка", 15, Blocks.CHISELED_NETHER_BRICKS, Blocks.NETHER_BRICK_SLAB, Blocks.NETHER_BRICK_STAIRS, Blocks.NETHER_BRICKS, Blocks.NETHER_WART_BLOCK,
                    Blocks.RED_NETHER_BRICK_STAIRS, Blocks.RED_NETHER_BRICKS),
            trap("Проклятая трапка", 15, Blocks.BLACKSTONE, Blocks.BLACKSTONE_SLAB, Blocks.BLACKSTONE_STAIRS, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS,
                    Blocks.CRYING_OBSIDIAN, Blocks.NETHERITE_BLOCK, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.RESPAWN_ANCHOR),
            trap("Мучительная трапка", 15, block("black_concrete"), Blocks.BLACKSTONE, Blocks.BLACKSTONE_STAIRS, Blocks.COAL_BLOCK, Blocks.NETHERITE_BLOCK,
                    Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_WALL),
            trap("Царская трапка", 15, Blocks.DIORITE, Blocks.DIORITE_STAIRS, Blocks.DIORITE_WALL, Blocks.GILDED_BLACKSTONE, block("light_gray_stained_glass"),
                    Blocks.NETHERITE_BLOCK, Blocks.POLISHED_DIORITE, Blocks.POLISHED_DIORITE_SLAB),
            trap("Сингулярная трапка", 15, block("black_concrete"), Blocks.BLACKSTONE_SLAB, Blocks.COAL_BLOCK),
            trap("Неизбежная трапка", 15, Blocks.ANDESITE, Blocks.ANDESITE_STAIRS, Blocks.DEAD_TUBE_CORAL_BLOCK, Blocks.POLISHED_BASALT),
            layer("Обычный пласт", false, null, Blocks.ANDESITE, Blocks.COBBLESTONE, Blocks.DEAD_TUBE_CORAL_BLOCK),
            layer("Драконий пласт", true, Blocks.NETHERITE_BLOCK, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.LODESTONE, Blocks.POLISHED_BASALT, Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.SMOOTH_STONE),
            layer("Жемчужный пласт", false, null, Blocks.DARK_PRISMARINE, Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS),
            layer("Мистический пласт", false, null, Blocks.END_STONE_BRICKS, block("purple_stained_glass"), Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR),
            layer("Призрачный пласт", false, null, Blocks.CHISELED_QUARTZ_BLOCK, Blocks.QUARTZ_PILLAR, Blocks.SMOOTH_QUARTZ, block("white_stained_glass")),
            layer("Кошмарный пласт", false, null, Blocks.BLACKSTONE, Blocks.BONE_BLOCK, Blocks.POLISHED_BASALT),
            layer("Зловещий пласт", false, Blocks.INFESTED_CHISELED_STONE_BRICKS, Blocks.INFESTED_CRACKED_STONE_BRICKS, Blocks.INFESTED_MOSSY_STONE_BRICKS, Blocks.INFESTED_STONE_BRICKS, Blocks.LODESTONE),
            layer("Смертельный пласт", false, null, Blocks.CHISELED_NETHER_BRICKS, Blocks.MAGMA_BLOCK, Blocks.NETHER_BRICKS, Blocks.RED_NETHER_BRICKS),
            layer("Жестокий пласт", false, null, Blocks.BLACKSTONE, Blocks.CRYING_OBSIDIAN, Blocks.GILDED_BLACKSTONE, Blocks.NETHERITE_BLOCK, Blocks.POLISHED_BLACKSTONE_BRICKS),
            layer("Ледяной пласт", false, null, Blocks.ICE, Blocks.PACKED_ICE, Blocks.SNOW_BLOCK),
            layer("Коварный пласт", false, null, Blocks.CHISELED_NETHER_BRICKS, Blocks.NETHER_BRICKS, Blocks.NETHER_WART_BLOCK, Blocks.RED_NETHER_BRICKS),
            layer("Проклятый пласт", false, null, Blocks.BLACKSTONE, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.CRYING_OBSIDIAN, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.RESPAWN_ANCHOR),
            layer("Мучительный пласт", false, null, Blocks.BLACKSTONE, Blocks.COAL_BLOCK, Blocks.NETHERITE_BLOCK, Blocks.POLISHED_BLACKSTONE_BRICKS),
            layer("Царский пласт", false, Blocks.GILDED_BLACKSTONE, Blocks.DIORITE, block("light_gray_stained_glass"), Blocks.NETHERITE_BLOCK, Blocks.POLISHED_DIORITE),
            layer("Сингулярный пласт", false, null, block("black_concrete"), Blocks.COAL_BLOCK),
            layer("Неизбежный пласт", false, null, Blocks.ANDESITE, Blocks.DEAD_TUBE_CORAL_BLOCK, Blocks.POLISHED_BASALT)
        );
        static final Set<Block> BLOCKS = collectBlocks();

        private static Set<Block> collectBlocks() {
            var blocks = new HashSet<Block>();
            for (Preset preset : ALL) {
                blocks.addAll(preset.blocks);
                if (preset.optional != null) blocks.add(preset.optional);
            }
            return Set.copyOf(blocks);
        }
    }

    private static Preset trap(String name, int seconds, Block... blocks) {
        return new Preset(name, Set.of(blocks), null, seconds, false);
    }

    private static Preset layer(String name, boolean dragon, Block extra, Block... blocks) {
        return new Preset(name, Set.of(blocks), extra, 0, dragon);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(id));
    }

    private final Map<BlockPos, Block> updates = new HashMap<>();
    private final Map<BlockPos, Timer> timers = new LinkedHashMap<>();
    private final List<Entry> entries = new ArrayList<>();
    private ClientLevel level;

    public WorldTimers(NumberSetting x, NumberSetting y) { super(x, y); }

    public void acceptBlock(ClientLevel currentLevel, BlockPos pos, BlockState state) {
        useLevel(currentLevel);
        if (Presets.BLOCKS.contains(state.getBlock())) updates.put(pos.immutable(), state.getBlock());
        else updates.remove(pos);
    }

    public void tick(Minecraft client) {
        useLevel(client.level);
        long now = System.currentTimeMillis();
        timers.values().removeIf(timer -> now >= timer.expires);
        if (updates.isEmpty()) return;
        var blocks = new HashSet<>(updates.values());
        AABB area = bounds(updates.keySet());
        updates.clear();
        if (blocks.size() < 2 || area.getXsize() > 32 || area.getYsize() > 32 || area.getZsize() > 32) return;
        for (Preset preset : Presets.ALL) {
            if (!preset.matches(blocks)) continue;
            boolean spooky = client.getCurrentServer() != null
                && client.getCurrentServer().ip.toLowerCase(Locale.ROOT).contains("spooky");
            int seconds = preset.trapSeconds > 0 ? preset.trapSeconds
                : preset.dragon && spooky || area.getYsize() > 2 ? 20 : 60;
            timers.put(BlockPos.containing(area.getCenter()), new Timer(preset, area, now + seconds * 1000L));
            break;
        }
    }

    public void clear() {
        updates.clear();
        timers.clear();
    }

    private void useLevel(ClientLevel currentLevel) {
        if (level != currentLevel) {
            level = currentLevel;
            clear();
        }
    }

    private static AABB bounds(Set<BlockPos> positions) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : positions) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX() + 1);
            maxY = Math.max(maxY, pos.getY() + 1);
            maxZ = Math.max(maxZ, pos.getZ() + 1);
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    @Override
    protected void measure(Minecraft client, boolean editing) {
        useLevel(client.level);
        entries.clear();
        long now = System.currentTimeMillis();
        for (Timer timer : timers.values()) {
            if (timer.expires <= now || !timer.area.contains(client.player.position())) continue;
            String remaining = ((timer.expires - now + 999) / 1000) + "с";
            addEntry(timer.preset.name, remaining, timer.preset.trapSeconds == 0
                ? Items.DRIED_KELP.getDefaultInstance() : Items.NETHERITE_SCRAP.getDefaultInstance());
        }
        if (entries.isEmpty() && editing) addEntry("Трапка", "15с", Items.NETHERITE_SCRAP.getDefaultInstance());
        if (entries.isEmpty()) return;
        double width = entries.stream().mapToDouble(Entry::width).max().orElse(0);
        size((int)Math.ceil(width), entries.size() * (HEIGHT + GAP) - GAP);
    }

    private void addEntry(String name, String time, ItemStack icon) {
        entries.add(new Entry(name, time, icon, 17.5f + HudStyle.width(name + REMAINING + time, FONT)));
    }

    @Override
    protected void draw(GuiGraphicsExtractor graphics, Minecraft client, int x, int y) {
        float top = y;
        for (Entry entry : entries) {
            HudStyle.panel(graphics, x, top, entry.width, HEIGHT, 1, 4);
            float cy = top + HEIGHT / 2f, left = x + 14;
            HudStyle.item(graphics, entry.icon, x + 7, cy, 7);
            HudStyle.text(graphics, entry.name, left, cy, HudStyle.TEXT, FONT, false);
            left += HudStyle.width(entry.name, FONT);
            HudStyle.text(graphics, REMAINING, left, cy, HudStyle.MUTED, FONT, false);
            left += HudStyle.width(REMAINING, FONT);
            HudStyle.text(graphics, entry.time, left, cy, HudStyle.accent(), FONT, false);
            top += HEIGHT + GAP;
        }
    }
}
