package dev.earthclient.gui;

import dev.earthclient.config.Config;
import dev.earthclient.render.Painter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static dev.earthclient.render.Painter.alpha;
import static dev.earthclient.render.Painter.mix;

/** Flat dashboard: categories down the side, sections across the top. */
public final class MenuScreen extends Screen {
    private static final int BG = 0xF50E1311, BAR = 0xFF141B17, ROWBG = 0xFF18211C, HOVER = 0xFF223027,
            OFF = 0xFF324139, TEXT = 0xFFF1F7F0, MUTED = 0xFF8AA294;
    private static final int TOP = 32, SIDE = 92, ROW = 24;
    private static final String VERSION = "v14";
    private static boolean secret;
    private static int group, section;

    private final Map<String, Float> anim = new HashMap<>();
    private float open, scroll, scrollTarget, tabAt = -1, sectionAt = -1, dt;
    private long last = System.currentTimeMillis();
    private Config.Option picking, sliding, typing;
    private int pickDrag; // 1 = square, 2 = hue, 3 = alpha
    private final float[] hsv = new float[3];
    private int x, y, w, h;

    public MenuScreen() { super(Component.literal("Earth Client")); }

    @Override
    protected void init() {
        w = Math.min(width - 12, 440);
        h = Math.min(height - 12, 260);
        x = (width - w) / 2;
        y = (height - h) / 2;
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, alpha(0xFF000000, Config.num("ui.dim")));
    }

    @Override
    public void onClose() {
        Config.save();
        super.onClose();
    }

    private String sectionName() { return secret ? "Hidden" : Config.SECTIONS[group][section]; }
    private List<Config.Option> options() { return Config.in(sectionName()); }
    private int groupY(int i) { return y + 34 + i * 20; }
    private int chipW(int i) { return font.width(Config.SECTIONS[group][i]) + 16; }
    private int chipX(int i) {
        int at = x + SIDE + 8;
        for (int k = 0; k < i; k++) at += chipW(k) + 4;
        return at;
    }
    private boolean onVersion(double mx, double my) { return inside(mx, my, x + 6, y + h - 16, 34, 13); }
    private int rowX() { return x + SIDE + 6; }
    private int rowW() { return w - SIDE - 12; }
    private int rowY(int i) { return y + TOP + 4 + i * ROW - Math.round(scroll); }
    private int track() { return Math.min(70, rowW() / 4); }

    /** Frame-rate independent easing towards a target. */
    private float ease(float from, float to) { return from + (to - from) * (1 - (float) Math.exp(-dt * 16)); }

    private float eased(String key, float target) {
        float value = ease(anim.getOrDefault(key, target), target);
        anim.put(key, value);
        return value;
    }

    private static void round(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x + 2, y, x + w - 2, y + 1, c);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, c);
        g.fill(x, y + 2, x + w, y + h - 2, c);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, c);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, c);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        long now = System.currentTimeMillis();
        dt = Math.min(.05f, (now - last) / 1000f) * Config.num("ui.anim");
        last = now;
        open = ease(open, 1);
        int accent = Config.color("ui.accent") | 0xFF000000;

        g.pose().pushMatrix();
        g.pose().translate(0, (1 - open) * 18);
        round(g, x + 2, y + 3, w, h, 0x60000000);
        round(g, x, y, w, h, BG);
        round(g, x, y, SIDE, h, BAR);
        Earth.globe(g, x + 8, y + 10, accent);
        g.drawString(font, "Earth Client", x + 21, y + 11, TEXT, false);

        // groups down the side, with a sliding highlight
        tabAt = tabAt < 0 ? group : ease(tabAt, group);
        if (!secret) {
            int gy = y + 34 + Math.round(tabAt * 20);
            round(g, x + 5, gy, SIDE - 10, 18, alpha(accent, .22f));
            g.fill(x + 5, gy + 4, x + 7, gy + 14, accent);
        }
        for (int i = 0; i < Config.GROUPS.length; i++) {
            boolean lit = (!secret && i == group) || inside(mx, my, x + 5, groupY(i), SIDE - 10, 18);
            g.drawString(font, Config.GROUPS[i], x + 14, groupY(i) + 5, lit ? TEXT : MUTED, false);
        }

        // sections as chips across the top
        if (secret) {
            g.drawString(font, "Hidden", x + SIDE + 10, y + 12, accent, false);
        } else {
            sectionAt = sectionAt < 0 ? chipX(section) - x : ease(sectionAt, chipX(section) - x);
            round(g, x + Math.round(sectionAt), y + 7, chipW(section), 18, alpha(accent, .3f));
            for (int i = 0; i < Config.SECTIONS[group].length; i++) {
                boolean lit = i == section || inside(mx, my, chipX(i), y + 7, chipW(i), 18);
                g.drawString(font, Config.SECTIONS[group][i], chipX(i) + 8, y + 12, lit ? TEXT : MUTED, false);
            }
        }
        g.fill(x + SIDE + 8, y + TOP - 2, x + w - 8, y + TOP - 1, 0x22FFFFFF);

        int fps = minecraft.getFps();
        g.drawString(font, fps + " FPS", x + 9, y + h - 44, fps >= 60 ? 0xFF7CE38B : 0xFFE9B96E, false);
        g.drawString(font, "Reset tab", x + 9, y + h - 31, inside(mx, my, x + 5, y + h - 35, SIDE - 10, 15) ? TEXT : MUTED, false);
        g.drawString(font, VERSION, x + 9, y + h - 13, onVersion(mx, my) || secret ? accent : MUTED, false);

        scroll = ease(scroll, scrollTarget);
        List<Config.Option> list = options();
        g.enableScissor(rowX(), y + TOP + 2, rowX() + rowW(), y + h - 11);
        for (int i = 0; i < list.size(); i++) {
            if (rowY(i) + ROW < y + TOP || rowY(i) > y + h) continue;
            row(g, list.get(i), rowY(i), mx, my, accent);
        }
        g.disableScissor();

        if (picking != null) picker(g);
        g.pose().popMatrix();
    }

    private void row(GuiGraphics g, Config.Option o, int ry, int mx, int my, int accent) {
        int rx = rowX(), rw = rowW(), right = rx + rw - 6;
        float hover = eased(o.key + ".h", picking == null && inside(mx, my, rx, ry, rw, ROW - 2) ? 1 : 0);
        round(g, rx, ry, rw, ROW - 2, mix(ROWBG, HOVER, hover));
        int labelRoom = rw - 14;
        switch (o.type) {
            case TOGGLE -> {
                float t = eased(o.key, o.value);
                round(g, right - 22, ry + 5, 22, 11, mix(OFF, accent, t));
                round(g, right - 20 + Math.round(t * 11), ry + 6, 9, 9, TEXT);
                labelRoom -= 28;
            }
            case SLIDER -> {
                int len = track(), sx = right - len;
                int fill = Math.round(eased(o.key, (o.value - o.min) / (o.max - o.min)) * len);
                g.fill(sx, ry + 9, sx + len, ry + 12, OFF);
                g.fill(sx, ry + 9, sx + fill, ry + 12, accent);
                round(g, sx + fill - 3, ry + 6, 7, 9, TEXT);
                String text = o.whole() ? String.valueOf(Math.round(o.value)) : String.format("%.2f", o.value);
                g.drawString(font, text, sx - 7 - font.width(text), ry + 7, MUTED, false);
                labelRoom -= len + 40;
            }
            case CHOICE -> {
                String text = "< " + o.choices[Math.round(o.value)] + " >";
                g.drawString(font, text, right - font.width(text), ry + 7, accent, false);
                labelRoom -= font.width(text) + 8;
            }
            case COLOR -> {
                round(g, right - 22, ry + 4, 22, 13, TEXT);
                g.fill(right - 20, ry + 6, right - 2, ry + 15, o.color | 0xFF000000);
                labelRoom -= 28;
            }
            case ACTION -> {
                round(g, right - 30, ry + 4, 30, 13, mix(OFF, accent, hover));
                g.drawString(font, "Run", right - 24, ry + 7, TEXT, false);
                labelRoom -= 38;
            }
            case TEXT -> {
                String text = font.plainSubstrByWidth(o.text + (typing == o ? "_" : ""), rw / 2);
                g.drawString(font, text, right - font.width(text), ry + 7, typing == o ? accent : MUTED, false);
                labelRoom -= rw / 2 + 8;
            }
        }
        g.drawString(font, font.plainSubstrByWidth(o.label, Math.max(20, labelRoom)), rx + 7, ry + 7, TEXT, false);
    }

    // ---------------- colour picker ----------------

    private int pickX() { return x + w / 2 - 75; }
    private int pickY() { return y + h / 2 - 75; }

    private void picker(GuiGraphics g) {
        int px = pickX(), py = pickY();
        g.fill(x, y, x + w, y + h, 0xA0000000);
        g.fill(px, py, px + 150, py + 150, BAR);
        g.drawString(font, picking.label, px + 10, py + 8, TEXT, false);
        for (int i = 0; i < 130; i += 2) {
            g.fillGradient(px + 10 + i, py + 22, px + 12 + i, py + 102, Painter.hsv(hsv[0], i / 129f, 1, 255), 0xFF000000);
            g.fill(px + 10 + i, py + 108, px + 12 + i, py + 118, Painter.hsv(i / 129f, 1, 1, 255));
            g.fill(px + 10 + i, py + 126, px + 12 + i, py + 136, mix(0xFF000000, picking.color | 0xFF000000, i / 129f));
        }
        marker(g, px + 10 + Math.round(hsv[1] * 129), py + 22 + Math.round((1 - hsv[2]) * 79));
        marker(g, px + 10 + Math.round(hsv[0] * 129), py + 113);
        marker(g, px + 10 + Math.round((picking.color >>> 24) / 255f * 129), py + 131);
        g.drawString(font, "Opacity " + Math.round((picking.color >>> 24) / 2.55f) + "%", px + 10, py + 139, MUTED, false);
    }

    private static void marker(GuiGraphics g, int mx, int my) {
        g.fill(mx - 3, my - 3, mx + 4, my + 4, 0xFF000000);
        g.fill(mx - 2, my - 2, mx + 3, my + 3, 0xFFFFFFFF);
    }

    private void pickAt(double mx, double my) {
        float fx = clamp((float) (mx - pickX() - 10) / 129f);
        int a = picking.color >>> 24;
        if (pickDrag == 1) {
            hsv[1] = fx;
            hsv[2] = 1 - clamp((float) (my - pickY() - 22) / 79f);
        } else if (pickDrag == 2) {
            hsv[0] = Math.min(fx, .999f);
        } else if (pickDrag == 3) {
            a = Math.round(fx * 255);
        }
        picking.color = Painter.hsv(hsv[0], hsv[1], hsv[2], a);
    }

    private static float clamp(float f) { return Math.max(0, Math.min(1, f)); }

    private void slideTo(double mx) {
        int len = track();
        float t = clamp((float) (mx - (rowX() + rowW() - 6 - len)) / len);
        float value = sliding.min + t * (sliding.max - sliding.min);
        sliding.value = sliding.whole() ? Math.round(value) : value;
    }

    // ---------------- input ----------------

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void select(int newGroup, int newSection) {
        if (newGroup != group) sectionAt = -1;
        secret = false;
        group = newGroup;
        section = newSection;
        scroll = scrollTarget = 0;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double mx = event.x(), my = event.y();
        typing = null;
        if (picking != null) {
            int px = pickX(), py = pickY();
            if (inside(mx, my, px + 10, py + 22, 130, 80)) pickDrag = 1;
            else if (inside(mx, my, px + 10, py + 106, 130, 14)) pickDrag = 2;
            else if (inside(mx, my, px + 10, py + 124, 130, 14)) pickDrag = 3;
            else if (!inside(mx, my, px, py, 150, 150)) picking = null;
            if (picking != null && pickDrag > 0) pickAt(mx, my);
            return true;
        }
        if (onVersion(mx, my)) {
            secret = !secret;
            scroll = scrollTarget = 0;
            return true;
        }
        for (int i = 0; i < Config.GROUPS.length; i++) {
            if (inside(mx, my, x + 5, groupY(i), SIDE - 10, 18)) {
                select(i, 0);
                return true;
            }
        }
        for (int i = 0; !secret && i < Config.SECTIONS[group].length; i++) {
            if (inside(mx, my, chipX(i), y + 7, chipW(i), 18)) {
                select(group, i);
                return true;
            }
        }
        if (inside(mx, my, x + 5, y + h - 35, SIDE - 10, 15)) {
            options().forEach(Config.Option::reset);
            return true;
        }
        if (my < y + TOP || my >= y + h - 11) return false;
        List<Config.Option> list = options();
        for (int i = 0; i < list.size(); i++) {
            if (!inside(mx, my, rowX(), rowY(i), rowW(), ROW - 2)) continue;
            Config.Option o = list.get(i);
            switch (o.type) {
                case TOGGLE -> {
                    o.value = o.value > .5f ? 0 : 1;
                }
                case CHOICE -> {
                    int n = o.choices.length;
                    o.value = (Math.round(o.value) + (event.button() == 1 ? n - 1 : 1)) % n;
                }
                case SLIDER -> {
                    if (mx >= rowX() + rowW() - 12 - track()) {
                        sliding = o;
                        slideTo(mx);
                    }
                }
                case COLOR -> {
                    picking = o;
                    pickDrag = 0;
                    java.awt.Color.RGBtoHSB((o.color >> 16) & 255, (o.color >> 8) & 255, o.color & 255, hsv);
                }
                case TEXT -> typing = o;
                case ACTION -> {
                    o.action.run();
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (typing == null) return super.charTyped(event);
        int code = event.codepoint();
        if (code >= 32 && code != 167 && typing.text.length() < 64) typing.text += Character.toString(code);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (typing == null) return super.keyPressed(event);
        int key = event.key();
        if (key == GLFW.GLFW_KEY_BACKSPACE && !typing.text.isEmpty()) {
            typing.text = typing.text.substring(0, typing.text.length() - 1);
        } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_ESCAPE) {
            typing = null;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (picking != null && pickDrag > 0) pickAt(event.x(), event.y());
        else if (sliding != null) slideTo(event.x());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        sliding = null;
        pickDrag = 0;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (picking != null) return true;
        int max = Math.max(0, options().size() * ROW - (h - TOP - 18));
        scrollTarget = Math.max(0, Math.min(max, scrollTarget - (float) sy * ROW));
        return true;
    }
}
