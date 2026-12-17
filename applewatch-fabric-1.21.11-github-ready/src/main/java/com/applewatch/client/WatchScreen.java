package com.applewatch.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WatchScreen extends Screen {
    private static final String[] TABS = {"Time", "Fit", "GPS", "Stop", "Env"};
    private static final String[] TITLES = {"Clock", "Fitness", "Compass", "Stopwatch", "Environment"};

    private static final int WHITE = 0xFFFFFFFF, GRAY = 0xFF8E8E93, DARK = 0xFF2C2C2E;
    private static final int RED = 0xFFFF2D55, GREEN = 0xFFA4FF00, CYAN = 0xFF00E5E5, ORANGE = 0xFFFF9F0A;

    private static int tab = 0;

    // Stopwatch state (kept while the game is running)
    private static boolean swRunning = false;
    private static long swStart = 0, swAccum = 0;
    private static final List<String> laps = new ArrayList<>();

    // Waypoints (kept while the game is running)
    private static final List<double[]> waypoints = new ArrayList<>();
    private static int selectedWp = -1;

    private final int bw = 170, bh = 190;
    private int left, top;

    public WatchScreen() {
        super(Component.literal("Apple Watch"));
    }

    @Override
    protected void init() {
        left = (width - bw) / 2;
        top = (height - bh - 28) / 2;
        rebuild();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void rebuild() {
        clearWidgets();

        int tw = 34, gap = 2;
        int total = TABS.length * tw + (TABS.length - 1) * gap;
        int x0 = (width - total) / 2;
        int y = top + bh + 6;
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            addRenderableWidget(Button.builder(Component.literal(TABS[i]), b -> {
                tab = idx;
                rebuild();
            }).bounds(x0 + i * (tw + gap), y, tw, 20).build());
        }

        int by = top + bh - 26;
        if (tab == 2) {
            int w = 34, g = 3, bx = left + (bw - (4 * w + 3 * g)) / 2;
            addRenderableWidget(Button.builder(Component.literal("Pin"), b -> pinWaypoint()).bounds(bx, by, w, 16).build());
            addRenderableWidget(Button.builder(Component.literal("Next"), b -> nextWaypoint()).bounds(bx + (w + g), by, w, 16).build());
            addRenderableWidget(Button.builder(Component.literal("Del"), b -> deleteWaypoint()).bounds(bx + 2 * (w + g), by, w, 16).build());
            addRenderableWidget(Button.builder(Component.literal("Share"), b -> shareLocation()).bounds(bx + 3 * (w + g), by, w, 16).build());
        } else if (tab == 3) {
            int w = 48, g = 4, bx = left + (bw - (3 * w + 2 * g)) / 2;
            addRenderableWidget(Button.builder(Component.literal(swRunning ? "Stop" : "Start"), b -> {
                toggleStopwatch();
                rebuild();
            }).bounds(bx, by, w, 16).build());
            addRenderableWidget(Button.builder(Component.literal("Lap"), b -> {
                if (swRunning) {
                    laps.add(0, fmtStopwatch(elapsedNanos()));
                    if (laps.size() > 4) laps.remove(laps.size() - 1);
                }
            }).bounds(bx + (w + g), by, w, 16).build());
            addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
                swRunning = false;
                swAccum = 0;
                laps.clear();
                rebuild();
            }).bounds(bx + 2 * (w + g), by, w, 16).build());
        }
    }

    // ---------- actions ----------

    private void pinWaypoint() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        waypoints.add(new double[]{p.getX(), p.getY(), p.getZ()});
        if (waypoints.size() > 5) waypoints.remove(0);
        selectedWp = waypoints.size() - 1;
    }

    private void nextWaypoint() {
        if (waypoints.isEmpty()) return;
        selectedWp = (selectedWp + 1) % waypoints.size();
    }

    private void deleteWaypoint() {
        if (selectedWp >= 0 && selectedWp < waypoints.size()) {
            waypoints.remove(selectedWp);
            selectedWp = waypoints.isEmpty() ? -1 : Math.min(selectedWp, waypoints.size() - 1);
        }
    }

    private void shareLocation() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        p.connection.sendChat(String.format(Locale.ROOT, "My location: X %d, Y %d, Z %d",
                (int) Math.floor(p.getX()), (int) Math.floor(p.getY()), (int) Math.floor(p.getZ())));
    }

    private void toggleStopwatch() {
        if (swRunning) {
            swAccum = elapsedNanos();
            swRunning = false;
        } else {
            swStart = System.nanoTime();
            swRunning = true;
        }
    }

    private long elapsedNanos() {
        return swRunning ? swAccum + (System.nanoTime() - swStart) : swAccum;
    }

    private static String fmtStopwatch(long nanos) {
        long cs = nanos / 10_000_000L;
        long m = cs / 6000, s = (cs / 100) % 60, c = cs % 100;
        return String.format(Locale.ROOT, "%02d:%02d.%02d", m, s, c);
    }

    // ---------- rendering ----------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        ClientLevel lv = mc.level;
        if (p == null || lv == null) return;

        int cx = left + bw / 2;

        // straps
        g.fill(cx - 45, top - 45, cx + 45, top + 12, 0xFF3A3A44);
        g.fill(cx - 45, top + bh - 12, cx + 45, top + bh + 3, 0xFF3A3A44);
        for (int i = 0; i < 4; i++) g.fill(cx - 3, top - 40 + i * 12, cx + 3, top - 37 + i * 12, 0xFF22222A);

        // case + crown
        g.fill(left + bw, top + 40, left + bw + 5, top + 64, 0xFFB0B6BC);
        g.fill(left + bw, top + 90, left + bw + 3, top + 112, 0xFF7A8086);
        roundRect(g, left, top, left + bw, top + bh, 0xFFB0B6BC);
        roundRect(g, left + 3, top + 3, left + bw - 3, top + bh - 3, 0xFF111114);

        int sx = left + 8, sy = top + 8, sw = bw - 16;

        // header
        g.drawString(font, TITLES[tab], sx + 2, sy + 2, ORANGE, false);
        String now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        g.drawString(font, now, sx + sw - font.width(now) - 2, sy + 2, WHITE, false);

        switch (tab) {
            case 0 -> renderTime(g, p, lv, cx, sy);
            case 1 -> renderFitness(g, p, cx, sy, sw);
            case 2 -> renderGps(g, p, lv, cx, sy, sw);
            case 3 -> renderStopwatch(g, cx, sy);
            default -> renderEnv(g, p, lv, sx, sy);
        }
    }

    private void renderTime(GuiGraphics g, LocalPlayer p, ClientLevel lv, int cx, int sy) {
        LocalTime t = LocalTime.now();
        big(g, t.format(DateTimeFormatter.ofPattern("HH:mm")), cx, sy + 24, 4f, WHITE);
        g.drawCenteredString(font, t.format(DateTimeFormatter.ofPattern(":ss")), cx, sy + 62, GRAY);
        g.drawCenteredString(font, LocalDate.now().format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)), cx, sy + 76, RED);

        g.fill(cx - 60, sy + 92, cx + 60, sy + 93, DARK);

        long dayTime = lv.getDayTime();
        long tod = Math.floorMod(dayTime, 24000L);
        int h = (int) ((tod / 1000 + 6) % 24);
        int m = (int) ((tod % 1000) * 60 / 1000);
        g.drawCenteredString(font, "Minecraft", cx, sy + 100, GRAY);
        big(g, String.format(Locale.ROOT, "%02d:%02d", h, m), cx, sy + 112, 2f, CYAN);
        g.drawCenteredString(font, "Day " + (dayTime / 24000L) + "  \u2022  " + phaseOfDay(tod), cx, sy + 134, WHITE);
        String w = lv.isThundering() ? "Thunderstorm" : lv.isRaining() ? "Rain" : "Clear skies";
        g.drawCenteredString(font, w, cx, sy + 146, GRAY);
    }

    private void renderFitness(GuiGraphics g, LocalPlayer p, int cx, int sy, int sw) {
        float hp = Mth.clamp(p.getHealth() / Math.max(1f, p.getMaxHealth()), 0f, 1f);
        float food = Mth.clamp(p.getFoodData().getFoodLevel() / 20f, 0f, 1f);
        float xp = Mth.clamp(p.experienceProgress, 0f, 1f);

        int ry = sy + 62;
        ring(g, cx, ry, 38, 6, 1f, 0xFF3A0F18, 0xFF3A0F18);
        ring(g, cx, ry, 38, 6, hp, RED, 0xFF3A0F18);
        ring(g, cx, ry, 29, 6, food, GREEN, 0xFF223000);
        ring(g, cx, ry, 20, 6, xp, CYAN, 0xFF003A3A);

        Vec3 v = p.getDeltaMovement();
        double speed = Math.hypot(v.x, v.z) * 20.0;
        double hpFrac = p.getHealth() / Math.max(1f, p.getMaxHealth());
        double bpm = 62 + (1 - hpFrac) * 50 + (p.isSprinting() ? 40 : speed > 1.0 ? 12 : 0)
                + 3 * Math.sin(System.currentTimeMillis() / 300.0);

        int ty = sy + 108;
        g.drawString(font, "Move", cx - 70, ty, RED, false);
        g.drawString(font, String.format(Locale.ROOT, "%.0f/%.0f HP", p.getHealth(), p.getMaxHealth()), cx - 70, ty + 10, WHITE, false);
        g.drawString(font, "Eat", cx - 18, ty, GREEN, false);
        g.drawString(font, p.getFoodData().getFoodLevel() + "/20", cx - 18, ty + 10, WHITE, false);
        g.drawString(font, "Level", cx + 32, ty, CYAN, false);
        g.drawString(font, String.valueOf(p.experienceLevel), cx + 32, ty + 10, WHITE, false);

        g.drawString(font, "\u2665 " + (int) bpm + " BPM", cx - 70, ty + 26, RED, false);
        g.drawString(font, String.format(Locale.ROOT, "%.1f blocks/s", speed), cx - 70, ty + 37, WHITE, false);
        g.drawString(font, "Armor " + p.getArmorValue(), cx + 18, ty + 26, GRAY, false);
    }

    private void renderGps(GuiGraphics g, LocalPlayer p, ClientLevel lv, int cx, int sy, int sw) {
        int ccy = sy + 58, r = 34;
        ring(g, cx, ccy, r, 2, 1f, 0xFF3A3A3C, 0xFF3A3A3C);

        float yaw = p.getYRot();
        drawCardinal(g, "N", Mth.wrapDegrees(180f - yaw), cx, ccy, 26, RED);
        drawCardinal(g, "E", Mth.wrapDegrees(-90f - yaw), cx, ccy, 26, WHITE);
        drawCardinal(g, "S", Mth.wrapDegrees(0f - yaw), cx, ccy, 26, WHITE);
        drawCardinal(g, "W", Mth.wrapDegrees(90f - yaw), cx, ccy, 26, WHITE);
        g.fill(cx - 1, ccy - 1, cx + 2, ccy + 2, WHITE);

        String wpLine = "No waypoint - tap Pin";
        if (selectedWp >= 0 && selectedWp < waypoints.size()) {
            double[] w = waypoints.get(selectedWp);
            double dx = w[0] - p.getX(), dz = w[2] - p.getZ();
            double dist = Math.hypot(dx, dz);
            float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            double rel = Math.toRadians(Mth.wrapDegrees(targetYaw - yaw));
            for (int i = 4; i <= 20; i += 2) {
                int px = cx + (int) Math.round(Math.sin(rel) * i);
                int py = ccy - (int) Math.round(Math.cos(rel) * i);
                g.fill(px - 1, py - 1, px + 1, py + 1, GREEN);
            }
            int ex = cx + (int) Math.round(Math.sin(rel) * 22), ey = ccy - (int) Math.round(Math.cos(rel) * 22);
            g.fill(ex - 2, ey - 2, ex + 3, ey + 3, GREEN);
            wpLine = String.format(Locale.ROOT, "WP %d/%d  %d m", selectedWp + 1, waypoints.size(), (int) dist);
        }

        BlockPos pos = p.blockPosition();
        String biome = pretty(lv.getBiome(pos).getRegisteredName());
        String dim = lv.dimension().toString();
        String dimName = dim.contains("the_nether") ? "Nether" : dim.contains("the_end") ? "The End" : "Overworld";

        int ty = sy + 98;
        g.drawCenteredString(font, String.format(Locale.ROOT, "X %d  Y %d  Z %d", pos.getX(), pos.getY(), pos.getZ()), cx, ty, WHITE);
        g.drawCenteredString(font, biome, cx, ty + 11, CYAN);
        g.drawCenteredString(font, dimName + "  \u2022  facing " + cap(p.getDirection().getSerializedName()), cx, ty + 22, GRAY);
        g.drawCenteredString(font, wpLine, cx, ty + 33, GREEN);
    }

    private void renderStopwatch(GuiGraphics g, int cx, int sy) {
        big(g, fmtStopwatch(elapsedNanos()), cx, sy + 30, 2.6f, swRunning ? ORANGE : WHITE);
        g.fill(cx - 60, sy + 62, cx + 60, sy + 63, DARK);
        if (laps.isEmpty()) {
            g.drawCenteredString(font, "No laps yet", cx, sy + 72, GRAY);
        } else {
            for (int i = 0; i < laps.size(); i++) {
                g.drawCenteredString(font, "Lap " + (laps.size() - i) + "   " + laps.get(i), cx, sy + 70 + i * 12, i == 0 ? WHITE : GRAY);
            }
        }
    }

    private void renderEnv(GuiGraphics g, LocalPlayer p, ClientLevel lv, int sx, int sy) {
        BlockPos pos = p.blockPosition();
        int bl = lv.getBrightness(LightLayer.BLOCK, pos);
        int sl = lv.getBrightness(LightLayer.SKY, pos);
        long tod = Math.floorMod(lv.getDayTime(), 24000L);
        boolean night = tod >= 13000;
        long ticksLeft = night ? 24000 - tod : 13000 - tod;
        long secs = ticksLeft / 20;
        boolean canSleep = (tod >= 12542 && tod < 23460) || lv.isThundering();
        boolean risk = bl == 0 && (sl == 0 || night);

        int x = sx + 4, y = sy + 24;
        row(g, "Weather", lv.isThundering() ? "Thunderstorm" : lv.isRaining() ? "Rain" : "Clear", x, y, CYAN);
        row(g, "Block light", String.valueOf(bl), x, y + 16, WHITE);
        row(g, "Sky light", String.valueOf(sl), x, y + 32, WHITE);
        row(g, night ? "Sunrise in" : "Nightfall in", String.format(Locale.ROOT, "%d:%02d", secs / 60, secs % 60), x, y + 48, ORANGE);
        row(g, "Can sleep", canSleep ? "Yes" : "No", x, y + 64, canSleep ? GREEN : GRAY);
        row(g, "Mob risk", risk ? "HIGH" : "Low", x, y + 80, risk ? RED : GREEN);
        row(g, "Altitude", (pos.getY() - 63) + " m (sea lvl)", x, y + 96, WHITE);
    }

    // ---------- helpers ----------

    private void row(GuiGraphics g, String label, String value, int x, int y, int color) {
        g.drawString(font, label, x, y, GRAY, false);
        g.drawString(font, value, x, y + 9, color, false);
    }

    private void drawCardinal(GuiGraphics g, String s, float relDeg, int cx, int cy, int r, int color) {
        double a = Math.toRadians(relDeg);
        int x = cx + (int) Math.round(Math.sin(a) * r);
        int y = cy - (int) Math.round(Math.cos(a) * r);
        g.drawString(font, s, x - font.width(s) / 2, y - 4, color, false);
    }

    private void big(GuiGraphics g, String s, int cx, int y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate((float) cx, (float) y);
        g.pose().scale(scale, scale);
        g.drawString(font, s, -font.width(s) / 2, 0, color, false);
        g.pose().popMatrix();
    }

    private void roundRect(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        g.fill(x1 + 3, y1, x2 - 3, y2, color);
        g.fill(x1, y1 + 3, x2, y2 - 3, color);
        g.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, color);
    }

    private void ring(GuiGraphics g, int cx, int cy, int r, int th, float frac, int color, int bg) {
        int steps = (int) (2 * Math.PI * r);
        int lit = (int) (steps * Mth.clamp(frac, 0f, 1f));
        for (int i = 0; i < steps; i++) {
            double a = -Math.PI / 2 + 2 * Math.PI * i / steps;
            int x = cx + (int) Math.round(Math.cos(a) * r) - th / 2;
            int y = cy + (int) Math.round(Math.sin(a) * r) - th / 2;
            g.fill(x, y, x + th, y + th, i < lit ? color : bg);
        }
    }

    private static String phaseOfDay(long tod) {
        if (tod < 12000) return "Day";
        if (tod < 13000) return "Dusk";
        if (tod < 23000) return "Night";
        return "Dawn";
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String pretty(String id) {
        int i = id.indexOf(':');
        if (i >= 0) id = id.substring(i + 1);
        StringBuilder sb = new StringBuilder();
        for (String part : id.split("_")) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(cap(part));
        }
        return sb.toString();
    }
}
