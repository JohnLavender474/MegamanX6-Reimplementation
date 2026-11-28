package mmx.x6.game;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class Progress {

    public static final int REPLOID_NEW = 0;
    public static final int REPLOID_SAVED = 2;
    public static final int REPLOID_DEAD = 3;
    public static final int REPLOID_LOST = 4;
    public static final int MAX_LIVES = 9;

    public int lives = 2;
    public int souls;
    public int armorParts;
    private final Map<Integer, Integer> reploids = new HashMap<>();
    private final Set<String> cleared = new LinkedHashSet<>();

    public int reploid(int id) {
        return reploids.getOrDefault(id, REPLOID_NEW);
    }

    public void setReploid(int id, int status) {
        reploids.put(id, status);
    }

    public Map<Integer, Integer> reploids() {
        return Collections.unmodifiableMap(reploids);
    }

    public void markCleared(String stageKey) {
        cleared.add(stageKey);
    }

    public boolean isCleared(String stageKey) {
        return cleared.contains(stageKey);
    }

    public Set<String> cleared() {
        return Collections.unmodifiableSet(cleared);
    }
}
