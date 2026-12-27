package atlasmenu;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.waypoints.PartialTickSupplier;
import net.minecraft.world.waypoints.TrackedWaypoint;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A compass strip along the top: bearings, and the players the locator bar knows about as their heads. */
public final class AtlasHeading {
    private static final String[] NAMES = {"K", "KD", "D", "GD", "G", "GB", "B", "KB"};
    private static final int Y = 9;
    private static final int H = 15;
    /** Degrees visible to each side of the centre. */
    private static final float HALF = 90.0f;
    /** How far boss bars move down to stay clear. */
    public static final int HEIGHT = 36;

    private record Mark(float yaw, PlayerInfo info, int color, double distance) {
    }

    private AtlasHeading() {
    }

    public static boolean shown() {
        Minecraft mc = Minecraft.getInstance();
        return AtlasHud.Option.COMPASS.on() && mc.player != null && mc.level != null && !mc.debugEntries.isOverlayVisible();
    }

    public static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        if (!shown()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Font font = mc.font;
        float bearing = (player.getViewYRot(delta.getGameTimeDeltaPartialTick(false)) + 180.0f) % 360.0f;
        if (bearing < 0) {
            bearing += 360.0f;
        }
        int width = Math.clamp(g.guiWidth() - 260, 130, 190);
        int cx = g.guiWidth() / 2;
        float scale = (width / 2.0f - 8) / HALF;

        AtlasTheme.fillRoundedRect(g, cx - width / 2, Y, width, H, 5, 0x6016132B);
        AtlasTheme.drawRoundedStroke(g, cx - width / 2, Y, width, H, 5, 0x404A3D6B);

        for (int deg = 0; deg < 360; deg += 15) {
            float off = wrap(deg - bearing);
            if (Math.abs(off) > HALF) {
                continue;
            }
            int x = cx + Math.round(off * scale);
            float fade = Math.clamp((HALF - Math.abs(off)) / 30.0f, 0.15f, 1.0f);
            if (deg % 45 == 0) {
                String name = AtlasLang.t("yon." + NAMES[deg / 45]);
                int color = deg == 0 ? 0xF58A6A : deg % 90 == 0 ? 0xEDE8F5 : 0xAFA5C6;
                g.fill(x, Y + 1, x + 1, Y + 4, AtlasTheme.withAlpha(color, fade));
                g.text(font, name, x - font.width(name) / 2, Y + 5, AtlasTheme.withAlpha(color, fade), true);
            } else {
                g.fill(x, Y + 1, x + 1, Y + (deg % 30 == 0 ? 4 : 3), AtlasTheme.withAlpha(0x8F86AD, fade));
            }
        }
        // where you are looking: below, the heads sit along the top
        g.fill(cx, Y + H - 2, cx + 1, Y + H, 0xFFE39A55);
        g.fill(cx - 1, Y + H, cx + 2, Y + H + 1, 0xFFE39A55);

        List<Mark> marks = marks(mc, delta);
        Mark aimed = null;
        for (Mark mark : marks) {
            boolean outside = Math.abs(mark.yaw) > HALF;
            float off = Math.clamp(mark.yaw, -HALF, HALF);
            int size = headSize(mark.distance);
            if (outside) {
                size = Math.min(size, 6);
            }
            int x = cx + Math.round(off * scale) - size / 2;
            int y = Y - size / 2;
            AtlasPalette.beginRaw();
            g.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF000000 | mark.color);
            if (mark.info != null) {
                PlayerFaceExtractor.extractRenderState(g, mark.info.getSkin(), x, y, size);
            }
            AtlasPalette.endRaw();
            if (Math.abs(mark.yaw) < 8.0f && (aimed == null || Math.abs(mark.yaw) < Math.abs(aimed.yaw))) {
                aimed = mark;
            }
        }

        String label = Math.round(bearing) % 360 + "°";
        if (aimed != null) {
            String name = aimed.info == null ? "" : aimed.info.getProfile().name() + " ";
            String metres = Double.isFinite(aimed.distance) && aimed.distance < 1.0e12 ? Math.round(Math.sqrt(aimed.distance)) + "m" : "";
            if (!(name + metres).isBlank()) {
                label = (name + metres).strip();
            }
        }
        int w = font.width(label) + 8;
        int y = Y + H + 3;
        AtlasTheme.fillRoundedRect(g, cx - w / 2, y, w, 11, 4, 0x7016132B);
        g.text(font, label, cx - w / 2 + 4, y + 2, 0xFFEDE8F5, true);
    }

    /** Full up to 64 blocks, half at 128, small at 256, tiny from 512 and when the server only sends a direction. */
    private static int headSize(double distanceSquared) {
        double d = Math.sqrt(distanceSquared);
        if (d <= 64) {
            return 10;
        }
        if (d <= 128) {
            return (int) Math.round(10 - 5 * (d - 64) / 64);
        }
        if (d <= 256) {
            return (int) Math.round(5 - (d - 128) / 128);
        }
        // past 332 blocks the distance is unknown (infinite here)
        return d < 512 ? (int) Math.round(4 - (d - 256) / 256) : 3;
    }

    private static List<Mark> marks(Minecraft mc, DeltaTracker delta) {
        List<Mark> marks = new ArrayList<>();
        Entity camera = mc.getCameraEntity();
        if (camera == null || mc.player.connection == null) {
            return marks;
        }
        PartialTickSupplier partial = entity -> delta.getGameTimeDeltaPartialTick(!mc.level.tickRateManager().isEntityFrozen(entity));
        mc.player.connection.getWaypointManager().forEachWaypoint(camera, (TrackedWaypoint waypoint) -> {
            UUID id = waypoint.id().left().orElse(null);
            if (id != null && id.equals(camera.getUUID())) {
                return;
            }
            double yaw = waypoint.yawAngleToCamera(camera.level(), mc.gameRenderer.mainCamera(), partial);
            PlayerInfo info = id == null ? null : mc.player.connection.getPlayerInfo(id);
            int fallback = waypoint.id().map(Object::hashCode, Object::hashCode);
            int color = waypoint.icon().color.orElse(fallback) & 0xFFFFFF;
            marks.add(new Mark((float) yaw, info, color, waypoint.distanceSquared(camera)));
        });
        return marks;
    }

    private static float wrap(float degrees) {
        float d = degrees % 360.0f;
        return d > 180.0f ? d - 360.0f : d < -180.0f ? d + 360.0f : d;
    }
}
