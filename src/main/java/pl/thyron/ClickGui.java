package pl.thyron;

import imgui.*;
import imgui.flag.*;
import imgui.gl3.ImGuiImplGl3;
import imgui.glfw.ImGuiImplGlfw;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL21C;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// Menu in the style of five floating panels: Combat / Movement / Render / Player / Misc.
public class ClickGui extends Screen {
    // Base design resolution: 1920x1080. Everything is scaled from it.
    private static final float BASE_W = 1920f, BASE_H = 1080f;

    // Module definitions: {"Name", "t:Label[:default]", "s:Label:min:max:step:default", "m:Label:defaultIndex:Option1,Option2"}
    // Order matches the screenshot; modules with any setting get a ">" arrow.
    static final String[] CATS = {"Combat", "Movement", "Render", "Player", "Misc"};
    static final int[] CAT_COUNT = {12, 9, 23, 5, 12};
    static final String[][] MODS = {
            // Combat
            {"AntiBot", "m:Mode:0:Smart,Legit", "t:Tab", "t:Chat"},
            {"Aura", "s:Range:3.0:6.0:0.1:3.0", "t:Teams", "m:Mode:0:Single,Switch"},
            {"AutoSwap", "t:Totem:1", "s:Delay:0:10:1:2"},
            {"AutoTotem", "s:Delay:0:10:1:1", "t:Only Holding"},
            {"BowSpam", "s:Charge:1.0:5.0:0.1:3.0", "t:Only Players"},
            {"ClickPearl", "m:Mode:0:Smart,Legit", "s:Delay:0:10:1:1"},
            {"AutoCrystal", "m:Mode:0:Normal,Smart", "s:Place Delay:0:10:1:0", "s:Break Delay:0:10:1:0", "t:Teams", "t:Rotate"},
            {"LegitHelper", "t:Auto Tool:1", "t:Auto Eat:1"},
            {"FakeLag", "s:Delay:50:1000:10:200", "m:Mode:0:Normal,Packet"},
            {"Auto Trap", "s:Range:2.0:6.0:0.5:4.0", "t:Teams", "t:Rotate"},
            {"Auto Web", "s:Range:2.0:6.0:0.5:4.0", "t:Teams", "t:Rotate"},
            {"BackTrack", "s:Range:1.0:8.0:0.5:3.0", "t:Players:1", "t:Mobs"},
            // Movement
            {"AutoSprint", "t:Omni", "m:Mode:0:Legit,Packet"},
            {"ElytraBooster", "s:Speed:0.5:3.0:0.1:1.0", "m:Mode:0:Normal,Boost"},
            {"ElytraRecast"},
            {"Gui Walk"},
            {"NoSlow", "t:Food:1", "t:Blocks:1", "m:Mode:0:Normal,Strict"},
            {"Speed", "s:Value:0.5:5.0:0.1:1.0", "t:In Water", "t:Only Ground"},
            {"AirStuck", "m:Mode:0:Normal,Packet"},
            {"ElytraMotion", "m:Mode:0:Normal,Glide", "s:Speed:0.1:2.0:0.1:1.0"},
            {"NoWeb"},
            // Render
            {"HUD", "t:ArrayList:1", "t:Watermark:1", "t:Coords:1", "t:FPS"},
            {"Anti Invisible", "t:Players:1", "t:Mobs:1"},
            {"Click Effect", "m:Mode:0:Spark,Swirl,Hearts", "s:Size:0.5:2.0:0.1:1.0"},
            {"ColorEntity", "t:Players:1", "t:Mobs:1"},
            {"Menu", "m:Mode:0:Panels,Dropdown", "t:Blur:1", "t:Shadow:1"},
            {"NoRender", "t:Fire:1", "t:Blindness:1", "t:Nausea:1", "t:Hurt Cam:1"},
            {"Predictions"},
            {"SwingAnimation", "m:Mode:0:Modern,Old", "s:Speed:0.5:2.0:0.1:1.0"},
            {"Crosshair", "m:Mode:0:Default,Dynamic,Cross", "t:Attack Indicator:1"},
            {"ViewModel", "s:Scale:0.5:2.0:0.1:1.0", "s:X:0.0:2.0:0.1:1.0", "s:Y:0.0:2.0:0.1:1.0"},
            {"CustomFog", "s:Start:0:100:1:20", "s:End:50:300:5:150", "t:Nether"},
            {"FullBright"},
            {"Hat"},
            {"WorldTime", "m:Mode:0:Day,Night,Custom", "s:Time:0:24000:100:6000"},
            {"NameTags", "t:Health:1", "t:Armor"},
            {"Tracers", "t:Players:1", "t:Mobs:1", "s:Width:1:4:1:1"},
            {"ESP", "t:Players:1", "t:Mobs:1", "t:Box:1", "t:Health:1"},
            {"TargetESP", "m:Mode:0:Glow,Ring", "t:Trails:1"},
            {"Trails", "s:Length:5:40:1:20", "m:Mode:0:Color,Fade"},
            {"BlockOutline", "t:Storage:1", "t:Spawners:1"},
            {"JumpCircle", "s:Radius:1.0:4.0:0.1:2.0"},
            {"Arrows", "t:Players:1", "t:Mobs:1"},
            {"LittlePet", "m:Pet:0:Cat,Wolf"},
            // Player
            {"AutoTool"},
            {"AutoArmor", "s:Delay:0:10:1:2", "t:Swap Back:1"},
            {"NoJumpDelay"},
            {"FastBreak", "m:Mode:0:Packet,Normal", "s:Delay:0:5:1:1"},
            {"NoPush", "t:Players:1", "t:Blocks:1", "t:Water:1"},
            // Misc
            {"Test", "m:Mode:0:One,Two,Three", "t:Enabled"},
            {"ElytraHelper", "t:Auto Swap:1", "t:Auto Jump:1"},
            {"ItemScroller"},
            {"ClickFriend", "m:Action:0:Add,Remove"},
            {"FreeCam"},
            {"NoInteract", "t:Blocks:1", "t:Entities:1"},
            {"AutoAccept", "m:Mode:0:Teleport,Duel,All", "t:Only Friends"},
            {"AutoRespawn"},
            {"NameProtect", "m:Mode:0:Custom,Friends", "s:Length:3:16:1:10"},
            {"ScoreboardHealth"},
            {"Fake Player", "m:Mode:0:Normal,Legit", "t:Invulnerable"},
            {"Disabler", "m:Mode:0:Packet,Grim", "t:Cancel"}
    };

    private static final int[] CAT_START = new int[CATS.length];
    static {
        int at = 0;
        for (int c = 0; c < CATS.length; c++) { CAT_START[c] = at; at += CAT_COUNT[c]; }
    }

    // Accent (periwinkle) used for enabled modules, sliders and highlights.
    private static final float[] ACCENT = {0.60f, 0.53f, 1.0f};

    private static final ImGuiImplGlfw GLFW = new ImGuiImplGlfw();
    private static final ImGuiImplGl3 GL3 = new ImGuiImplGl3();
    private static boolean ready;
    private static byte[] fontRowData, fontBoldData, fontSemiData;

    private static ImFont fontRow, fontHeader, fontSmall, fontBold;
    private static float s = 1f;
    private static float W, H, panelW, gap, topY, maxPanelH, headerH, rowH, corner, startX;
    private static float rowEm, headerEm, smallEm, boldEm;

    private final float[] scroll = new float[CATS.length];
    private final float[] target = new float[CATS.length];
    private final Map<String, Float> anims = new HashMap<>();

    private int openMod = -1;
    private float popupX, popupY, popupW, popupH;
    private boolean popupDragging;

    private static boolean dirty;

    public ClickGui() { super(Text.literal("Thyron")); }

    // ---------- config helpers ----------

    private static String key(String module, String label) { return module + "." + label; }

    static boolean optBool(String module, String label, boolean def) {
        return Boolean.parseBoolean(Thyron.CFG.getProperty(key(module, label), "" + def));
    }

    static float optNum(String module, String label, float def) {
        try { return Float.parseFloat(Thyron.CFG.getProperty(key(module, label), "" + def)); }
        catch (NumberFormatException e) { return def; }
    }

    private static String fmt(float v, float step) {
        if (step >= 1f) return String.format(Locale.ROOT, "%.0f", v);
        if (step >= 0.1f) return String.format(Locale.ROOT, "%.1f", v);
        return String.format(Locale.ROOT, "%.2f", v);
    }

    static float[] accent() { return ACCENT; }

    static int hudColor() {
        return 0xFF000000 | (int) (ACCENT[0] * 255) << 16 | (int) (ACCENT[1] * 255) << 8 | (int) (ACCENT[2] * 255);
    }

    // ---------- lifecycle ----------

    private static byte[] resource(String path) {
        try (InputStream in = ClickGui.class.getResourceAsStream(path)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) { return null; }
    }

    private void init(long window) {
        ImGui.createContext();
        ImGuiIO io = ImGui.getIO();
        io.setIniFilename(null);
        float fbW = client.getWindow().getFramebufferWidth();
        s = Math.max(0.35f, fbW / BASE_W);
        rowEm = 24f * s;
        headerEm = 27f * s;
        smallEm = 18f * s;
        boldEm = 26f * s;
        fontRowData = resource("/assets/thyrongui/fonts/comfortaa_medium.ttf");
        fontSemiData = resource("/assets/thyrongui/fonts/comfortaa_semibold.ttf");
        fontBoldData = resource("/assets/thyrongui/fonts/comfortaa_bold.ttf");
        ImFontAtlas atlas = io.getFonts();
        if (fontRowData != null) fontRow = atlas.addFontFromMemoryTTF(fontRowData, rowEm);
        if (fontSemiData != null) fontHeader = atlas.addFontFromMemoryTTF(fontSemiData, headerEm);
        if (fontBoldData != null) { fontBold = atlas.addFontFromMemoryTTF(fontBoldData, boldEm); fontSmall = atlas.addFontFromMemoryTTF(fontBoldData, smallEm); }
        if (fontRow == null) fontRow = atlas.addFontDefault();
        if (fontHeader == null) fontHeader = fontRow;
        if (fontBold == null) fontBold = fontHeader;
        if (fontSmall == null) fontSmall = fontRow;

        ImGuiStyle st = ImGui.getStyle();
        st.setWindowRounding(0); st.setChildRounding(0); st.setFrameRounding(0);
        st.setWindowBorderSize(0); st.setChildBorderSize(0); st.setFrameBorderSize(0);
        st.setWindowPadding(0, 0); st.setItemSpacing(0, 0);
        st.setColor(ImGuiCol.WindowBg, 0f, 0f, 0f, 0f);
        st.setColor(ImGuiCol.PopupBg, 0.06f, 0.06f, 0.08f, 1f);
        st.setColor(ImGuiCol.Border, 0.2f, 0.2f, 0.28f, 1f);
        st.setColor(ImGuiCol.FrameBg, 0.12f, 0.12f, 0.16f, 1f);
        st.setColor(ImGuiCol.Button, 0.12f, 0.12f, 0.16f, 1f);
        st.setColor(ImGuiCol.ButtonHovered, 0.17f, 0.17f, 0.23f, 1f);
        st.setColor(ImGuiCol.Text, 0.92f, 0.92f, 0.95f, 1f);

        GLFW.init(window, true);
        // Minecraft leaves its own texture unpack state behind, which breaks ImGui fonts/shapes.
        GL15C.glBindBuffer(GL21C.GL_PIXEL_UNPACK_BUFFER, 0);
        GL11C.glPixelStorei(GL11C.GL_UNPACK_ROW_LENGTH, 0);
        GL11C.glPixelStorei(GL11C.GL_UNPACK_SKIP_ROWS, 0);
        GL11C.glPixelStorei(GL11C.GL_UNPACK_SKIP_PIXELS, 0);
        GL11C.glPixelStorei(GL11C.GL_UNPACK_ALIGNMENT, 4);
        GL3.init("#version 150");
        ready = true;
    }

    private void layout() {
        ImGuiIO io = ImGui.getIO();
        W = io.getDisplaySizeX();
        H = io.getDisplaySizeY();
        s = Math.max(0.35f, W / BASE_W);
        // Proportions follow the reference: panel 120 units wide, 10 unit gaps, 18 unit header, 16 unit rows.
        gap = 29.6f * s;
        panelW = 355f * s;
        topY = 46f * s;
        headerH = 53f * s;
        rowH = 47f * s;
        corner = 17.8f * s;
        maxPanelH = Math.min(250f * (panelW / 120f), H - topY - 30f * s);
        startX = (W - (panelW * 5 + gap * 4)) / 2f;
    }

    private float anim(String id, float goal, float speed) {
        float v = anims.getOrDefault(id, goal);
        v += (goal - v) * Math.min(1f, ImGui.getIO().getDeltaTime() * speed);
        anims.put(id, v);
        return v;
    }

    private static int col(float r, float g, float b, float a) { return ImGui.getColorU32(r, g, b, Math.max(0f, Math.min(1f, a))); }
    private static int mix(float[] c, float alpha) { return col(c[0], c[1], c[2], alpha); }

    private static ImVec2 textSize(ImFont font, float size, String text) {
        return font.calcTextSizeA(size, Float.MAX_VALUE, 0f, text);
    }

    // ---------- module metadata ----------

    static boolean hasOptions(int mi) { return MODS[mi].length > 1; }

    static String moduleLabel(int mi) { return MODS[mi][0]; }

    private int modCount() { return MODS.length; }

    static int categoryOf(int mi) {
        for (int c = CATS.length - 1; c >= 0; c--) if (mi >= CAT_START[c]) return c;
        return 0;
    }

    private static int panelHeight(int c) {
        return (int) Math.min(maxPanelH, headerH + CAT_COUNT[c] * rowH);
    }

    // ---------- main frame ----------

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        float open = anim("open", 1f, 14f);
        ctx.fill(0, 0, width, height, (int) (0x80 * open) << 24);
        ctx.draw();
        if (!ready) init(client.getWindow().getHandle());
        GLFW.newFrame();
        ImGui.newFrame();
        layout();
        ui(open);
        ImGui.render();
        GL3.renderDrawData(ImGui.getDrawData());
        if (dirty) { dirty = false; Thyron.save(); }
    }

    private void ui(float open) {
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0f, 0f);
        ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, 0f, 0f);
        for (int c = 0; c < CATS.length; c++) panel(c, startX + c * (panelW + gap), topY + (1f - open) * 40f * s, open);
        if (openMod >= 0) popup();
        ImGui.popStyleVar(2);
    }

    // ---------- category panel ----------

    private void panel(int c, float x, float y, float open) {
        int n = CAT_COUNT[c], start = CAT_START[c];
        float h = panelHeight(c);
        float alpha = Math.max(0.01f, open);
        int flags = ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoMove | ImGuiWindowFlags.NoResize
                | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse
                | ImGuiWindowFlags.NoBringToFrontOnFocus | ImGuiWindowFlags.NoNav | ImGuiWindowFlags.NoBackground;
        ImGui.setNextWindowPos(x, y, ImGuiCond.Always);
        ImGui.setNextWindowSize(panelW, h, ImGuiCond.Always);
        if (ImGui.begin("##cat" + c, flags)) {
            ImDrawList d = ImGui.getWindowDrawList();
            // panel body (dark translucent, soft grey border)
            d.addRectFilled(x, y, x + panelW, y + h, col(0.0706f, 0.0706f, 0.0706f, 0.82f * alpha), corner);
            d.addRect(x + 0.5f, y + 0.5f, x + panelW - 0.5f, y + h - 0.5f, col(0.227f, 0.227f, 0.227f, 0.72f * alpha), corner, 0, 1.8f * s);

            // header
            String title = CATS[c];
            float tw = textSize(fontHeader, headerEm, title).x;
            d.addText(fontHeader, headerEm, x + (panelW - tw) / 2f, y + headerH / 2f - headerEm * 0.58f, col(0.98f, 0.98f, 0.98f, 0.97f * alpha), title);
            d.addLine(x + 12f * s, y + headerH - 1.5f * s, x + panelW - 12f * s, y + headerH - 1.5f * s, col(1f, 1f, 1f, 0.20f * alpha), 1f * s);

            float listTop = y + headerH;
            float listBottom = y + h;
            float content = n * rowH;
            float listH = listBottom - listTop;
            float maxScroll = Math.max(0f, content - listH);

            // wheel scroll (only while hovering this panel and not dragging the popup)
            boolean over = ImGui.isWindowHovered() && ImGui.getMousePosX() >= x && ImGui.getMousePosX() <= x + panelW
                    && ImGui.getMousePosY() >= listTop && ImGui.getMousePosY() <= listBottom;
            if (over && !popupDragging) {
                float wheel = ImGui.getIO().getMouseWheel();
                if (wheel != 0f) target[c] = Math.max(0f, Math.min(maxScroll, target[c] - wheel * rowH));
            }
            target[c] = Math.max(0f, Math.min(maxScroll, target[c]));
            scroll[c] += (target[c] - scroll[c]) * Math.min(1f, ImGui.getIO().getDeltaTime() * 14f);

            float startY = listTop - scroll[c];
            d.pushClipRect(x, listTop, x + panelW, listBottom, true);
            for (int i = 0; i < n; i++) {
                int mi = start + i;
                String name = MODS[mi][0];
                float ry = startY + i * rowH;
                float bh = rowH - 5f * s;
                if (ry + bh < listTop || ry > listBottom) continue;

                float bx = x + 6f * s;
                float bw = panelW - 12f * s;
                float by = ry + 2f * s;
                ImGui.setCursorPos(bx - x, by - y);
                ImGui.invisibleButton("##m" + mi, bw, bh);
                boolean hovered = ImGui.isItemHovered() && ImGui.getMousePosY() >= listTop && ImGui.getMousePosY() <= listBottom;
                boolean left = hovered && ImGui.isItemClicked(0);
                boolean right = hovered && ImGui.isMouseClicked(1);
                boolean arrowZone = hovered && ImGui.getMousePosX() >= x + panelW - 48f * s;
                boolean active = Thyron.on(name);

                if (left) {
                    if (arrowZone && hasOptions(mi)) togglePopup(mi, c, x);
                    else {
                        Thyron.CFG.setProperty(name, "" + !active);
                        dirty = true;
                        if (openMod >= 0 && openMod != mi) openMod = -1;
                    }
                } else if (right && hasOptions(mi)) togglePopup(mi, c, x);

                float hv = anim("h:" + name, hovered ? 1f : 0f, 16f);
                float ac = anim("a:" + name, active ? 1f : 0f, 12f);

                // hover / enabled background pill
                float bgA = Math.max(0.255f * hv, 0.243f * ac) * alpha;
                if (bgA > 0.004f) {
                    float br = 0.220f * (1f - ac) + ACCENT[0] * ac, bgc = 0.247f * (1f - ac) + ACCENT[1] * ac, bb = 0.298f * (1f - ac) + ACCENT[2] * ac;
                    d.addRectFilled(bx, ry + 2f * s, bx + bw, ry + 2f * s + bh, col(br, bgc, bb, bgA), 12f * s);
                }

                // centered label
                float textW = textSize(fontRow, rowEm, name).x;
                float t = 0.839f + (0.985f - 0.839f) * ac;
                int tcol = col(t, t, t, 0.96f * alpha);
                float cy = ry + rowH / 2f;
                d.addText(fontRow, rowEm, x + (panelW - textW) / 2f, cy - rowEm * 0.58f, tcol, name);

                // arrow ">" for modules with settings
                if (hasOptions(mi)) {
                    float ax = x + panelW - 24f * s, ay = cy;
                    int acol = col(0.74f, 0.74f, 0.74f, (0.76f + 0.18f * hv) * alpha);
                    float dx = 4.5f * s, dy = 6.5f * s, th = 2.4f * s;
                    d.addLine(ax - dx, ay - dy, ax + dx, ay, acol, th);
                    d.addLine(ax + dx, ay, ax - dx, ay + dy, acol, th);
                }
            }
            d.popClipRect();

            // scrollbar (thin white thumb at the right edge, like the reference)
            if (maxScroll > 0.5f) {
                float trackX = x + panelW - 8.9f * s;
                float thumbH = Math.max(24f * s, listH * Math.min(1f, listH / content));
                float thumbY = listTop + (listH - thumbH) * (scroll[c] / maxScroll);
                d.addRectFilled(trackX, thumbY, trackX + 4.4f * s, thumbY + thumbH, col(1f, 1f, 1f, 0.58f * alpha), 2.2f * s);
            }
        }
        ImGui.end();
    }

    // ---------- settings popup ----------

    private int optHeight(String spec) {
        char k = spec.charAt(0);
        return (int) ((k == 's' ? 76f : 50f) * s);
    }

    private float popupHeight(int mi) {
        float h = 64f * s + 52f * s + 10f * s;
        for (int i = 1; i < MODS[mi].length; i++) h += optHeight(MODS[mi][i]);
        return h + 16f * s;
    }

    private void togglePopup(int mi, int c, float panelX) {
        if (openMod == mi) { openMod = -1; return; }
        openMod = mi;
        popupW = 420f * s;
        popupH = popupHeight(mi);
        popupX = panelX + panelW + 16f * s;
        if (popupX + popupW > W - 12f * s) popupX = panelX - popupW - 16f * s;
        if (popupX < 12f * s) popupX = (W - popupW) / 2f;
        popupY = Math.max(12f * s, Math.min(H - popupH - 12f * s, topY + 24f * s));
    }

    private void popup() {
        int mi = openMod;
        String module = MODS[mi][0];
        float x = popupX, y = popupY, w = popupW, h = popupH;
        float open = anims.getOrDefault("open", 1f);
        float alpha = Math.max(0.01f, open);

        int flags = ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoMove | ImGuiWindowFlags.NoResize
                | ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse
                | ImGuiWindowFlags.NoNav | ImGuiWindowFlags.NoBackground;
        ImGui.setNextWindowPos(x, y, ImGuiCond.Always);
        ImGui.setNextWindowSize(w, h, ImGuiCond.Always);
        if (ImGui.begin("##settings", flags)) {
            ImDrawList d = ImGui.getWindowDrawList();
            ImGuiIO io = ImGui.getIO();
            // body
            d.addRectFilled(x, y, x + w, y + h, col(0.066f, 0.066f, 0.072f, 0.97f * alpha), corner);
            d.addRect(x + 0.5f, y + 0.5f, x + w - 0.5f, y + h - 0.5f, col(0.62f, 0.56f, 0.95f, 0.55f * alpha), corner, 0, 1.8f * s);

            // drag zone (header, without close button)
            ImGui.setCursorPos(0, 0);
            ImGui.invisibleButton("##popupDrag", w - 52f * s, 58f * s);
            boolean hdrHover = ImGui.isItemHovered();
            if (hdrHover && ImGui.isMouseClicked(0)) popupDragging = true;
            if (!ImGui.isMouseDown(0)) popupDragging = false;
            if (popupDragging) {
                popupX = Math.max(0f, Math.min(W - w, popupX + io.getMouseDeltaX()));
                popupY = Math.max(0f, Math.min(H - h, popupY + io.getMouseDeltaY()));
            }
            if (hdrHover || popupDragging) ImGui.setMouseCursor(ImGuiMouseCursor.ResizeAll);

            // close button
            float cs = 30f * s;
            ImGui.setCursorPos(w - cs - 16f * s, 14f * s);
            boolean closeHit = ImGui.invisibleButton("##popupClose", cs, cs);
            boolean closeHover = ImGui.isItemHovered();
            if (closeHit) { openMod = -1; }
            float ccx = x + w - cs / 2f - 16f * s, ccy = y + 14f * s + cs / 2f;
            if (closeHover) d.addCircleFilled(ccx, ccy, 15f * s, col(1f, 0.38f, 0.42f, 0.16f * alpha), 20);
            int xcol = closeHover ? col(1f, 0.48f, 0.52f, alpha) : col(0.86f, 0.86f, 0.9f, 0.72f * alpha);
            float xr = 5.5f * s;
            d.addLine(ccx - xr, ccy - xr, ccx + xr, ccy + xr, xcol, 2.1f * s);
            d.addLine(ccx + xr, ccy - xr, ccx - xr, ccy + xr, xcol, 2.1f * s);

            // title
            d.addText(fontBold, boldEm, x + 22f * s, y + 29f * s - boldEm * 0.58f, col(0.97f, 0.97f, 0.985f, 0.98f * alpha), module);
            d.addLine(x + 18f * s, y + 60f * s, x + w - 18f * s, y + 60f * s, col(1f, 1f, 1f, 0.07f * alpha), 1f * s);

            float rowX = x + 18f * s, rowW = w - 36f * s;
            float cy = y + 64f * s + 10f * s;

            // Enabled row
            float eh = 52f * s;
            d.addRectFilled(rowX, cy, rowX + rowW, cy + eh, col(1f, 1f, 1f, 0.045f * alpha), 12f * s);
            d.addText(fontRow, rowEm * 0.92f, rowX + 16f * s, cy + eh / 2f - rowEm * 0.92f * 0.58f, col(0.90f, 0.90f, 0.94f, 0.95f * alpha), "Enabled");
            boolean on = Thyron.on(module);
            float tw = 46f * s, th = 26f * s;
            float tx = rowX + rowW - 16f * s - tw, ty = cy + (eh - th) / 2f;
            ImGui.setCursorPos(tx - x, ty - y);
            if (ImGui.invisibleButton("##enabled", tw, th)) {
                on = !on;
                Thyron.CFG.setProperty(module, "" + on);
                dirty = true;
            }
            float pt = anim("t:popup.enabled", on ? 1f : 0f, 16f);
            drawToggle(d, tx, ty, tw, th, pt, alpha);
            cy += eh + 8f * s;

            // module options
            for (int i = 1; i < MODS[mi].length; i++) {
                String[] p = MODS[mi][i].split(":");
                String kind = p[0], label = p[1];
                String id = "#" + mi + "_" + i;
                if (kind.equals("t")) {
                    boolean def = p.length > 2 && p[2].equals("1");
                    boolean val = optBool(module, label, def);
                    float rh = 50f * s;
                    d.addRectFilled(rowX, cy, rowX + rowW, cy + rh, col(1f, 1f, 1f, 0.045f * alpha), 12f * s);
                    d.addText(fontRow, rowEm * 0.92f, rowX + 16f * s, cy + rh / 2f - rowEm * 0.92f * 0.58f, col(0.86f, 0.86f, 0.91f, 0.92f * alpha), label);
                    float bx = rowX + rowW - 16f * s - tw, by = cy + (rh - th) / 2f;
                    ImGui.setCursorPos(bx - x, by - y);
                    if (ImGui.invisibleButton("##t" + id, tw, th)) {
                        val = !val;
                        Thyron.CFG.setProperty(key(module, label), "" + val);
                        dirty = true;
                    }
                    float t = anim("t:" + module + "." + label, val ? 1f : 0f, 16f);
                    drawToggle(d, bx, by, tw, th, t, alpha);
                    cy += rh;
                } else if (kind.equals("m")) {
                    String[] opts = p[3].split(",");
                    int def = Integer.parseInt(p[2]);
                    int idx = Math.floorMod((int) optNum(module, label, def), opts.length);
                    float rh = 50f * s;
                    d.addRectFilled(rowX, cy, rowX + rowW, cy + rh, col(1f, 1f, 1f, 0.045f * alpha), 12f * s);
                    d.addText(fontRow, rowEm * 0.92f, rowX + 16f * s, cy + rh / 2f - rowEm * 0.92f * 0.58f, col(0.86f, 0.86f, 0.91f, 0.92f * alpha), label);
                    String cur = opts[idx];
                    float pillW = 142f * s, pillH = 32f * s;
                    float px = rowX + rowW - 12f * s - pillW, py = cy + (rh - pillH) / 2f;
                    ImGui.setCursorPos(px - x, py - y);
                    boolean clicked = ImGui.invisibleButton("##m" + id, pillW, pillH);
                    boolean hover = ImGui.isItemHovered();
                    if (clicked) {
                        idx = (idx + (ImGui.isMouseClicked(1) && hover ? opts.length - 1 : 1)) % opts.length;
                        Thyron.CFG.setProperty(key(module, label), "" + idx);
                        dirty = true;
                        cur = opts[idx];
                    }
                    d.addRectFilled(px, py, px + pillW, py + pillH, col(ACCENT[0], ACCENT[1], ACCENT[2], (hover ? 0.24f : 0.16f) * alpha), 9f * s);
                    d.addRect(px + 0.5f, py + 0.5f, px + pillW - 0.5f, py + pillH - 0.5f, col(ACCENT[0], ACCENT[1], ACCENT[2], 0.42f * alpha), 9f * s, 0, 1f * s);
                    float cw = textSize(fontSmall, smallEm, cur).x;
                    d.addText(fontSmall, smallEm, px + (pillW - cw) / 2f, py + pillH / 2f - smallEm * 0.58f, col(0.95f, 0.94f, 1f, 0.98f * alpha), cur);
                    // tiny chevron
                    float ax = px + pillW - 13f * s, ay = py + pillH / 2f;
                    d.addLine(ax - 3f * s, ay - 1.8f * s, ax, ay + 1.8f * s, col(0.95f, 0.94f, 1f, 0.65f * alpha), 1.7f * s);
                    d.addLine(ax, ay + 1.8f * s, ax + 3f * s, ay - 1.8f * s, col(0.95f, 0.94f, 1f, 0.65f * alpha), 1.7f * s);
                    cy += rh;
                } else if (kind.equals("s")) {
                    float min = Float.parseFloat(p[2]), max = Float.parseFloat(p[3]), step = Float.parseFloat(p[4]), def = Float.parseFloat(p[5]);
                    float val = Math.max(min, Math.min(max, optNum(module, label, def)));
                    float rh = 76f * s;
                    d.addRectFilled(rowX, cy, rowX + rowW, cy + rh, col(1f, 1f, 1f, 0.045f * alpha), 12f * s);
                    d.addText(fontRow, rowEm * 0.92f, rowX + 16f * s, cy + 10f * s + 19f * s - rowEm * 0.92f * 0.58f, col(0.86f, 0.86f, 0.91f, 0.92f * alpha), label);
                    float valueY = cy + 10f * s + 19f * s - smallEm * 0.62f;
                    d.addText(fontSmall, smallEm, rowX + rowW - 16f * s - 52f * s, valueY, col(ACCENT[0], ACCENT[1] + 0.05f, 1f, 0.98f * alpha), fmt(val, step));

                    float sx = rowX + 16f * s, sw = rowW - 32f * s, sy = cy + 52f * s;
                    ImGui.setCursorPos(sx - x, sy - 14f * s - y);
                    ImGui.invisibleButton("##s" + id, sw, 28f * s);
                    boolean activeSlider = ImGui.isItemActive(), hoverSlider = ImGui.isItemHovered();
                    if (activeSlider) {
                        float f = Math.max(0f, Math.min(1f, (ImGui.getMousePosX() - sx) / sw));
                        float raw = min + f * (max - min);
                        float snapped = min + Math.round((raw - min) / step) * step;
                        val = Math.max(min, Math.min(max, snapped));
                        Thyron.CFG.setProperty(key(module, label), fmtStore(val, step));
                        dirty = true;
                    }
                    float fTarget = (val - min) / (max - min);
                    float fAnim = anim("s:" + module + "." + label, fTarget, 18f);
                    float knobX = sx + sw * Math.max(0f, Math.min(1f, fAnim));
                    d.addRectFilled(sx, sy - 3f * s, sx + sw, sy + 3f * s, col(1f, 1f, 1f, 0.10f * alpha), 3f * s);
                    d.addRectFilled(sx, sy - 3f * s, knobX, sy + 3f * s, col(ACCENT[0], ACCENT[1], ACCENT[2], 0.95f * alpha), 3f * s);
                    float kr = (hoverSlider || activeSlider ? 8f : 6.5f) * s;
                    d.addCircleFilled(knobX, sy, kr + 3f * s, col(ACCENT[0], ACCENT[1], ACCENT[2], 0.25f * alpha), 20);
                    d.addCircleFilled(knobX, sy, kr, col(0.97f, 0.97f, 1f, 0.98f * alpha), 20);
                    cy += rh;
                }
            }
            // click outside the popup closes it (panel clicks are handled by the panels)
            if (ImGui.isMouseClicked(0) && openMod == mi) {
                float mx = ImGui.getMousePosX(), my = ImGui.getMousePosY();
                boolean inside = mx >= x && mx <= x + w && my >= y && my <= y + h;
                boolean onPanel = my >= topY && my <= H && mx >= startX && mx <= W - startX;
                if (!inside && !onPanel) openMod = -1;
            }
        }
        ImGui.end();
    }

    private static String fmtStore(float v, float step) {
        if (step >= 1f) return String.format(Locale.ROOT, "%.0f", v);
        if (step >= 0.1f) return String.format(Locale.ROOT, "%.1f", v);
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private void drawToggle(ImDrawList d, float x, float y, float w, float h, float t, float alpha) {
        float r = h / 2f;
        float cr = 0.16f * (1f - t) + ACCENT[0] * t, cg = 0.17f * (1f - t) + ACCENT[1] * t, cb = 0.21f * (1f - t) + ACCENT[2] * t;
        d.addRectFilled(x, y, x + w, y + h, col(cr, cg, cb, (0.88f) * alpha), r);
        d.addRect(x + 0.5f, y + 0.5f, x + w - 0.5f, y + h - 0.5f, col(1f, 1f, 1f, (0.10f + 0.12f * t) * alpha), r, 0, 1f * s);
        float pad = 3f * s, kr = r - pad;
        float kx = x + r + t * (w - h);
        d.addCircleFilled(kx, y + h / 2f, kr, col(0.97f, 0.97f, 1f, 0.98f * alpha), 20);
    }

    // ---------- input ----------

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) {
            if (openMod >= 0) { openMod = -1; return true; }
            close();
            return true;
        }
        boolean editing = ready && ImGui.getIO().getWantTextInput();
        if ((key == 344 || key == Thyron.num("bind", 344)) && !editing) {
            close();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void close() {
        dirty = false;
        Thyron.save();
        super.close();
    }

    @Override
    public boolean shouldPause() { return false; }
}
