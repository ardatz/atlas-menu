package atlasmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** The player list as a themed card: faces, names, list scores and coloured ping. */
public final class AtlasTabList {
    private AtlasTabList() {
    }

    public static void draw(GuiGraphicsExtractor g, int screenW, Scoreboard board, Objective objective,
                            List<PlayerInfo> players, Function<PlayerInfo, Component> nameOf, Component header, Component footer) {
        Font font = Minecraft.getInstance().font;
        List<Component> names = new ArrayList<>(players.size());
        List<Component> scores = new ArrayList<>(players.size());
        int nameW = 0;
        int scoreW = 0;
        for (PlayerInfo info : players) {
            Component name = nameOf.apply(info);
            names.add(name);
            nameW = Math.max(nameW, font.width(name));
            Component score = Component.empty();
            if (objective != null) {
                ReadOnlyScoreInfo value = board.getPlayerScoreInfo(ScoreHolder.forNameOnly(info.getProfile().name()), objective);
                NumberFormat format = objective.numberFormatOrDefault(StyledFormat.PLAYER_LIST_DEFAULT);
                score = value == null ? Component.empty() : value.formatValue(format);
                scoreW = Math.max(scoreW, font.width(score) + 8);
            }
            scores.add(score);
        }
        int columns = Math.max(1, (players.size() + 19) / 20);
        int rows = Math.max(1, (players.size() + columns - 1) / columns);
        int columnW = Math.clamp(nameW + scoreW + 34, 90, Math.max(90, (screenW - 24) / columns));
        List<FormattedCharSequence> top = header == null ? List.of() : font.split(header, screenW - 40);
        List<FormattedCharSequence> bottom = footer == null ? List.of() : font.split(footer, screenW - 40);
        int inner = columns * columnW;
        for (FormattedCharSequence line : top) {
            inner = Math.max(inner, font.width(line));
        }
        for (FormattedCharSequence line : bottom) {
            inner = Math.max(inner, font.width(line));
        }
        int w = inner + 12;
        int h = 10 + (top.isEmpty() ? 0 : top.size() * 9 + 6) + rows * 11 + (bottom.isEmpty() ? 0 : bottom.size() * 9 + 6);
        int x = (screenW - w) / 2;
        int y = 8;
        AtlasTheme.fillRoundedRect(g, x, y, w, h, 7, 0xE016132B);
        AtlasTheme.drawRoundedStroke(g, x, y, w, h, 7, 0xC06B5994);
        g.fill(x + 16, y + 1, x + w - 16, y + 3, 0xB849D0C0);

        int cy = y + 6;
        for (FormattedCharSequence line : top) {
            g.text(font, line, x + (w - font.width(line)) / 2, cy, 0xFFEDE8F5, true);
            cy += 9;
        }
        if (!top.isEmpty()) {
            cy += 6;
        }
        int gridX = x + (w - columns * columnW) / 2;
        for (int i = 0; i < players.size(); i++) {
            PlayerInfo info = players.get(i);
            int rx = gridX + i / rows * columnW;
            int ry = cy + i % rows * 11;
            AtlasTheme.fillRoundedRect(g, rx + 1, ry, columnW - 2, 10, 3, 0x60332B57);
            PlayerFaceExtractor.extractRenderState(g, info.getSkin(), rx + 3, ry + 1, 8);
            g.enableScissor(rx + 13, ry, rx + columnW - 16 - scoreW, ry + 11);
            g.text(font, names.get(i), rx + 14, ry + 1, 0xFFEDE8F5, false);
            g.disableScissor();
            g.text(font, scores.get(i), rx + columnW - 15 - font.width(scores.get(i)), ry + 1, 0xFFE39A55, false);
            ping(g, rx + columnW - 12, ry + 1, info.getLatency());
        }
        cy += rows * 11 + 6;
        for (FormattedCharSequence line : bottom) {
            g.text(font, line, x + (w - font.width(line)) / 2, cy, 0xFFAFA5C6, true);
            cy += 9;
        }
    }

    private static void ping(GuiGraphicsExtractor g, int x, int y, int latency) {
        int bars = latency < 0 ? 0 : latency < 80 ? 4 : latency < 150 ? 3 : latency < 300 ? 2 : 1;
        int color = bars >= 3 ? 0xFF49D0C0 : bars == 2 ? 0xFFF0C04A : 0xFFE8566B;
        for (int i = 0; i < 4; i++) {
            g.fill(x + i * 2, y + 6 - i * 2, x + i * 2 + 1, y + 8, i < bars ? color : 0xFF4A3D6B);
        }
    }
}
