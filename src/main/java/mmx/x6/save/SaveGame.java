package mmx.x6.save;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import mmx.x6.game.Progress;

// TODO: the X6 save layout is not read; boss_choice and the play time are not saved (docs/gaps.md, "Save and CONTINUE")
public record SaveGame(int lives, int souls, int armorParts, Map<Integer, Integer> reploids,
                       List<String> cleared, String select) {

    public static final int VERSION = 1;
    private static final int MAX_PARTS = 0xFF;

    public SaveGame {
        reploids = Map.copyOf(reploids);
        cleared = List.copyOf(cleared);
    }

    public static SaveGame of(Progress p, String select) {
        return new SaveGame(p.lives, p.souls, p.armorParts, p.reploids(), new ArrayList<>(p.cleared()), select);
    }

    public Progress toProgress() {
        Progress p = new Progress();
        p.lives = lives;
        p.souls = souls;
        p.armorParts = armorParts;
        reploids.forEach(p::setReploid);
        cleared.forEach(p::markCleared);
        return p;
    }

    public String toJson() {
        StringBuilder b = new StringBuilder();
        b.append("{\n");
        b.append("  \"version\": ").append(VERSION).append(",\n");
        b.append("  \"lives\": ").append(lives).append(",\n");
        b.append("  \"souls\": ").append(souls).append(",\n");
        b.append("  \"armorParts\": ").append(armorParts).append(",\n");
        b.append("  \"reploids\": {");
        String sep = "";
        for (Map.Entry<Integer, Integer> e : new TreeMap<>(reploids).entrySet()) {
            b.append(sep).append('"').append(e.getKey()).append("\": ").append(e.getValue());
            sep = ", ";
        }
        b.append("},\n");
        b.append("  \"cleared\": [");
        sep = "";
        for (String key : cleared) {
            b.append(sep);
            quote(b, key);
            sep = ", ";
        }
        b.append("],\n");
        b.append("  \"select\": ");
        if (select == null) {
            b.append("null");
        } else {
            quote(b, select);
        }
        b.append("\n}\n");
        return b.toString();
    }

    private static void quote(StringBuilder b, String s) {
        b.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') {
                b.append('\\').append(c);
            } else if (c < 0x20) {
                b.append(String.format("\\u%04x", (int) c));
            } else {
                b.append(c);
            }
        }
        b.append('"');
    }

    public static SaveGame fromJson(String json) {
        JsonValue root;
        try {
            root = new JsonReader().parse(json);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("not JSON: " + e.getMessage(), e);
        }
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException("not a JSON object");
        }
        int version = number(root, "version");
        if (version != VERSION) {
            throw new IllegalArgumentException("unknown version " + version);
        }
        int lives = range(root, "lives", 0, Progress.MAX_LIVES);
        int souls = range(root, "souls", 0, Integer.MAX_VALUE);
        int parts = range(root, "armorParts", 0, MAX_PARTS);
        Map<Integer, Integer> reploids = new TreeMap<>();
        JsonValue r = root.get("reploids");
        if (r == null || !r.isObject()) {
            throw new IllegalArgumentException("reploids: not an object");
        }
        for (JsonValue v = r.child; v != null; v = v.next) {
            int id;
            try {
                id = Integer.parseInt(v.name);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("reploids: bad id " + v.name, e);
            }
            if (id < 0 || !v.isNumber()) {
                throw new IllegalArgumentException("reploids: bad entry " + v.name);
            }
            int status = v.asInt();
            if (status != Progress.REPLOID_NEW && status != Progress.REPLOID_SAVED
                    && status != Progress.REPLOID_DEAD && status != Progress.REPLOID_LOST) {
                throw new IllegalArgumentException("reploids: bad status " + status + " for " + id);
            }
            reploids.put(id, status);
        }
        List<String> cleared = new ArrayList<>();
        JsonValue c = root.get("cleared");
        if (c == null || !c.isArray()) {
            throw new IllegalArgumentException("cleared: not an array");
        }
        for (JsonValue v = c.child; v != null; v = v.next) {
            if (!v.isString()) {
                throw new IllegalArgumentException("cleared: not a string");
            }
            cleared.add(v.asString());
        }
        JsonValue s = root.get("select");
        String select = s == null || s.isNull() ? null : s.asString();
        return new SaveGame(lives, souls, parts, reploids, cleared, select);
    }

    private static int number(JsonValue root, String name) {
        JsonValue v = root.get(name);
        if (v == null || !v.isNumber()) {
            throw new IllegalArgumentException(name + ": not a number");
        }
        return v.asInt();
    }

    private static int range(JsonValue root, String name, int min, int max) {
        int v = number(root, name);
        if (v < min || v > max) {
            throw new IllegalArgumentException(name + ": " + v + " is not in " + min + ".." + max);
        }
        return v;
    }
}
