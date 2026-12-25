package pl.thyron;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Util;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Thyron implements ClientModInitializer {
    public static final Properties CFG = new Properties();
    private boolean wasDown, openRequested;

    // biezace ustawienia (zapisywane same) i folder z nazwanymi configami
    private static final Path CURRENT = Path.of("config", "thyron.properties");
    private static final Path DIR = Path.of("config", "thyron");
    private static final String EXT = ".properties";
    public static boolean on(String k) { return Boolean.parseBoolean(CFG.getProperty(k, "false")); }
    public static int num(String k, int def) {
        try { return Integer.parseInt(CFG.getProperty(k, "" + def)); } catch (NumberFormatException e) { return def; }
    }
    public static boolean save() { return write(CURRENT); }

    private static boolean write(Path file) {
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) { CFG.store(w, "Thyron"); }
            return true;
        } catch (IOException e) { return false; }
    }
    // nieudany odczyt nie kasuje biezacych ustawien
    private static boolean read(Path file) {
        Properties read = new Properties();
        try (Reader r = Files.newBufferedReader(file)) { read.load(r); }
        catch (IOException | IllegalArgumentException e) { return false; }
        CFG.clear();
        CFG.putAll(read);
        return true;
    }

    // tylko znaki bezpieczne w nazwie pliku
    public static String cleanName(String name) { return name.replaceAll("[^A-Za-z0-9 _-]", "").trim(); }
    private static Path config(String name) { return DIR.resolve(name + EXT); }
    public static boolean saveConfig(String name) { return write(config(name)); }
    public static boolean loadConfig(String name) { return read(config(name)) && save(); }
    public static boolean deleteConfig(String name) {
        try { return Files.deleteIfExists(config(name)); }
        catch (IOException e) { return false; }
    }
    public static List<String> configs() {
        try (var files = Files.list(DIR)) {
            return files.map(f -> f.getFileName().toString())
                    .filter(n -> n.endsWith(EXT))
                    .map(n -> n.substring(0, n.length() - EXT.length()))
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        } catch (IOException e) { return List.of(); }
    }
    public static void openFolder() {
        try { Files.createDirectories(DIR); }
        catch (IOException e) { return; }
        Util.getOperatingSystem().open(DIR.toFile());
    }
    // wyglad i klawisz menu zostaja
    public static void clearModules() {
        CFG.stringPropertyNames().stream()
                .filter(k -> !k.startsWith("look.") && !k.startsWith("cfg.") && !k.equals("accent") && !k.equals("bind"))
                .forEach(CFG::remove);
        save();
    }

    // stare profile 1/2/3 staja sie configami, zeby nic nie przepadlo
    private static void migrateProfiles() {
        if (Files.exists(CURRENT)) return;
        String last = "1";
        try { last = Files.readString(Path.of("config", "thyron-profile.txt")).trim(); }
        catch (IOException ignored) { }
        for (int p = 1; p <= 3; p++) {
            Path old = Path.of("config", "thyron-" + p + EXT);
            if (!Files.exists(old)) continue;
            try {
                Files.createDirectories(DIR);
                if (!Files.exists(config("profil " + p))) Files.copy(old, config("profil " + p));
                if (last.equals("" + p)) Files.copy(old, CURRENT);
            } catch (IOException ignored) { }
        }
    }

    @Override
    public void onInitializeClient() {
        migrateProfiles();
        read(CURRENT);
        Modules.init();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) ->
                dispatcher.register(ClientCommandManager.literal("thyron").executes(ctx -> {
                    openRequested = true; // otwieramy w nastepnym ticku, po zamknieciu czatu
                    return 1;
                })));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            long window = mc.getWindow().getHandle();
            // prawy Shift (344) dziala zawsze, plus klawisz ustawiony w Bind
            boolean down = InputUtil.isKeyPressed(window, 344) || InputUtil.isKeyPressed(window, num("bind", 344));
            if (mc.currentScreen == null && (openRequested || down && !wasDown)) {
                openRequested = false;
                mc.setScreen(new ClickGui());
            }
            wasDown = down;
        });
    }
}
