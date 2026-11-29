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
        b.bindPad(pad, PadButton.CROSS, PadInput.button(PadButton.SQUARE.ordinal()));
        assertEquals(PadInput.button(PadButton.SQUARE.ordinal()), b.padInput(pad, PadButton.CROSS));
        assertEquals(PadInput.button(PadButton.CROSS.ordinal()), b.padInput(pad, PadButton.SQUARE));
        FakePad again = new FakePad("pad");
        assertEquals(PadInput.button(PadButton.SQUARE.ordinal()), b.padInput(again, PadButton.CROSS));
        FakePad other = new FakePad("other");
        assertEquals(PadInput.button(PadButton.CROSS.ordinal()), b.padInput(other, PadButton.CROSS));
        b.resetPad(pad);
        assertEquals(PadInput.button(PadButton.CROSS.ordinal()), b.padInput(pad, PadButton.CROSS));
    }

    @Test
    void anAxisDirectionIsHeldPastTheDeadZone() {
        Bindings b = new Bindings();
        FakePad pad = new FakePad("pad");
        b.bindPad(pad, PadButton.CROSS, PadInput.axis(2, 1));
        pad.axes[2] = Bindings.DEAD_ZONE;
        assertEquals(0, b.padHeld(pad), "the dead zone itself is not held");
        pad.axes[2] = 0.9f;
        assertEquals(Buttons.JUMP, b.padHeld(pad));
        pad.axes[2] = -0.9f;
        assertEquals(0, b.padHeld(pad), "the other direction is not held");
    }

    @Test
    void theLeftStickAndTheDpadBothMove() {
        Bindings b = new Bindings();
        FakePad pad = new FakePad("pad").withLeftStick();
        assertEquals(PadInput.axis(1, -1), b.padAlt(pad, PadButton.UP));
        pad.axes[0] = -1f;
        pad.axes[1] = 0.8f;
        assertEquals(Buttons.LEFT | Buttons.DOWN, b.padHeld(pad));
        pad.axes[0] = 0f;
        pad.axes[1] = 0f;
        pad.down.add(PadButton.RIGHT.ordinal());
        assertEquals(Buttons.RIGHT, b.padHeld(pad));
    }

    @Test
    void mixedButtonAndAxisBindingsSwap() {
        Bindings b = new Bindings();
        FakePad pad = new FakePad("pad").withLeftStick();
        PadInput trigger = PadInput.axis(5, 1);
        b.bindPad(pad, PadButton.R2, trigger);
        b.bindPad(pad, PadButton.CROSS, trigger);
        assertEquals(trigger, b.padInput(pad, PadButton.CROSS));
        assertEquals(PadInput.button(PadButton.CROSS.ordinal()), b.padInput(pad, PadButton.R2),
                "the button of the other row moves to R2");
        b.bindPad(pad, PadButton.CROSS, PadInput.button(PadButton.CROSS.ordinal()));
        assertEquals(PadInput.button(PadButton.CROSS.ordinal()), b.padInput(pad, PadButton.CROSS));
        assertEquals(trigger, b.padInput(pad, PadButton.R2), "the axis goes back to R2");
    }

    @Test
    void aStickDirectionTakenFromAnAltSlotLeavesTheOtherRowItsMain() {
        Bindings b = new Bindings();
        FakePad pad = new FakePad("pad").withLeftStick();
        b.bindPad(pad, PadButton.CROSS, PadInput.axis(1, -1));
        assertEquals(PadInput.axis(1, -1), b.padInput(pad, PadButton.CROSS));
        assertEquals(PadInput.NONE, b.padAlt(pad, PadButton.UP));
        assertEquals(PadInput.button(PadButton.UP.ordinal()), b.padInput(pad, PadButton.UP));
        pad.axes[1] = -1f;
        assertEquals(Buttons.JUMP, b.padHeld(pad));
        b.resetPad(pad);
        assertEquals(PadInput.axis(1, -1), b.padAlt(pad, PadButton.UP));
        assertEquals(Buttons.UP, b.padHeld(pad));
    }

    @Test
    void noneIsNotBound() {
        Bindings b = new Bindings();
        FakePad pad = new FakePad("pad");
        b.bindPad(pad, PadButton.CROSS, PadInput.NONE);
        assertEquals(PadInput.button(PadButton.CROSS.ordinal()), b.padInput(pad, PadButton.CROSS));
    }
}
