package dev.wiktorfila.filamcui.demo.showcase;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Demonstration data for the showcase. Everything here is invented and labelled as such where it is shown; live
 * readings in the showcase come from the running game instead.
 */
final class DemoData {
    private DemoData() {}

    record Server(String name, String address, int online, int capacity, int ping, String version, boolean favorite) {
        String players() {
            return online + " / " + capacity;
        }
    }

    static final List<Server> SERVERS = List.of(
        new Server("Lantern Valley", "lantern.example.net", 84, 200, 23, "26.3", true),
        new Server("Copper Coast SMP", "coppercoast.example.org", 12, 40, 41, "26.3", false),
        new Server("Obsidian Arena", "arena.example.com", 311, 500, 67, "26.3", true),
        new Server("Quiet Meadow", "meadow.example.net", 3, 20, 18, "26.3", false),
        new Server("Builders' Guild", "guild.example.org", 57, 120, 35, "26.2", false),
        new Server("Northern Reach", "reach.example.com", 0, 60, 120, "26.3", false),
        new Server("Sunken Archive", "archive.example.net", 26, 80, 54, "26.3", false));

    record Mod(String name, String version, List<Mod> children) {}

    static final List<Mod> MODS = List.of(
        new Mod("Fabric API", "0.167.0", List.of(
            new Mod("Fabric Rendering", "8.1.2", List.of()),
            new Mod("Fabric Screen API", "5.2.5", List.of()),
            new Mod("Fabric Key Mappings", "1.3.0", List.of()))),
        new Mod("FilaMCUI", "2.0.0", List.of()),
        new Mod("Minecraft", "26.3", List.of()));

    /** Many rows for the virtualized list demonstration. */
    static List<String> manyEntries(int count) {
        List<String> entries = new ArrayList<>(count);
        String[] kinds = {"Saved hotbar", "Waypoint", "Screenshot", "Schematic", "Recording"};
        for (int i = 1; i <= count; i++) entries.add(kinds[i % kinds.length] + " " + i);
        return entries;
    }

    /** A smooth, deterministic signal for charts, between about 0.2 and 1. */
    static float signal(double time, int seed) {
        Random random = new Random(seed);
        double phase = random.nextDouble() * 10;
        return (float) (0.55 + 0.25 * Math.sin(time * 1.3 + phase) + 0.12 * Math.sin(time * 3.7 + phase * 2)
            + 0.06 * Math.sin(time * 9.1 + phase * 3));
    }
}
