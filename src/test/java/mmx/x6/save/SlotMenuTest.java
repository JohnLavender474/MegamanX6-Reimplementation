package mmx.x6.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import mmx.x6.audio.Sfx;
import mmx.x6.game.Progress;
import mmx.x6.input.Buttons;
import org.junit.jupiter.api.Test;

class SlotMenuTest {

    private final List<String> sounds = new ArrayList<>();
    private final Sfx sfx = new Sfx() {
        @Override
        public void play(int bank, int id) {
            sounds.add(bank + "/" + id);
        }

        @Override
        public void stop(int bank, int id) {
        }
    };

    private static final SaveGame GAME = SaveGame.of(new Progress(), "yammark");

    private static List<SaveSlots.Slot> slots() {
        return List.of(new SaveSlots.Slot(1, SaveSlots.State.EMPTY, null),
                new SaveSlots.Slot(2, SaveSlots.State.FILLED, GAME),
                new SaveSlots.Slot(3, SaveSlots.State.DAMAGED, null));
    }

    @Test
    void rowsListTheSlotsThenBack() {
        SlotMenu m = SlotMenu.load(sfx, slots());
        assertEquals(List.of("SLOT 1   NO DATA", "SLOT 2   LIVES 2  SOULS 0  CLEARED 0", "SLOT 3   DAMAGED DATA", "BACK"),
                m.rows());
        assertEquals("CONTINUE", m.title());
        assertEquals("DO NOT SAVE", SlotMenu.save(sfx, slots(), GAME, (n, g) -> { }).rows().get(3));
    }

    @Test
    void rowsWrap() {
        SlotMenu m = SlotMenu.load(sfx, slots());
        m.update(Buttons.UP);
        assertEquals(3, m.row());
        m.update(Buttons.DOWN);
        assertEquals(0, m.row());
        assertEquals(List.of("0/12", "0/12"), sounds);
    }

    @Test
    void anEmptyOrDamagedSlotCannotBeLoaded() {
        SlotMenu m = SlotMenu.load(sfx, slots());
        assertEquals(SlotMenu.Result.NONE, m.update(Buttons.START));
        assertEquals("NO DATA IN SLOT 1", m.message());
        m.update(Buttons.UP);
        m.update(Buttons.UP);
        assertEquals(SlotMenu.Result.NONE, m.update(Buttons.JUMP));
        assertEquals("SLOT 3 IS DAMAGED", m.message());
        assertEquals(List.of("0/6", "0/12", "0/12", "0/6"), sounds);
        assertNull(m.picked());
    }

    @Test
    void theErrorMessageGoesAwayAfterItsTime() {
        SlotMenu m = SlotMenu.load(sfx, slots());
        m.update(Buttons.START);
        for (int i = 0; i < 119; i++) {
            m.update(0);
        }
        assertEquals("NO DATA IN SLOT 1", m.message());
        m.update(0);
        assertNull(m.message());
    }

    @Test
    void aFilledSlotLoads() {
        SlotMenu m = SlotMenu.load(sfx, slots());
        m.update(Buttons.DOWN);
        assertEquals(SlotMenu.Result.LOADED, m.update(Buttons.START));
        assertEquals(GAME, m.picked());
        assertEquals(List.of("0/12", "0/34"), sounds);
    }

    @Test
    void backReturns() {
        SlotMenu m = SlotMenu.load(sfx, slots());
        m.update(Buttons.UP);
        assertEquals(SlotMenu.Result.BACK, m.update(Buttons.START));
    }

    @Test
    void aSaveWritesTheSlotThenEndsAfterTheMessage() {
        List<String> written = new ArrayList<>();
        SlotMenu m = SlotMenu.save(sfx, slots(), GAME, (n, g) -> written.add(n + ":" + g.select()));
        assertEquals(SlotMenu.Result.NONE, m.update(Buttons.START));
        assertEquals(List.of("1:yammark"), written);
        assertEquals("SAVED TO SLOT 1", m.message());
        assertEquals(SaveSlots.State.FILLED, m.slots().get(0).state());
        for (int i = 0; i < SlotMenu.SAVED_UPDATES - 1; i++) {
            assertEquals(SlotMenu.Result.NONE, m.update(i % 2 == 0 ? Buttons.START : 0));
        }
        assertEquals(SlotMenu.Result.SAVED, m.update(0));
        assertEquals(List.of("1:yammark"), written, "presses during the message do not save again");
        assertEquals(List.of("0/34"), sounds);
    }

    @Test
    void aFilledOrDamagedSlotIsWrittenOver() {
        List<Integer> written = new ArrayList<>();
        SlotMenu m = SlotMenu.save(sfx, slots(), GAME, (n, g) -> written.add(n));
        m.update(Buttons.UP);
        m.update(Buttons.UP);
        m.update(Buttons.START);
        assertEquals(List.of(3), written);
        SlotMenu filled = SlotMenu.save(sfx, slots(), GAME, (n, g) -> written.add(n));
        filled.update(Buttons.DOWN);
        filled.update(Buttons.START);
        assertEquals(List.of(3, 2), written);
    }

    @Test
    void aFailedWriteStaysOnTheScreen() {
        SlotMenu m = SlotMenu.save(sfx, slots(), GAME, (n, g) -> {
            throw new IOException("disk full");
        });
        assertEquals(SlotMenu.Result.NONE, m.update(Buttons.START));
        assertEquals("SAVE FAILED", m.message());
        assertEquals(List.of("0/6"), sounds);
        assertEquals(SaveSlots.State.EMPTY, m.slots().get(0).state());
    }

    @Test
    void doNotSaveSkips() {
        List<Integer> written = new ArrayList<>();
        SlotMenu m = SlotMenu.save(sfx, slots(), GAME, (n, g) -> written.add(n));
        m.update(Buttons.UP);
        assertEquals(SlotMenu.Result.SKIPPED, m.update(Buttons.JUMP));
        assertTrue(written.isEmpty());
    }
}
