package atlasmenu;

import net.minecraft.resources.Identifier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

/** The Atlas HUD: themed hearts or bars for health, a food bar with hidden saturation, armor by material, effect cards. */
public final class AtlasHud {
    public enum Option {
        HEALTH_BAR("healthBar", false),
        FOOD_BAR("foodBar", true),
        SATURATION("saturation", true),
        ARMOR_COLORS("armorColors", true),
        EFFECTS("effects", true),
        CHAT("chat", true),
        COMPASS("compass", true),
        /** The strip with the bearing at the top of the screen. */
        HEADING("headingBar", true),
        INFO("info", true),
        HOTBAR("hotbar", true),
        TABLIST("tabList", true),
        BOSS("bossBar", true),
        SIDEBAR("sidebar", true),
        DURABILITY("durability", true),
        /** Dragging and scrolling over slots; not a matter of looks, so it stays in the original one. */
        MOUSE("mouseTweaks", true),
        /** The game's own HUD: switches every option above off without forgetting it. */
        VANILLA("vanillaHud", false);

        private final String key;
        private boolean on;

        Option(String key, boolean on) {
            this.key = key;
            this.on = on;
        }

        public boolean on() {
            load();
            return this.on && (this == VANILLA || this == MOUSE || !VANILLA.on);
        }

        public void toggle() {
            load();
            this.on = !this.on;
            save();
        }
    }

    private static final String[] HEART = {
            ".##...##.",
            "#++#.#++#",
            "#+*+#+++#",
            "#++++++-#",
            "#++++++-#",
            ".#++++-#.",
            "..#++-#..",
            "...#-#...",
            "....#....",
    };

    private static final String[] SHIELD = {
            "#########",
            "#**+++++#",
            "#*++++++#",
            "#++++++-#",
            "#++++++-#",
            ".#++++-#.",
            "..#++-#..",
            "...#-#...",
            "....#....",
    };

    private static final int OUTLINE = 0xFF141022;
    private static final int EMPTY = 0xFF2A2442;
    private static final int HEALTH = 0xFFE8566B;
    private static final int ABSORB = 0xFFF0C04A;
    private static final int POISON = 0xFF7FAE3C;
    private static final int WITHER = 0xFF584A58;
    private static final int FROZEN = 0xFF7CC8E8;
    private static final int FOOD = 0xFFF2BC2C; // gold: outside the themed orange, so only rainbow changes it
    private static final int MOUNT = 0xFFE0342F;
    private static final int FOOD_SICK = 0xFF8E9A45;
    private static final int SATURATION = 0xFFFFE03A;
    private static final int TEAL = 0xFF49D0C0;
    private static final int BAR_W = 81;

    private static boolean loaded;

    private AtlasHud() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("atlasmenu-hud.properties");
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) {
            p.load(r);
        } catch (Exception ignored) {
            return; // first run: defaults
        }
        for (Option o : Option.values()) {
            String v = p.getProperty(o.key);
            if (v != null) {
                o.on = Boolean.parseBoolean(v);
            }
        }
    }

    private static void save() {
        Properties p = new Properties();
        for (Option o : Option.values()) {
            p.setProperty(o.key, Boolean.toString(o.on));
        }
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Atlas Menu HUD");
        } catch (Exception e) {
            System.err.println("[atlasmenu] HUD settings not saved: " + e);
        }
    }

    // ---- survival bars -----------------------------------------------------------------------------------------------

    public static void drawSurvival(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getCameraEntity() instanceof Player player)) {
            return;
        }
        Font font = mc.font;
        int left = g.guiWidth() / 2 - 91;
        int right = g.guiWidth() / 2 + 91;
        int y = g.guiHeight() - 39;
        long millis = System.currentTimeMillis();

        float health = Math.max(0.0f, player.getHealth());
        float max = Math.max((float) player.getAttributeValue(Attributes.MAX_HEALTH), health);
        float absorb = player.getAbsorptionAmount();
        int healthColor = player.hasEffect(MobEffects.WITHER) ? WITHER
                : player.hasEffect(MobEffects.POISON) ? POISON
                : player.isFullyFrozen() ? FROZEN : HEALTH;
        if (health <= 4.0f && (millis / 250L) % 2L == 0L) {
            healthColor = mix(healthColor, 0xFFFFFFFF, 0.45f);
        }

        int armorY;
        if (Option.HEALTH_BAR.on()) {
            bar(g, left, y, BAR_W, health / max, healthColor, false);
            if (absorb > 0.0f) {
                int w = Math.max(2, Math.round((BAR_W - 2) * Math.min(1.0f, absorb / max)));
                g.fill(left + 1, y + 1, left + 1 + w, y + 3, ABSORB);
            }
            String label = number(health) + " / " + number(max) + (absorb > 0.0f ? " +" + number(absorb) : "");
            small(g, font, label, left + (BAR_W - Math.round(font.width(label) * 0.7f)) / 2, y + 1, 0xFFFFFFFF);
            armorY = y - 11;
        } else {
            int healthHearts = (int) Math.ceil(max / 2.0f);
            int total = healthHearts + (int) Math.ceil(absorb / 2.0f);
            int rows = Math.max(1, (total + 9) / 10);
            int rowGap = Math.max(3, 10 - Math.max(0, rows - 2));
            for (int i = total - 1; i >= 0; i--) {
                int x = left + i % 10 * 8;
                int hy = y - i / 10 * rowGap;
                boolean golden = i >= healthHearts;
                float amount = golden ? absorb - (i - healthHearts) * 2.0f : health - i * 2.0f;
                icon(g, HEART, x, hy, golden ? ABSORB : healthColor, amount >= 2.0f ? 9 : amount > 0.0f ? 5 : 0);
            }
            armorY = y - (rows - 1) * rowGap - 10;
        }
        boolean keep = AtlasPalette.mode() != AtlasPalette.Mode.RAINBOW;
        if (keep) {
            AtlasPalette.beginRaw();
        }
        armor(g, player, left, armorY);
        if (keep) {
            AtlasPalette.endRaw();
        }

        // your own hunger stays while riding; the mount sits above it
        food(g, font, player, right, y, millis);
        boolean mounted = false;
        if (player.getVehicle() instanceof LivingEntity vehicle && vehicle.showVehicleHealth()) {
            mounted = true;
            mount(g, font, vehicle, right, y - 11);
        }
        air(g, player, right, mounted ? y - 21 : y - 10);
    }

    /**
     * The mount's bar, in red. Mounts have no hunger in the game: this is their health, which the game would draw
     * as hearts in place of your food.
     */
    private static void mount(GuiGraphicsExtractor g, Font font, LivingEntity vehicle, int right, int y) {
        float health = Math.max(0.0f, vehicle.getHealth());
        float max = Math.max((float) vehicle.getAttributeValue(Attributes.MAX_HEALTH), Math.max(1.0f, health));
        boolean keep = AtlasPalette.mode() != AtlasPalette.Mode.RAINBOW;
        if (keep) {
            AtlasPalette.beginRaw();
        }
        if (Option.FOOD_BAR.on()) {
            bar(g, right - BAR_W, y, BAR_W, health / max, MOUNT, true);
            String label = number(health) + " / " + number(max);
            small(g, font, label, right - BAR_W + (BAR_W - Math.round(font.width(label) * 0.7f)) / 2, y + 1, 0xFFFFFFFF);
        } else {
            // ten drumsticks for the whole of its health, whatever that is
            int units = health <= 0.0f ? 0 : Math.max(1, Math.round(health / max * 20.0f));
            for (int i = 0; i < 10; i++) {
                int fx = right - 9 - i * 8;
                AtlasFoodIcon.empty(g, fx, y);
                if (units - i * 2 >= 2) {
                    AtlasFoodIcon.full(g, fx, y, AtlasFoodIcon.RED, 255);
                } else if (units - i * 2 == 1) {
                    AtlasFoodIcon.half(g, fx, y, AtlasFoodIcon.RED, 255);
                }
            }
        }
        if (keep) {
            AtlasPalette.endRaw();
        }
    }

    private static void food(GuiGraphicsExtractor g, Font font, Player player, int right, int y, long millis) {
        int food = player.getFoodData().getFoodLevel();
        float saturation = player.getFoodData().getSaturationLevel();
        int color = player.hasEffect(MobEffects.HUNGER) ? FOOD_SICK : FOOD;
        FoodProperties held = player.getMainHandItem().get(DataComponents.FOOD);
        if (held == null) {
            held = player.getOffhandItem().get(DataComponents.FOOD);
        }
        float pulse = 0.35f + 0.3f * (float) Math.sin(millis / 220.0);
        int x = right - BAR_W;

        if (Option.FOOD_BAR.on()) {
            bar(g, x, y, BAR_W, food / 20.0f, color, true);
            if (held != null && food < 20) {
                int after = Math.min(20, food + held.nutrition());
                int from = right - 1 - Math.round((BAR_W - 2) * after / 20.0f);
                int to = right - 1 - Math.round((BAR_W - 2) * food / 20.0f);
                g.fill(from, y + 1, to, y + 8, alpha(color, pulse));
            }
            String label = food + " / 20";
            small(g, font, label, x + (BAR_W - Math.round(font.width(label) * 0.7f)) / 2, y + 1, 0xFFFFFFFF);
        } else {
            // drumsticks filled from the right like vanilla; the held food's gain blinks
            int[] meat = player.hasEffect(MobEffects.HUNGER) ? AtlasFoodIcon.SICK : AtlasFoodIcon.MEAT;
            int after = held != null && food < 20 ? Math.min(20, food + held.nutrition()) : food;
            boolean keep = AtlasPalette.mode() != AtlasPalette.Mode.RAINBOW;
            if (keep) {
                AtlasPalette.beginRaw();
            }
            for (int i = 0; i < 10; i++) {
                int fx = right - 9 - i * 8;
                AtlasFoodIcon.empty(g, fx, y);
                if (after > food && after - i * 2 > 0) {
                    int blink = Math.round(Math.clamp(pulse, 0.0f, 1.0f) * 255);
                    if (after - i * 2 >= 2) {
                        AtlasFoodIcon.full(g, fx, y, meat, blink);
                    } else {
                        AtlasFoodIcon.half(g, fx, y, meat, blink);
                    }
                }
                if (food - i * 2 >= 2) {
                    AtlasFoodIcon.full(g, fx, y, meat, 255);
                } else if (food - i * 2 == 1) {
                    AtlasFoodIcon.half(g, fx, y, meat, 255);
                }
            }
            if (keep) {
                AtlasPalette.endRaw();
            }
        }

        if (Option.SATURATION.on()) {
            float after = held == null ? saturation
                    : Math.min(saturation + held.saturation(), Math.min(20, food + held.nutrition()));
            rimSaturation(g, right, y, saturation, after, Math.round(Math.clamp(pulse, 0.0f, 1.0f) * 255));
        }
    }

    /** The hidden value as a golden frame: round the drumsticks, or round the part of the bar it covers. */
    private static void rimSaturation(GuiGraphicsExtractor g, int right, int y, float saturation, float after, int blink) {
        boolean keep = AtlasPalette.mode() != AtlasPalette.Mode.RAINBOW;
        if (keep) {
            AtlasPalette.beginRaw();
        }
        if (Option.FOOD_BAR.on()) {
            int now = Math.round(BAR_W * Math.clamp(saturation / 20.0f, 0.0f, 1.0f));
            int next = Math.round(BAR_W * Math.clamp(after / 20.0f, 0.0f, 1.0f));
            if (next > now) {
                frame(g, right - next, right - now, y, alpha(SATURATION, blink / 255.0f), now == 0);
            }
            if (now > 0) {
                frame(g, right - now, right, y, SATURATION, true);
            }
        } else {
            int now = (int) Math.ceil(saturation - 0.05f);
            int next = (int) Math.ceil(after - 0.05f);
            for (int i = 0; i < 10; i++) {
                int fx = right - 9 - i * 8;
                if (next > now && next - i * 2 > 0) {
                    AtlasFoodIcon.rim(g, fx, y, next - i * 2 == 1, blink);
                }
                if (now - i * 2 > 0) {
                    AtlasFoodIcon.rim(g, fx, y, now - i * 2 == 1, 255);
                }
            }
        }
        if (keep) {
            AtlasPalette.endRaw();
        }
    }

    /** A one pixel frame on the bar's own edge, from x0 to x1; {@code closed} also draws its right side. */
    private static void frame(GuiGraphicsExtractor g, int x0, int x1, int y, int color, boolean closed) {
        g.fill(x0, y, x1, y + 1, color);
        g.fill(x0, y + 8, x1, y + 9, color);
        g.fill(x0, y + 1, x0 + 1, y + 8, color);
        if (closed) {
            g.fill(x1 - 1, y + 1, x1, y + 8, color);
        }
    }

    private static void air(GuiGraphicsExtractor g, Player player, int right, int y) {
        int max = player.getMaxAirSupply();
        int air = Math.clamp(player.getAirSupply(), 0, max);
        boolean under = player.level().getFluidState(BlockPos.containing(player.getX(), player.getEyeY(), player.getZ()))
                .is(FluidTags.WATER);
        if (!under && air >= max) {
            return;
        }
        int x = right - BAR_W;
        g.fill(x, y + 2, right, y + 7, OUTLINE);
        g.fill(x + 1, y + 3, right - 1, y + 6, EMPTY);
        int w = Math.round((BAR_W - 2) * air / (float) max);
        g.fill(right - 1 - w, y + 3, right - 1, y + 6, TEAL);
    }

    // ---- armor -------------------------------------------------------------------------------------------------------

    private static void armor(GuiGraphicsExtractor g, Player player, int left, int y) {
        int armor = player.getArmorValue();
        if (armor <= 0) {
            return;
        }
        // one colour per armor point, in the order head, chest, legs, feet
        List<Integer> points = new ArrayList<>(24);
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            double[] value = {0.0};
            stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).forEach(slot, (attribute, modifier) -> {
                if (attribute.equals(Attributes.ARMOR) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                    value[0] += modifier.amount();
                }
            });
            int color = Option.ARMOR_COLORS.on() ? materialColor(stack) : TEAL;
            for (int i = 0; i < (int) value[0]; i++) {
                points.add(color);
            }
        }
        while (points.size() < armor) {
            points.add(TEAL); // armor that is not from a worn piece (commands, plugins)
        }

        if (Option.HEALTH_BAR.on()) {
            g.fill(left, y + 2, left + BAR_W, y + 9, OUTLINE);
            g.fill(left + 1, y + 3, left + BAR_W - 1, y + 8, EMPTY);
            for (int i = 0; i < Math.min(20, armor); i++) {
                int x0 = left + 1 + i * (BAR_W - 2) / 20;
                int x1 = left + 1 + (i + 1) * (BAR_W - 2) / 20;
                g.fill(x0, y + 3, x1, y + 8, points.get(i));
            }
        } else {
            for (int i = 0; i < 10; i++) {
                int x = left + i * 8;
                if (i * 2 + 1 < armor) {
                    icon(g, SHIELD, x, y, points.get(i * 2), 9);
                } else if (i * 2 < armor) {
                    icon(g, SHIELD, x, y, points.get(i * 2), 5);
                } else {
                    icon(g, SHIELD, x, y, TEAL, 0);
                }
            }
        }
    }

    private static int materialColor(ItemStack stack) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        if (dyed != null) {
            return 0xFF000000 | dyed.rgb();
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (id.startsWith("leather")) return 0xFF9C6B43;
        if (id.startsWith("chainmail")) return 0xFF8B8F99;
        if (id.startsWith("copper")) return 0xFFD9774E;
        if (id.startsWith("iron")) return 0xFFDCE0E8;
        if (id.startsWith("golden")) return 0xFFF2C94C;
        if (id.startsWith("diamond")) return 0xFF4FE0DA;
        if (id.startsWith("netherite")) return 0xFF7A5C78;
        if (id.startsWith("turtle")) return 0xFF4FA85A;
        return TEAL;
    }

    // ---- effects -----------------------------------------------------------------------------------------------------

    public static void drawEffects(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || (mc.gui.screen() != null && mc.gui.screen().showsActiveEffects())) {
            return;
        }
        List<MobEffectInstance> effects = new ArrayList<>(mc.player.getActiveEffects());
        effects.removeIf(e -> !e.showIcon());
        effects.sort((a, b) -> {
            int good = Boolean.compare(b.getEffect().value().isBeneficial(), a.getEffect().value().isBeneficial());
            return good != 0 ? good : Integer.compare(b.getDuration(), a.getDuration());
        });
        Font font = mc.font;
        int w = 28;
        int h = 34;
        int perRow = Math.max(1, (g.guiWidth() / 2) / (w + 3));
        for (int i = 0; i < effects.size(); i++) {
            MobEffectInstance e = effects.get(i);
            int x = g.guiWidth() - 4 - w - (i % perRow) * (w + 3);
            int y = 4 + (i / perRow) * (h + 3);
            boolean good = e.getEffect().value().isBeneficial();
            int accent = good ? TEAL : HEALTH;
            boolean ending = e.endsWithin(200) && (System.currentTimeMillis() / 300L) % 2L == 0L;
            AtlasTheme.fillRoundedRect(g, x, y, w, h, 5, 0xE016132B);
            AtlasTheme.drawRoundedStroke(g, x, y, w, h, 5, alpha(accent, ending ? 0.3f : 0.85f));
            g.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(e.getEffect()), x + 5, y + 3, 18, 18);
            if (e.getAmplifier() > 0) {
                String level = roman(e.getAmplifier() + 1);
                small(g, font, level, x + w - 3 - Math.round(font.width(level) * 0.7f), y + 2, 0xFFFFE27A);
            }
            String time = e.isInfiniteDuration() ? "∞" : clock(e.getDuration() / 20);
            small(g, font, time, x + (w - Math.round(font.width(time) * 0.7f)) / 2, y + 24, ending ? accent : 0xFFEDE8F5);
        }
    }

    private static String clock(int seconds) {
        if (seconds >= 3600) {
            return seconds / 3600 + "sa";
        }
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    private static String roman(int n) {
        String[] r = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 1 && n <= r.length ? r[n - 1] : Integer.toString(n);
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------

    /** A 9 px tall bar; {@code fromRight} drains towards the right edge like vanilla's food. */
    private static void bar(GuiGraphicsExtractor g, int x, int y, int w, float fraction, int color, boolean fromRight) {
        g.fill(x + 1, y, x + w - 1, y + 9, OUTLINE);
        g.fill(x, y + 1, x + w, y + 8, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + 8, EMPTY);
        int fw = Math.round((w - 2) * Math.clamp(fraction, 0.0f, 1.0f));
        int x0 = fromRight ? x + w - 1 - fw : x + 1;
        g.fillGradient(x0, y + 1, x0 + fw, y + 8, mix(color, 0xFFFFFFFF, 0.18f), mix(color, 0xFF000000, 0.28f));
    }

    /** A 9x9 pixel icon; {@code filled} columns (from the left) take the colour, the rest is an empty socket. */
    private static void icon(GuiGraphicsExtractor g, String[] shape, int x, int y, int color, int filled) {
        int light = mix(color, 0xFFFFFFFF, 0.55f);
        int dark = mix(color, 0xFF000000, 0.3f);
        AtlasShapes pixels = new AtlasShapes(); // one element for the whole icon, not one per pixel
        for (int row = 0; row < shape.length; row++) {
            String line = shape[row];
            for (int col = 0; col < line.length(); col++) {
                char c = line.charAt(col);
                if (c == '.') {
                    continue;
                }
                int argb = c == '#' ? OUTLINE : col >= filled ? EMPTY : c == '*' ? light : c == '-' ? dark : color;
                pixels.rect(x + col, y + row, x + col + 1, y + row + 1, argb);
            }
        }
        pixels.draw(g);
    }

    private static void small(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(0.7f, 0.7f);
        g.text(font, text, 0, 0, color, true);
        g.pose().popMatrix();
    }

    private static String number(float v) {
        return Integer.toString((int) Math.ceil(v));
    }

    private static int alpha(int argb, float a) {
        return (Math.round(Math.clamp(a, 0.0f, 1.0f) * 255.0f) << 24) | (argb & 0xFFFFFF);
    }

    private static int mix(int a, int b, float t) {
        int[] out = new int[3];
        for (int i = 0; i < 3; i++) {
            int shift = 16 - i * 8;
            out[i] = Math.round(((a >> shift) & 0xFF) * (1.0f - t) + ((b >> shift) & 0xFF) * t);
        }
        return (a & 0xFF000000) | (out[0] << 16) | (out[1] << 8) | out[2];
    }
}
