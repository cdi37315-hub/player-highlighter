package com.playerhighlighter.gui;

import com.playerhighlighter.config.HighlightConfig;
import com.playerhighlighter.config.HighlightConfig.HighlightType;
import com.playerhighlighter.config.HighlightConfig.PlayerEntry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.*;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.*;

public class HighlighterScreen extends Screen {

    // ── layout constants ──────────────────────────────────────────────────────
    private static final int PANEL_W   = 460;
    private static final int PANEL_H   = 320;
    private static final int ROW_H     = 24;
    private static final int PAD       = 10;
    private static final int LIST_X_OFF= 4;

    // ── state ─────────────────────────────────────────────────────────────────
    private int panelX, panelY;
    private String searchText = "";
    private List<String> displayedPlayers = new ArrayList<>();
    private int scrollOffset = 0;
    private String selectedPlayer = null;

    // For the colour-picker panel
    private boolean showColorPicker = false;
    private int pickerR = 255, pickerG = 50, pickerB = 50;
    private HighlightType pendingType = HighlightType.NONE;

    // widgets
    private TextFieldWidget searchField;
    private ButtonWidget closeBtn;

    // settings bar
    private ButtonWidget showNamesBtn, showWallsBtn;

    public HighlighterScreen() {
        super(Text.translatable("playerhighlighter.title"));
    }

    @Override
    protected void init() {
        panelX = (width  - PANEL_W) / 2;
        panelY = (height - PANEL_H) / 2;

        // Search field
        searchField = new TextFieldWidget(textRenderer,
                panelX + PAD, panelY + 28, PANEL_W - 20, 18,
                Text.translatable("playerhighlighter.search"));
        searchField.setMaxLength(32);
        searchField.setPlaceholder(Text.translatable("playerhighlighter.search"));
        searchField.setChangedListener(s -> { searchText = s; scrollOffset = 0; rebuildList(); });
        addSelectableChild(searchField);

        // Close
        closeBtn = ButtonWidget.builder(Text.literal("✕"), b -> close())
                .dimensions(panelX + PANEL_W - 24, panelY + 4, 20, 16).build();
        addDrawableChild(closeBtn);

        // Settings toggles (bottom bar)
        showNamesBtn = ButtonWidget.builder(
                Text.literal(HighlightConfig.isShowNameTags() ? "Names: ON" : "Names: OFF"),
                b -> { HighlightConfig.setShowNameTags(!HighlightConfig.isShowNameTags());
                       b.setMessage(Text.literal(HighlightConfig.isShowNameTags() ? "Names: ON" : "Names: OFF")); })
                .dimensions(panelX + PAD, panelY + PANEL_H - 26, 120, 18).build();
        addDrawableChild(showNamesBtn);

        showWallsBtn = ButtonWidget.builder(
                Text.literal(HighlightConfig.isShowThroughWalls() ? "Walls: ON" : "Walls: OFF"),
                b -> { HighlightConfig.setShowThroughWalls(!HighlightConfig.isShowThroughWalls());
                       b.setMessage(Text.literal(HighlightConfig.isShowThroughWalls() ? "Walls: ON" : "Walls: OFF")); })
                .dimensions(panelX + PAD + 128, panelY + PANEL_H - 26, 120, 18).build();
        addDrawableChild(showWallsBtn);

        rebuildList();
    }

    private void rebuildList() {
        displayedPlayers.clear();
        MinecraftClient mc = MinecraftClient.getInstance();

        // Saved entries
        Set<String> added = new LinkedHashSet<>();
        for (PlayerEntry e : HighlightConfig.getPlayers().values()) {
            if (searchText.isEmpty() || e.name.toLowerCase().contains(searchText.toLowerCase())) {
                added.add(e.name);
            }
        }

        // Online players not yet saved
        if (mc.getNetworkHandler() != null) {
            for (PlayerListEntry ple : mc.getNetworkHandler().getPlayerList()) {
                String n = ple.getProfile().getName();
                if (!added.contains(n)) {
                    if (searchText.isEmpty() || n.toLowerCase().contains(searchText.toLowerCase())) {
                        added.add(n);
                    }
                }
            }
        }

        displayedPlayers.addAll(added);
        scrollOffset = MathHelper.clamp(scrollOffset, 0, Math.max(0, displayedPlayers.size() - visibleRows()));
    }

    private int visibleRows() {
        int listAreaH = PANEL_H - 60 - 32; // header+search=60, footer=32
        return listAreaH / ROW_H;
    }

    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        // Dim background
        renderBackground(ctx, mx, my, delta);

        // Panel background
        ctx.fill(panelX, panelY, panelX + PANEL_W, panelY + PANEL_H, 0xE5101820);
        ctx.fill(panelX, panelY, panelX + PANEL_W, panelY + 2, 0xFF4A90D9); // top accent line

        // Title
        ctx.drawText(textRenderer, "⬛ Player Highlighter", panelX + PAD, panelY + 8, 0xFF4A90D9, false);

        // Column headers
        int hy = panelY + 52;
        ctx.fill(panelX + LIST_X_OFF, hy, panelX + PANEL_W - LIST_X_OFF, hy + 14, 0xFF1A2535);
        ctx.drawText(textRenderer, "Player",   panelX + LIST_X_OFF + 4,  hy + 3, 0xFF8899AA, false);
        ctx.drawText(textRenderer, "Tag",      panelX + LIST_X_OFF + 140, hy + 3, 0xFF8899AA, false);
        ctx.drawText(textRenderer, "Color",    panelX + LIST_X_OFF + 230, hy + 3, 0xFF8899AA, false);
        ctx.drawText(textRenderer, "Actions",  panelX + LIST_X_OFF + 340, hy + 3, 0xFF8899AA, false);

        // Player rows
        int listY = hy + 16;
        int rows  = visibleRows();
        for (int i = 0; i < rows; i++) {
            int idx = i + scrollOffset;
            if (idx >= displayedPlayers.size()) break;
            String name   = displayedPlayers.get(idx);
            PlayerEntry e = HighlightConfig.getEntry(name);

            int rowY  = listY + i * ROW_H;
            int rowBg = (i % 2 == 0) ? 0xFF0D1520 : 0xFF111B2A;
            if (name.equals(selectedPlayer)) rowBg = 0xFF1E3050;
            ctx.fill(panelX + LIST_X_OFF, rowY, panelX + PANEL_W - LIST_X_OFF, rowY + ROW_H - 2, rowBg);

            // Name
            ctx.drawText(textRenderer, name, panelX + LIST_X_OFF + 4, rowY + 7, 0xFFCCDDEE, false);

            // Tag label
            if (e != null) {
                String tag = tagLabel(e.type);
                int tagColor = tagTextColor(e.type);
                ctx.drawText(textRenderer, tag, panelX + LIST_X_OFF + 140, rowY + 7, tagColor, false);

                // Color swatch
                ctx.fill(panelX + LIST_X_OFF + 230, rowY + 4,
                         panelX + LIST_X_OFF + 258, rowY + ROW_H - 6, e.color | 0xFF000000);
                // swatch border
                ctx.drawBorder(panelX + LIST_X_OFF + 230, rowY + 4, 28, ROW_H - 10, 0xFF334455);
            } else {
                ctx.drawText(textRenderer, "—", panelX + LIST_X_OFF + 140, rowY + 7, 0xFF445566, false);
            }

            // Quick-tag buttons drawn in renderPlayerRowButtons called from render
            renderRowButtons(ctx, mx, my, name, e, rowY);
        }

        // Scrollbar
        renderScrollbar(ctx);

        // Colour picker overlay
        if (showColorPicker && selectedPlayer != null) {
            renderColorPicker(ctx, mx, my);
        }

        super.render(ctx, mx, my, delta);
        searchField.render(ctx, mx, my, delta);

        // Footer divider
        int footerY = panelY + PANEL_H - 30;
        ctx.fill(panelX + PAD, footerY, panelX + PANEL_W - PAD, footerY + 1, 0xFF223344);
    }

    private void renderRowButtons(DrawContext ctx, int mx, int my, String name, PlayerEntry e, int rowY) {
        int bx = panelX + LIST_X_OFF + 340;
        int by = rowY + 3;

        // Enemy button
        boolean isEnemy = e != null && e.type == HighlightType.ENEMY;
        ctx.fill(bx, by, bx + 28, by + 16, isEnemy ? 0xFFBB2222 : 0xFF2A1818);
        ctx.drawText(textRenderer, "E", bx + 10, by + 4, isEnemy ? 0xFFFFFFFF : 0xFFAA4444, false);

        // Teammate button
        boolean isTm = e != null && e.type == HighlightType.TEAMMATE;
        ctx.fill(bx + 32, by, bx + 60, by + 16, isTm ? 0xFF228844 : 0xFF182A18);
        ctx.drawText(textRenderer, "T", bx + 42, by + 4, isTm ? 0xFFFFFFFF : 0xFF44AA66, false);

        // Custom colour button
        ctx.fill(bx + 64, by, bx + 92, by + 16, 0xFF222240);
        ctx.drawText(textRenderer, "C", bx + 74, by + 4, 0xFF8866FF, false);

        // Remove button
        ctx.fill(bx + 96, by, bx + 112, by + 16, 0xFF2A1010);
        ctx.drawText(textRenderer, "✕", bx + 100, by + 4, 0xFF884444, false);
    }

    private void renderScrollbar(DrawContext ctx) {
        int total = displayedPlayers.size();
        int rows  = visibleRows();
        if (total <= rows) return;

        int listAreaH = rows * ROW_H;
        int listY     = panelY + 68;
        int sbX       = panelX + PANEL_W - LIST_X_OFF - 4;
        int sbH       = listAreaH;

        ctx.fill(sbX, listY, sbX + 3, listY + sbH, 0xFF1A2535);
        int thumbH = Math.max(20, sbH * rows / total);
        int thumbY = listY + (sbH - thumbH) * scrollOffset / Math.max(1, total - rows);
        ctx.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, 0xFF4A90D9);
    }

    // ── Colour picker ─────────────────────────────────────────────────────────
    private void renderColorPicker(DrawContext ctx, int mx, int my) {
        int pw = 200, ph = 160;
        int px = panelX + (PANEL_W - pw) / 2;
        int py = panelY + (PANEL_H - ph) / 2;

        ctx.fill(px - 2, py - 2, px + pw + 2, py + ph + 2, 0xFF4A90D9);
        ctx.fill(px, py, px + pw, py + ph, 0xF0101820);

        ctx.drawText(textRenderer, "Pick Colour", px + 6, py + 6, 0xFF4A90D9, false);

        // Preset swatches
        int[] presets = { 0xFFFF3333, 0xFF33FF66, 0xFFFFAA00, 0xFF9933FF, 0xFF33CCFF, 0xFFFF66CC, 0xFFFFFFFF };
        for (int i = 0; i < presets.length; i++) {
            int sx = px + 6 + i * 26;
            int sy = py + 22;
            ctx.fill(sx, sy, sx + 22, sy + 22, presets[i]);
            ctx.drawBorder(sx, sy, 22, 22, 0xFF334455);
        }

        // RGB sliders
        renderSlider(ctx, px + 6, py + 56,  188, pickerR, "R", 0xFFFF4444);
        renderSlider(ctx, px + 6, py + 80,  188, pickerG, "G", 0xFF44FF66);
        renderSlider(ctx, px + 6, py + 104, 188, pickerB, "B", 0xFF4499FF);

        // Preview
        int preview = 0xFF000000 | (pickerR << 16) | (pickerG << 8) | pickerB;
        ctx.fill(px + 6, py + 128, px + 50, py + 148, preview);
        ctx.drawBorder(px + 6, py + 128, 44, 20, 0xFF334455);

        // Confirm / Cancel buttons
        ctx.fill(px + 60, py + 128, px + 116, py + 148, 0xFF1A5C2A);
        ctx.drawText(textRenderer, "Apply", px + 64, py + 134, 0xFF55FF88, false);

        ctx.fill(px + 124, py + 128, px + 194, py + 148, 0xFF5C1A1A);
        ctx.drawText(textRenderer, "Cancel", px + 128, py + 134, 0xFFFF6666, false);
    }

    private void renderSlider(DrawContext ctx, int x, int y, int w, int val, String label, int col) {
        ctx.drawText(textRenderer, label, x, y + 3, col, false);
        int sx = x + 12; int sw = w - 12;
        ctx.fill(sx, y + 4, sx + sw, y + 12, 0xFF1A2535);
        int thumb = sx + val * sw / 255;
        ctx.fill(thumb - 2, y + 2, thumb + 2, y + 14, col);
        ctx.drawText(textRenderer, String.valueOf(val), sx + sw + 3, y + 3, 0xFF8899AA, false);
    }

    // ── Input ─────────────────────────────────────────────────────────────────
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (showColorPicker && selectedPlayer != null) {
            return handleColorPickerClick(mx, my, button) || super.mouseClicked(mx, my, button);
        }

        // Row button clicks
        int listY = panelY + 68;
        int rows  = visibleRows();
        for (int i = 0; i < rows; i++) {
            int idx = i + scrollOffset;
            if (idx >= displayedPlayers.size()) break;
            String name = displayedPlayers.get(idx);
            int rowY = listY + i * ROW_H;
            int bx   = panelX + LIST_X_OFF + 340;
            int by   = rowY + 3;

            if (my >= by && my <= by + 16) {
                if (mx >= bx && mx <= bx + 28) {           // Enemy
                    applyTag(name, HighlightType.ENEMY);   return true;
                }
                if (mx >= bx+32 && mx <= bx+60) {          // Teammate
                    applyTag(name, HighlightType.TEAMMATE); return true;
                }
                if (mx >= bx+64 && mx <= bx+92) {          // Custom colour
                    selectedPlayer = name; showColorPicker = true;
                    PlayerEntry e = HighlightConfig.getEntry(name);
                    if (e != null) {
                        pickerR = (e.color >> 16) & 0xFF;
                        pickerG = (e.color >> 8) & 0xFF;
                        pickerB =  e.color & 0xFF;
                    }
                    return true;
                }
                if (mx >= bx+96 && mx <= bx+112) {         // Remove
                    HighlightConfig.removeEntry(name); rebuildList(); return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private boolean handleColorPickerClick(double mx, double my, int button) {
        int pw = 200, ph = 160;
        int px = panelX + (PANEL_W - pw) / 2;
        int py = panelY + (PANEL_H - ph) / 2;

        // Preset swatches
        int[] presets = { 0xFFFF3333, 0xFF33FF66, 0xFFFFAA00, 0xFF9933FF, 0xFF33CCFF, 0xFFFF66CC, 0xFFFFFFFF };
        for (int i = 0; i < presets.length; i++) {
            int sx = px + 6 + i * 26, sy = py + 22;
            if (mx >= sx && mx <= sx+22 && my >= sy && my <= sy+22) {
                pickerR = (presets[i] >> 16) & 0xFF;
                pickerG = (presets[i] >> 8) & 0xFF;
                pickerB =  presets[i] & 0xFF;
                return true;
            }
        }

        // Sliders
        int sw = 188 - 12;
        if (clickSlider(mx, my, px+18, py+56, sw)) { pickerR = sliderVal(mx, px+18, sw); return true; }
        if (clickSlider(mx, my, px+18, py+80, sw)) { pickerG = sliderVal(mx, px+18, sw); return true; }
        if (clickSlider(mx, my, px+18, py+104, sw)) { pickerB = sliderVal(mx, px+18, sw); return true; }

        // Apply
        if (mx >= px+60 && mx <= px+116 && my >= py+128 && my <= py+148) {
            int col = 0xFF000000 | (pickerR << 16) | (pickerG << 8) | pickerB;
            HighlightConfig.setEntry(selectedPlayer, HighlightType.CUSTOM, col, "");
            showColorPicker = false; rebuildList(); return true;
        }
        // Cancel
        if (mx >= px+124 && mx <= px+194 && my >= py+128 && my <= py+148) {
            showColorPicker = false; return true;
        }
        return true; // consume all clicks while picker is open
    }

    private boolean clickSlider(double mx, double my, int sx, int sy, int sw) {
        return mx >= sx && mx <= sx + sw && my >= sy && my <= sy + 16;
    }
    private int sliderVal(double mx, int sx, int sw) {
        return MathHelper.clamp((int)((mx - sx) * 255 / sw), 0, 255);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (showColorPicker) {
            int pw = 200, ph = 160;
            int px = panelX + (PANEL_W - pw) / 2;
            int py = panelY + (PANEL_H - ph) / 2;
            int sw = 188 - 12;
            if (clickSlider(mx, my, px+18, py+56, sw))  { pickerR = sliderVal(mx, px+18, sw); return true; }
            if (clickSlider(mx, my, px+18, py+80, sw))  { pickerG = sliderVal(mx, px+18, sw); return true; }
            if (clickSlider(mx, my, px+18, py+104, sw)) { pickerB = sliderVal(mx, px+18, sw); return true; }
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hx, double vy) {
        int total = displayedPlayers.size();
        int rows  = visibleRows();
        scrollOffset = MathHelper.clamp(scrollOffset - (int) Math.signum(vy), 0, Math.max(0, total - rows));
        return true;
    }

    private void applyTag(String name, HighlightType type) {
        PlayerEntry e = HighlightConfig.getEntry(name);
        if (e != null && e.type == type) {
            HighlightConfig.removeEntry(name); // toggle off
        } else {
            HighlightConfig.setEntry(name, type, HighlightConfig.getPresetColor(type), "");
        }
        rebuildList();
    }

    // ── helpers ───────────────────────────────────────────────────────────────
    private String tagLabel(HighlightType t) {
        return switch (t) {
            case ENEMY    -> "Enemy";
            case TEAMMATE -> "Teammate";
            case NEUTRAL  -> "Neutral";
            case CUSTOM   -> "Custom";
            default       -> "—";
        };
    }
    private int tagTextColor(HighlightType t) {
        return switch (t) {
            case ENEMY    -> 0xFFFF5555;
            case TEAMMATE -> 0xFF55FF88;
            case NEUTRAL  -> 0xFFFFAA33;
            case CUSTOM   -> 0xFFAA77FF;
            default       -> 0xFF8899AA;
        };
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { // ESC
            if (showColorPicker) { showColorPicker = false; return true; }
            close(); return true;
        }
        return searchField.keyPressed(keyCode, scanCode, modifiers)
               || searchField.charTyped((char)0, modifiers)
               || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        return searchField.charTyped(chr, modifiers) || super.charTyped(chr, modifiers);
    }
}
