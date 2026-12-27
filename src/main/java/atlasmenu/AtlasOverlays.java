package atlasmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.Comparator;
import java.util.List;

/** Themed versions of the smaller HUD pieces: hotbar, experience, boss bars, the sidebar and the durability warning. */
public final class AtlasOverlays {
    private static final int TEAL = 0xFF49D0C0;
    private static final int ORANGE = 0xFFE39A55;
    private static final int PANEL = 0xD016132B;
    private static final int BORDER = 0xB06B5994;
    private static final int TEXT = 0xFFEDE8F5;

    private AtlasOverlays() {
    }

    /** Stands in for one of vanilla's hotbar sprites; false leaves the sprite to vanilla. */
    public static boolean hotbarSprite(GuiGraphicsExtractor g, String path, int x, int y) {
        if (path.equals("hud/hotbar")) {
            AtlasTheme.fillRoundedRect(g, x, y, 182, 22, 5, PANEL);
            AtlasTheme.drawRoundedStroke(g, x, y, 182, 22, 5, BORDER);
            for (int i = 0; i < 9; i++) {
                AtlasTheme.fillRoundedRect(g, x + 2 + i * 20, y + 2, 18, 18, 4, 0x70332B57);
            }
        } else if (path.equals("hud/hotbar_selection")) {
            AtlasTheme.fillRoundedRect(g, x + 1, y + 1, 22, 22, 5, 0x40F5B971);
            AtlasTheme.drawRoundedStroke(g, x + 1, y + 1, 22, 22, 5, ORANGE);
        } else if (path.startsWith("hud/hotbar_offhand")) {
            int ox = path.endsWith("left") ? x : x + 7;
            AtlasTheme.fillRoundedRect(g, ox, y + 1, 22, 22, 5, PANEL);
            AtlasTheme.drawRoundedStroke(g, ox, y + 1, 22, 22, 5, TEAL);
        } else {
            return false;
        }
        return true;
    }

    public static void experienceBar(GuiGraphicsExtractor g, int x, int y) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.getXpNeededForNextLevel() <= 0) {
            return;
        }
        AtlasPalette.beginRaw();
        g.fill(x + 1, y, x + 181, y + 5, 0xFF141022);
        g.fill(x, y + 1, x + 182, y + 4, 0xFF141022);
        g.fill(x + 1, y + 1, x + 181, y + 4, 0xFF2A2442);
        int w = Math.round(180 * Math.clamp(player.experienceProgress, 0.0f, 1.0f));
        g.fillGradient(x + 1, y + 1, x + 1 + w, y + 4, 0xFFB6FF5C, 0xFF46C81E);
        AtlasPalette.endRaw();
    }

    public static void experienceLevel(GuiGraphicsExtractor g, Font font, int level) {
        String text = Integer.toString(level);
        int w = font.width(text) + 6;
        int x = (g.guiWidth() - w) / 2;
        int y = g.guiHeight() - 41; // clear of the bar, which starts at height - 29
        AtlasPalette.beginRaw();
        AtlasTheme.fillRoundedRect(g, x, y, w, 11, 4, 0xF0101A0C);
        AtlasTheme.drawRoundedStroke(g, x, y, w, 11, 4, 0xFF5FD12E);
        g.text(font, text, x + 3, y + 2, 0xFFB6FF5C, false);
        AtlasPalette.endRaw();
    }

    public static void bossBar(GuiGraphicsExtractor g, int x, int y, BossEvent event) {
        int color = switch (event.getColor()) {
            case PINK -> 0xFFE87BC0;
            case BLUE -> 0xFF4F9DE8;
            case RED -> 0xFFE8566B;
            case GREEN -> 0xFF6FCF5A;
            case YELLOW -> 0xFFF0C04A;
            case PURPLE -> 0xFFA77BE8;
            case WHITE -> 0xFFE6E2F2;
        };
        g.fill(x, y - 1, x + 182, y + 6, 0xFF6B5994);
        g.fill(x - 1, y, x + 183, y + 5, 0xFF6B5994);
        boolean keep = AtlasPalette.mode() != AtlasPalette.Mode.RAINBOW;
        if (keep) {
            AtlasPalette.beginRaw();
        }
        g.fill(x, y, x + 182, y + 5, 0xFF1A1531);
        int w = Math.round(182 * Math.clamp(event.getProgress(), 0.0f, 1.0f));
        g.fill(x, y, x + w, y + 5, color);
        g.fill(x, y, x + w, y + 1, 0x60FFFFFF);
        if (keep) {
            AtlasPalette.endRaw();
        }
    }

    public static void sidebar(GuiGraphicsExtractor g, Objective objective) {
        Font font = Minecraft.getInstance().font;
        Scoreboard board = objective.getScoreboard();
        NumberFormat format = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
        List<PlayerScoreEntry> entries = board.listPlayerScores(objective).stream()
                .filter(e -> !e.isHidden())
                .sorted(Comparator.comparingInt(PlayerScoreEntry::value).reversed()
                        .thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER))
                .limit(15)
                .toList();
        Component title = objective.getDisplayName();
        List<Component> names = entries.stream()
                .<Component>map(e -> PlayerTeam.formatNameForTeam(board.getPlayersTeam(e.owner()), e.ownerName()))
                .toList();
        List<Component> scores = entries.stream().<Component>map(e -> e.formatValue(format)).toList();
        int w = font.width(title);
        for (int i = 0; i < entries.size(); i++) {
            int sw = font.width(scores.get(i));
            w = Math.max(w, font.width(names.get(i)) + (sw > 0 ? sw + 8 : 0));
        }
        w += 12;
        int h = 16 + entries.size() * 10 + 4;
        int x = g.guiWidth() - w - 3;
        int y = Math.max(44, (g.guiHeight() - h) / 2);
        AtlasTheme.fillRoundedRect(g, x, y, w, h, 6, PANEL);
        AtlasTheme.drawRoundedStroke(g, x, y, w, h, 6, BORDER);
        g.fill(x + 6, y + 14, x + w - 6, y + 15, TEAL);
        g.text(font, title, x + (w - font.width(title)) / 2, y + 4, TEXT, false);
        for (int i = 0; i < entries.size(); i++) {
            int ly = y + 18 + i * 10;
            g.text(font, names.get(i), x + 6, ly, TEXT, false);
            g.text(font, scores.get(i), x + w - 6 - font.width(scores.get(i)), ly, ORANGE, false);
        }
    }

    /** A card for every held or worn item that is about to break. */
    public static void durability(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.hasInfiniteMaterials() || player.isSpectator()) {
            return;
        }
        int y = g.guiHeight() / 2 + 36;
        boolean bright = (System.currentTimeMillis() / 500L) % 2L == 0L;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
                EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isDamageableItem()) {
                continue;
            }
            int left = stack.getMaxDamage() - stack.getDamageValue();
            if (left > Math.max(8, stack.getMaxDamage() / 12)) {
                continue;
            }
            String text = atlasmenu.AtlasLang.t("Kırılacak: ") + left;
            int w = mc.font.width(text) + 30;
            int x = g.guiWidth() - w - 4;
            AtlasTheme.fillRoundedRect(g, x, y, w, 20, 5, 0xE0261322);
            AtlasTheme.drawRoundedStroke(g, x, y, w, 20, 5, bright ? 0xFFE8566B : 0x80E8566B);
            g.item(stack, x + 3, y + 2);
            g.text(mc.font, text, x + 23, y + 6, 0xFFFFC9D0, true);
            y += 23;
        }
    }
}
