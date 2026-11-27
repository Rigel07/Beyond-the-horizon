package com.beyondthehorizon.client;

import com.beyondthehorizon.data.Discovery;
import com.beyondthehorizon.data.Marker;
import com.beyondthehorizon.location.LocationType;
import com.beyondthehorizon.location.NameGenerator;
import com.beyondthehorizon.network.AddMarkerPacket;
import com.beyondthehorizon.network.PacketHandler;
import com.beyondthehorizon.network.RemoveMarkerPacket;
import com.beyondthehorizon.network.TogglePinPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Interfaz del Atlas de Exploracion: descubrimientos, mapa, marcadores y estadisticas. */
public class ExplorerAtlasScreen extends Screen {
    private static final int W = 360, H = 216, ROWS = 6, ROW_H = 22;
    private static final int INK = 0xFF3B2A1A, SUB = 0xFF6B5A44;
    private static final int[] ZOOMS = {4, 8, 16, 32, 64, 128, 256};

    private enum Tab { DISCOVERIES, MAP, MARKERS, STATS }

    private Tab tab = Tab.DISCOVERIES;
    private LocationType filter = null;
    private int scroll = 0, markerScroll = 0, zoom = 2;
    private long selected = Long.MIN_VALUE;
    private int left, top;
    private EditBox markerName;

    public ExplorerAtlasScreen() {
        super(Component.translatable("gui.beyond_the_horizon.title"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        rebuild();
    }

    public void refresh() {
        rebuild();
    }

    // ---------- datos ----------
    private List<Discovery> filtered() {
        List<Discovery> l = new ArrayList<>();
        for (Discovery d : ClientJournalData.discoveries) if (filter == null || d.type == filter) l.add(d);
        l.sort(Comparator.comparingLong((Discovery d) -> d.gameTime).reversed());
        return l;
    }

    private Discovery selectedDiscovery() {
        for (Discovery d : ClientJournalData.discoveries) if (d.id == selected) return d;
        return null;
    }

    private static Component nameOf(Discovery d) {
        return NameGenerator.generate(d.type, d.nameSeed).withStyle(d.tier.color);
    }

    private FormattedCharSequence trim(Component c, int w) {
        return Language.getInstance().getVisualOrder(font.substrByWidth(c, w));
    }

    private static ItemStack icon(LocationType t) {
        return new ItemStack(switch (t) {
            case HOLLOW_MOUNTAIN -> Items.TUFF;
            case HIDDEN_VALLEY -> Items.FERN;
            case FLOATING_ISLANDS -> Items.FEATHER;
            case GREAT_CAVERN -> Items.POINTED_DRIPSTONE;
            case PLATEAU -> Items.GRASS_BLOCK;
            case GIANT_ARCH -> Items.CALCITE;
        });
    }

    // ---------- widgets ----------
    private void rebuild() {
        clearWidgets();
        markerName = null;
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            final Tab t = tabs[i];
            Button b = Button.builder(Component.translatable("gui.beyond_the_horizon.tab." + t.name().toLowerCase()), btn -> {
                tab = t;
                rebuild();
            }).bounds(left + 10 + i * 86, top + 22, 82, 18).build();
            b.active = t != tab;
            addRenderableWidget(b);
        }
        switch (tab) {
            case DISCOVERIES -> {
                if (selectedDiscovery() != null) {
                    Discovery d = selectedDiscovery();
                    addRenderableWidget(Button.builder(Component.translatable(d.pinned ? "gui.beyond_the_horizon.unpin" : "gui.beyond_the_horizon.pin"),
                            btn -> PacketHandler.sendToServer(new TogglePinPacket(d.id))).bounds(left + 180, top + H - 32, 80, 18).build());
                    addRenderableWidget(Button.builder(Component.translatable("gui.beyond_the_horizon.copy"),
                            btn -> Minecraft.getInstance().keyboardHandler.setClipboard(d.x + " " + d.y + " " + d.z))
                            .bounds(left + 264, top + H - 32, 86, 18).build());
                }
            }
            case MAP -> {
                addRenderableWidget(Button.builder(Component.literal("+"), btn -> zoom = Math.max(0, zoom - 1)).bounds(left + W - 50, top + 6, 18, 14).build());
                addRenderableWidget(Button.builder(Component.literal("-"), btn -> zoom = Math.min(ZOOMS.length - 1, zoom + 1)).bounds(left + W - 28, top + 6, 18, 14).build());
            }
            case MARKERS -> {
                markerName = new EditBox(font, left + 10, top + H - 30, 190, 18, Component.translatable("gui.beyond_the_horizon.markers.placeholder"));
                markerName.setMaxLength(24);
                markerName.setHint(Component.translatable("gui.beyond_the_horizon.markers.placeholder"));
                addRenderableWidget(markerName);
                addRenderableWidget(Button.builder(Component.translatable("gui.beyond_the_horizon.markers.add"), btn -> {
                    PacketHandler.sendToServer(new AddMarkerPacket(markerName.getValue()));
                    markerName.setValue("");
                }).bounds(left + 206, top + H - 30, 144, 18).build());
                List<Marker> ms = ClientJournalData.markers;
                for (int i = 0; i < 6; i++) {
                    int idx = markerScroll + i;
                    if (idx >= ms.size()) break;
                    final int real = idx;
                    addRenderableWidget(Button.builder(Component.literal("x"), btn -> PacketHandler.sendToServer(new RemoveMarkerPacket(real)))
                            .bounds(left + W - 30, top + 50 + i * 22, 18, 18).build());
                }
            }
            default -> {
            }
        }
    }

    // ---------- dibujo ----------
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(left - 2, top - 2, left + W + 2, top + H + 2, 0xFF2B1B0E);
        g.fill(left, top, left + W, top + H, 0xFFDCC594);
        g.fill(left + 4, top + 4, left + W - 4, top + H - 4, 0xFFEBDBB0);
        g.drawString(font, title, left + 10, top + 9, INK, false);
        g.fill(left + 10, top + 19, left + W - 10, top + 20, 0xFFB8892E);
        switch (tab) {
            case DISCOVERIES -> renderDiscoveries(g, mx, my);
            case MAP -> renderMap(g, mx, my);
            case MARKERS -> renderMarkers(g);
            case STATS -> renderStats(g);
        }
        super.render(g, mx, my, pt);
        if (tab == Tab.DISCOVERIES) {
            for (int i = 0; i <= LocationType.values().length; i++) {
                int fx = left + 10 + i * 24, fy = top + 46;
                if (mx >= fx && mx < fx + 20 && my >= fy && my < fy + 20) {
                    g.renderTooltip(font, i == 0 ? Component.translatable("gui.beyond_the_horizon.filter.all")
                            : Component.translatable(LocationType.values()[i - 1].translationKey()), mx, my);
                }
            }
        }
    }

    private void renderDiscoveries(GuiGraphics g, int mx, int my) {
        LocationType[] types = LocationType.values();
        for (int i = 0; i <= types.length; i++) {
            int fx = left + 10 + i * 24, fy = top + 46;
            boolean active = i == 0 ? filter == null : filter == types[i - 1];
            g.fill(fx, fy, fx + 20, fy + 20, active ? 0xFF3B2A1A : 0xFFB59B6A);
            g.fill(fx + 1, fy + 1, fx + 19, fy + 19, active ? 0xFFEBDBB0 : 0xFFD6BF8A);
            if (i == 0) g.drawString(font, "*", fx + 8, fy + 6, INK, false);
            else g.renderItem(icon(types[i - 1]), fx + 2, fy + 2);
        }
        List<Discovery> list = filtered();
        int maxScroll = Math.max(0, list.size() - ROWS);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        int ly = top + 72;
        g.fill(left + 10, ly - 2, left + 174, ly + ROWS * ROW_H, 0xFFD6BF8A);
        if (list.isEmpty()) {
            g.drawWordWrap(font, Component.translatable("gui.beyond_the_horizon.empty"), left + 16, ly + 6, 150, SUB);
        }
        for (int i = 0; i < ROWS; i++) {
            int idx = scroll + i;
            if (idx >= list.size()) break;
            Discovery d = list.get(idx);
            int ry = ly + i * ROW_H;
            boolean sel = d.id == selected;
            boolean hover = mx >= left + 10 && mx < left + 174 && my >= ry && my < ry + ROW_H;
            if (sel) g.fill(left + 10, ry, left + 174, ry + ROW_H - 1, 0xFFEBDBB0);
            else if (hover) g.fill(left + 10, ry, left + 174, ry + ROW_H - 1, 0xFFE2CE9C);
            g.fill(left + 10, ry, left + 13, ry + ROW_H - 1, d.type.color());
            g.renderItem(icon(d.type), left + 16, ry + 3);
            g.drawString(font, trim(nameOf(d), 122), left + 36, ry + 3, 0xFFFFFFFF, false);
            g.drawString(font, Component.translatable(d.type.translationKey()), left + 36, ry + 13, SUB, false);
            if (d.pinned) g.drawString(font, "\u2605", left + 162, ry + 7, 0xFFB8892E, false);
        }
        g.fill(left + 176, top + 46, left + 177, top + H - 12, 0xFFB59B6A);
        Discovery d = selectedDiscovery();
        int dx = left + 182, dy = top + 48;
        if (d == null) {
            g.drawWordWrap(font, Component.translatable("gui.beyond_the_horizon.no_selection"), dx, dy + 4, 165, SUB);
            return;
        }
        g.drawString(font, trim(nameOf(d), 168), dx, dy, 0xFFFFFFFF, false);
        g.drawString(font, Component.translatable(d.type.translationKey()).append(" \u00b7 ").append(Component.translatable(d.tier.translationKey())).withStyle(d.tier.color),
                dx, dy + 11, 0xFFFFFFFF, false);
        g.drawString(font, Component.translatable("gui.beyond_the_horizon.coords", d.x, d.y, d.z), dx, dy + 24, INK, false);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            long dist = Math.round(Math.hypot(d.x - mc.player.getX(), d.z - mc.player.getZ()));
            g.drawString(font, Component.translatable("gui.beyond_the_horizon.distance", dist), dx, dy + 35, SUB, false);
        }
        long day = d.gameTime / 24000L + 1;
        long t = d.gameTime % 24000L;
        String clock = String.format("%02d:%02d", (int) ((t / 1000L + 6) % 24), (int) ((t % 1000L) * 60 / 1000));
        g.drawString(font, Component.translatable("gui.beyond_the_horizon.discovered_world", day, clock), dx, dy + 46, SUB, false);
        String real = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(d.realTime));
        g.drawString(font, real, dx, dy + 57, SUB, false);
        g.drawString(font, Component.translatable("gui.beyond_the_horizon.size", d.radius, d.height), dx, dy + 68, SUB, false);
        List<FormattedCharSequence> lines = font.split(Component.translatable(d.type.descKey()), 165);
        for (int i = 0; i < lines.size() && i < 6; i++) g.drawString(font, lines.get(i), dx, dy + 82 + i * 10, INK, false);
    }

    private int[] mapRect() {
        return new int[]{left + 10, top + 46, W - 20, H - 60};
    }

    private void renderMap(GuiGraphics g, int mx, int my) {
        int[] r = mapRect();
        int x0 = r[0], y0 = r[1], x1 = r[0] + r[2], y1 = r[1] + r[3];
        g.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF3B2A1A);
        g.fill(x0, y0, x1, y1, 0xFFC9B27C);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        double scale = ZOOMS[zoom];
        double px = mc.player.getX(), pz = mc.player.getZ();
        int cx = (x0 + x1) / 2, cy = (y0 + y1) / 2;
        g.enableScissor(x0, y0, x1, y1);
        g.fill(x0, cy, x1, cy + 1, 0x33000000);
        g.fill(cx, y0, cx + 1, y1, 0x33000000);
        Component hover = null;
        for (Discovery d : ClientJournalData.discoveries) {
            int sx = cx + (int) Math.round((d.x - px) / scale), sy = cy + (int) Math.round((d.z - pz) / scale);
            g.fill(sx - 4, sy - 4, sx + 4, sy + 4, 0xFF2B1B0E);
            g.fill(sx - 3, sy - 3, sx + 3, sy + 3, d.type.color());
            if (d.pinned) g.drawString(font, "\u2605", sx + 4, sy - 8, 0xFF8A5A00, false);
            if (Math.abs(mx - sx) <= 5 && Math.abs(my - sy) <= 5) {
                hover = nameOf(d).copy().append(Component.literal("  " + d.x + ", " + d.z));
            }
        }
        for (Marker m : ClientJournalData.markers) {
            int sx = cx + (int) Math.round((m.x() - px) / scale), sy = cy + (int) Math.round((m.z() - pz) / scale);
            g.fill(sx - 2, sy - 2, sx + 3, sy + 3, 0xFF2B1B0E);
            g.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0xFFFFFFFF);
            if (Math.abs(mx - sx) <= 4 && Math.abs(my - sy) <= 4) hover = Component.literal(m.name() + "  " + m.x() + ", " + m.z());
        }
        int wsx = cx + (int) Math.round((ClientJournalData.spawnX - px) / scale), wsy = cy + (int) Math.round((ClientJournalData.spawnZ - pz) / scale);
        g.fill(wsx - 1, wsy - 1, wsx + 2, wsy + 2, 0xFF2E7D32);
        g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFF000000);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFE53935);
        g.disableScissor();
        g.drawString(font, Component.translatable("gui.beyond_the_horizon.map.scale", ZOOMS[zoom]), x0 + 4, y1 - 11, INK, false);
        if (hover != null) g.renderTooltip(font, hover, mx, my);
    }

    private void renderMarkers(GuiGraphics g) {
        List<Marker> ms = ClientJournalData.markers;
        g.drawString(font, Component.translatable("gui.beyond_the_horizon.markers.title"), left + 10, top + 44, INK, false);
        if (ms.isEmpty()) g.drawWordWrap(font, Component.translatable("gui.beyond_the_horizon.markers.empty"), left + 10, top + 60, 300, SUB);
        for (int i = 0; i < 6; i++) {
            int idx = markerScroll + i;
            if (idx >= ms.size()) break;
            Marker m = ms.get(idx);
            int ry = top + 50 + i * 22;
            g.fill(left + 10, ry, left + W - 34, ry + 19, 0xFFD6BF8A);
            g.drawString(font, m.name(), left + 16, ry + 5, INK, false);
            g.drawString(font, m.x() + ", " + m.y() + ", " + m.z(), left + 170, ry + 5, SUB, false);
        }
    }

    private void renderStats(GuiGraphics g) {
        List<Discovery> ds = ClientJournalData.discoveries;
        int x = left + 14, y = top + 46;
        g.drawString(font, Component.translatable("gui.beyond_the_horizon.stats.total", ds.size()), x, y, INK, false);
        long legendary = 0;
        double farthest = 0;
        int hi = Integer.MIN_VALUE, lo = Integer.MAX_VALUE;
        for (Discovery d : ds) {
            if (d.tier == com.beyondthehorizon.location.Tier.LEGENDARY) legendary++;
            farthest = Math.max(farthest, Math.hypot(d.x - ClientJournalData.spawnX, d.z - ClientJournalData.spawnZ));
            hi = Math.max(hi, d.y);
            lo = Math.min(lo, d.y);
        }
        g.drawString(font, Component.translatable("gui.beyond_the_horizon.stats.legendary", legendary), x, y + 12, INK, false);
        g.drawString(font, Component.translatable("gui.beyond_the_horizon.stats.distance", String.format("%.1f", ClientJournalData.distanceCm / 100000.0)), x, y + 24, INK, false);
        if (!ds.isEmpty()) {
            g.drawString(font, Component.translatable("gui.beyond_the_horizon.stats.farthest", Math.round(farthest)), x, y + 36, INK, false);
            g.drawString(font, Component.translatable("gui.beyond_the_horizon.stats.range", lo, hi), x, y + 48, INK, false);
        }
        g.drawString(font, Component.translatable("gui.beyond_the_horizon.stats.by_type"), x, y + 66, INK, false);
        LocationType[] types = LocationType.values();
        for (int i = 0; i < types.length; i++) {
            int count = 0;
            for (Discovery d : ds) if (d.type == types[i]) count++;
            int col = i % 2, row = i / 2;
            int bx = x + col * 170, by = y + 80 + row * 22;
            g.fill(bx, by, bx + 4, by + 18, types[i].color());
            g.renderItem(icon(types[i]), bx + 8, by + 1);
            g.drawString(font, Component.translatable(types[i].translationKey()).append(": " + count), bx + 28, by + 5, INK, false);
        }
    }

    // ---------- entrada ----------
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (tab == Tab.DISCOVERIES && button == 0) {
            LocationType[] types = LocationType.values();
            for (int i = 0; i <= types.length; i++) {
                int fx = left + 10 + i * 24, fy = top + 46;
                if (mx >= fx && mx < fx + 20 && my >= fy && my < fy + 20) {
                    filter = i == 0 ? null : types[i - 1];
                    scroll = 0;
                    return true;
                }
            }
            List<Discovery> list = filtered();
            int ly = top + 72;
            if (mx >= left + 10 && mx < left + 174 && my >= ly && my < ly + ROWS * ROW_H) {
                int idx = scroll + (int) ((my - ly) / ROW_H);
                if (idx < list.size()) {
                    selected = list.get(idx).id;
                    rebuild();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int dir = delta > 0 ? -1 : 1;
        if (tab == Tab.DISCOVERIES) {
            scroll = Math.max(0, Math.min(scroll + dir, Math.max(0, filtered().size() - ROWS)));
            return true;
        }
        if (tab == Tab.MAP) {
            zoom = Math.max(0, Math.min(ZOOMS.length - 1, zoom + dir));
            return true;
        }
        if (tab == Tab.MARKERS) {
            markerScroll = Math.max(0, Math.min(markerScroll + dir, Math.max(0, ClientJournalData.markers.size() - 6)));
            rebuild();
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }
}
