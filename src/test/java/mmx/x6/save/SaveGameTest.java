package mmx.x6.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import mmx.x6.game.Progress;
import org.junit.jupiter.api.Test;

class SaveGameTest {

    private static Progress progress() {
        Progress p = new Progress();
        p.lives = 5;
        p.souls = 664;
        p.armorParts = 0x08;
        p.setReploid(3, Progress.REPLOID_SAVED);
        p.setReploid(12, Progress.REPLOID_DEAD);
        p.markCleared("intro");
        p.markCleared("yammark");
        return p;
    }

    @Test
    void progressRoundTripsThroughJson() {
        SaveGame g = SaveGame.of(progress(), "turtloid");
        SaveGame back = SaveGame.fromJson(g.toJson());
        assertEquals(g, back);
        Progress p = back.toProgress();
        assertEquals(5, p.lives);
        assertEquals(664, p.souls);
        assertEquals(0x08, p.armorParts);
        assertEquals(Progress.REPLOID_SAVED, p.reploid(3));
        assertEquals(Progress.REPLOID_DEAD, p.reploid(12));
        assertEquals(Progress.REPLOID_NEW, p.reploid(4));
        assertTrue(p.isCleared("yammark"));
        assertEquals(List.of("intro", "yammark"), List.copyOf(p.cleared()));
        assertEquals("turtloid", back.select());
    }

    @Test
    void newProgressRoundTripsWithNoSelectRow() {
        SaveGame g = SaveGame.of(new Progress(), null);
        SaveGame back = SaveGame.fromJson(g.toJson());
        assertEquals(2, back.lives());
        assertEquals(Map.of(), back.reploids());
        assertEquals(List.of(), back.cleared());
        assertNull(back.select());
    }

    @Test
    void theSaveIsACopyOfTheProgress() {
        Progress p = progress();
        SaveGame g = SaveGame.of(p, "yammark");
        p.lives = 1;
        p.setReploid(3, Progress.REPLOID_LOST);
        p.markCleared("sheldon");
        assertEquals(5, g.lives());
        assertEquals(Progress.REPLOID_SAVED, (int) g.reploids().get(3));
        assertEquals(2, g.cleared().size());
    }

    @Test
    void badDataIsRefused() {
        String good = SaveGame.of(progress(), "yammark").toJson();
        assertThrows(IllegalArgumentException.class, () -> SaveGame.fromJson("{ not json"));
        assertThrows(IllegalArgumentException.class, () -> SaveGame.fromJson("[1, 2]"));
        assertThrows(IllegalArgumentException.class, () -> SaveGame.fromJson(good.replace("\"version\": 1", "\"version\": 2")));
        assertThrows(IllegalArgumentException.class, () -> SaveGame.fromJson(good.replace("\"lives\": 5", "\"lives\": 10")));
        assertThrows(IllegalArgumentException.class, () -> SaveGame.fromJson(good.replace("\"souls\": 664", "\"souls\": -1")));
        assertThrows(IllegalArgumentException.class, () -> SaveGame.fromJson(good.replace("\"armorParts\": 8", "\"armorParts\": 256")));
        assertThrows(IllegalArgumentException.class, () -> SaveGame.fromJson(good.replace("\"3\": 2", "\"3\": 1")));
        assertThrows(IllegalArgumentException.class, () -> SaveGame.fromJson(good.replace("\"3\": 2", "\"x\": 2")));
        assertThrows(IllegalArgumentException.class, () -> SaveGame.fromJson(good.replace("\"lives\": 5,", "")));
    }
}
