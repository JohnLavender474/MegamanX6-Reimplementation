package mmx.x6.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.Input.Keys;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BindingsTest {

    @Test
    void defaultKeysAreTheOldKeyMap() {
        Bindings b = new Bindings();
        assertEquals(Buttons.BUSTER | Buttons.DASH | Buttons.WEAPON | Buttons.DOWN | Buttons.RIGHT,
                b.keyHeld(Set.of(Keys.J, Keys.L, Keys.I, Keys.S, Keys.D)::contains));
        assertEquals(Buttons.JUMP | Buttons.WEAPON_PREV | Buttons.WEAPON_NEXT | Buttons.UP | Buttons.LEFT,
                b.keyHeld(Set.of(Keys.K, Keys.Q, Keys.O, Keys.W, Keys.A)::contains));
        assertEquals(Buttons.START, b.keyHeld(k -> k == Keys.ENTER));
    }

    @Test
    void newButtonsHaveTheirOwnKeysAndBits() {
        Bindings b = new Bindings();
        assertEquals(Buttons.GIGA, b.keyHeld(k -> k == Keys.P));
        assertEquals(Buttons.L2, b.keyHeld(k -> k == Keys.E));
        assertEquals(Buttons.SELECT, b.keyHeld(k -> k == Keys.SHIFT_RIGHT));
        assertEquals(0x40, PadButton.R2.bit, "X6 internal bit 0x40 is the Giga attack on R2 (weapons.md)");
    }

    @Test
    void everyButtonHasAnOwnBitAndAnOwnDefaultKey() {
        Set<Integer> bits = new HashSet<>();
        Set<Integer> keys = new HashSet<>();
        for (PadButton p : PadButton.values()) {
            assertEquals(1, Integer.bitCount(p.bit), p.name());
            assertTrue(bits.add(p.bit), p.name());
            assertTrue(keys.add(p.defaultKey), p.name());
        }
        assertFalse(keys.contains(Keys.R), "R restarts the stage");
        assertFalse(keys.contains(Keys.F1), "F1 shows the boxes");
        assertFalse(keys.contains(Keys.ESCAPE), "Esc goes back");
    }

    @Test
    void aKeyBoundToAnotherButtonSwaps() {
        Bindings b = new Bindings();
        b.bindKey(PadButton.CROSS, Keys.L);
        assertEquals(Keys.L, b.key(PadButton.CROSS));
        assertEquals(Keys.K, b.key(PadButton.CIRCLE));
        assertEquals(Buttons.JUMP, b.keyHeld(k -> k == Keys.L));
        b.bindKey(PadButton.CROSS, Keys.SPACE);
        assertEquals(Buttons.JUMP, b.keyHeld(k -> k == Keys.SPACE));
        assertEquals(0, b.keyHeld(k -> k == Keys.L));
    }

    @Test
    void resetKeys() {
        Bindings b = new Bindings();
        b.bindKey(PadButton.START, Keys.SPACE);
        b.resetKeys();
        assertEquals(Keys.ENTER, b.key(PadButton.START));
    }

    @Test
    void padStartsWithItsDefaultLayout() {
        Bindings b = new Bindings();
        FakePad pad = new FakePad("pad");
        pad.down.add(PadButton.CROSS.ordinal());
        pad.down.add(PadButton.L1.ordinal());
        assertEquals(Buttons.JUMP | Buttons.WEAPON_PREV, b.padHeld(pad));
        pad.down.add(PadButton.R2.ordinal());
        pad.down.add(PadButton.SELECT.ordinal());
        assertEquals(Buttons.JUMP | Buttons.WEAPON_PREV | Buttons.GIGA | Buttons.SELECT, b.padHeld(pad));
        assertEquals(0, b.padHeld(null));
    }

    @Test
    void padRebindSwapsAndIsKeptByName() {
        Bindings b = new Bindings();
        FakePad pad = new FakePad("pad");
        b.bindPad(pad, PadButton.CROSS, PadButton.SQUARE.ordinal());
        assertEquals(PadButton.SQUARE.ordinal(), b.padCode(pad, PadButton.CROSS));
        assertEquals(PadButton.CROSS.ordinal(), b.padCode(pad, PadButton.SQUARE));
        FakePad again = new FakePad("pad");
        assertEquals(PadButton.SQUARE.ordinal(), b.padCode(again, PadButton.CROSS));
        FakePad other = new FakePad("other");
        assertEquals(PadButton.CROSS.ordinal(), b.padCode(other, PadButton.CROSS));
        b.resetPad(pad);
        assertEquals(PadButton.CROSS.ordinal(), b.padCode(pad, PadButton.CROSS));
    }
}
