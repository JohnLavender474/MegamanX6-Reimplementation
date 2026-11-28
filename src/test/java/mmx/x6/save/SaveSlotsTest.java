package mmx.x6.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import mmx.x6.game.Progress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SaveSlotsTest {

    private static SaveGame game(int lives) {
        Progress p = new Progress();
        p.lives = lives;
        p.markCleared("intro");
        return SaveGame.of(p, "wolfang");
    }

    @Test
    void aFolderThatDoesNotExistHasThreeEmptySlots(@TempDir Path dir) {
        List<SaveSlots.Slot> list = new SaveSlots(dir.resolve("none")).list();
        assertEquals(SaveSlots.COUNT, list.size());
        for (int i = 0; i < list.size(); i++) {
            assertEquals(i + 1, list.get(i).number());
            assertEquals(SaveSlots.State.EMPTY, list.get(i).state());
            assertNull(list.get(i).game());
        }
    }

    @Test
    void aWrittenSlotReadsBack(@TempDir Path dir) throws IOException {
        SaveSlots slots = new SaveSlots(dir.resolve("saves"));
        slots.write(2, game(4));
        List<SaveSlots.Slot> list = slots.list();
        assertEquals(SaveSlots.State.EMPTY, list.get(0).state());
        assertEquals(SaveSlots.State.FILLED, list.get(1).state());
        assertEquals(game(4), list.get(1).game());
        assertEquals(SaveSlots.State.EMPTY, list.get(2).state());
        assertFalse(Files.exists(dir.resolve("saves").resolve("slot-2.json.tmp")));
        slots.write(2, game(7));
        assertEquals(7, slots.read(2).game().lives());
    }

    @Test
    void aBadFileIsDamagedAndASaveWritesOverIt(@TempDir Path dir) throws IOException {
        SaveSlots slots = new SaveSlots(dir);
        Files.writeString(slots.file(1), "{ \"version\": 1, \"lives\": ");
        assertEquals(SaveSlots.State.DAMAGED, slots.read(1).state());
        slots.write(1, game(3));
        assertEquals(SaveSlots.State.FILLED, slots.read(1).state());
    }

    @Test
    void thePropertySetsTheFolder(@TempDir Path dir) {
        String old = System.getProperty(SaveSlots.DIR_PROPERTY);
        System.setProperty(SaveSlots.DIR_PROPERTY, dir.toString());
        try {
            assertEquals(dir, SaveSlots.fromProperties().dir());
        } finally {
            if (old == null) {
                System.clearProperty(SaveSlots.DIR_PROPERTY);
            } else {
                System.setProperty(SaveSlots.DIR_PROPERTY, old);
            }
        }
    }

    @Test
    void slotNumbersOutOfRangeAreRefused(@TempDir Path dir) {
        SaveSlots slots = new SaveSlots(dir);
        assertThrows(IllegalArgumentException.class, () -> slots.file(0));
        assertThrows(IllegalArgumentException.class, () -> slots.file(SaveSlots.COUNT + 1));
    }
}
