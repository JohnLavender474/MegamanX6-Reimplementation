package mmx.x6.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.badlogic.gdx.Input.Keys;
import org.junit.jupiter.api.Test;

class ControlsTest {

    private Pad plugged;
    private final Controls controls = new Controls(new Bindings(), () -> plugged);

    @Test
    void keyboardAndPadWorkTogether() {
        FakePad pad = new FakePad("pad");
        plugged = pad;
        pad.down.add(PadButton.CIRCLE.ordinal());
        controls.poll();
        assertEquals(Buttons.DASH | Buttons.JUMP, controls.held(k -> k == Keys.K));
    }

    @Test
    void unplugAndReplugKeepsTheRebinds() {
        FakePad pad = new FakePad("pad");
        plugged = pad;
        controls.poll();
        controls.bindings().bindPad(pad, PadButton.CROSS, PadInput.button(9));
        pad.down.add(9);
        assertEquals(Buttons.JUMP, controls.held(k -> false));
        plugged = null;
        controls.poll();
        assertNull(controls.pad());
        assertEquals(0, controls.held(k -> false));
        FakePad again = new FakePad("pad");
        again.down.add(9);
        plugged = again;
        controls.poll();
        assertSame(again, controls.pad());
        assertEquals(Buttons.JUMP, controls.held(k -> false));
    }

    @Test
    void padPressIsTheFirstButtonThatWentDownThisFrame() {
        FakePad pad = new FakePad("pad");
        plugged = pad;
        controls.poll();
        assertEquals(PadInput.NONE, controls.padPressed());
        pad.down.add(7);
        controls.poll();
        assertEquals(PadInput.button(7), controls.padPressed());
        controls.poll();
        assertEquals(PadInput.NONE, controls.padPressed(), "a held button is not a new press");
        pad.down.add(3);
        controls.poll();
        assertEquals(PadInput.button(3), controls.padPressed());
    }

    @Test
    void buttonsHeldWhenThePadIsPluggedInAreNotPresses() {
        FakePad pad = new FakePad("pad");
        pad.down.add(5);
        plugged = pad;
        controls.poll();
        assertEquals(PadInput.NONE, controls.padPressed());
    }

    @Test
    void anAxisPastTheDeadZoneIsAPressOnceUntilItRecentres() {
        FakePad pad = new FakePad("pad");
        plugged = pad;
        controls.poll();
        pad.axes[3] = 0.4f;
        controls.poll();
        assertEquals(PadInput.NONE, controls.padPressed(), "inside the dead zone");
        pad.axes[3] = 0.8f;
        controls.poll();
        assertEquals(PadInput.axis(3, 1), controls.padPressed());
        controls.poll();
        assertEquals(PadInput.NONE, controls.padPressed(), "a held axis is not a new press");
        pad.axes[3] = 0.4f;
        controls.poll();
        pad.axes[3] = 0.8f;
        controls.poll();
        assertEquals(PadInput.NONE, controls.padPressed(), "the axis did not come back under the re-centre limit");
        pad.axes[3] = 0.1f;
        controls.poll();
        assertEquals(PadInput.NONE, controls.padPressed());
        pad.axes[3] = 0.8f;
        controls.poll();
        assertEquals(PadInput.axis(3, 1), controls.padPressed());
        pad.axes[3] = -0.8f;
        controls.poll();
        assertEquals(PadInput.axis(3, -1), controls.padPressed(), "a flip to the other side is a press");
    }

    @Test
    void aButtonPressComesBeforeAnAxisPress() {
        FakePad pad = new FakePad("pad");
        plugged = pad;
        controls.poll();
        pad.axes[0] = 1f;
        pad.down.add(4);
        controls.poll();
        assertEquals(PadInput.button(4), controls.padPressed());
    }

    @Test
    void anAxisHeldWhenThePadIsPluggedInIsNotAPress() {
        FakePad pad = new FakePad("pad");
        pad.axes[4] = 1f;
        plugged = pad;
        controls.poll();
        controls.poll();
        assertEquals(PadInput.NONE, controls.padPressed());
    }

    @Test
    void theStickMovesLikeTheDpad() {
        FakePad pad = new FakePad("pad").withLeftStick();
        plugged = pad;
        pad.axes[0] = 0.9f;
        controls.poll();
        assertEquals(Buttons.RIGHT, controls.held(k -> false));
        pad.down.add(PadButton.UP.ordinal());
        assertEquals(Buttons.RIGHT | Buttons.UP, controls.held(k -> false));
    }
}
