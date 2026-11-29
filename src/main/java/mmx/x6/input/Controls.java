package mmx.x6.input;

import java.util.function.IntPredicate;
import java.util.function.Supplier;

public final class Controls {

    private final Bindings bindings;
    private final Supplier<Pad> source;
    private Pad pad;
    private boolean[] down = new boolean[0];
    private int[] axisDir = new int[0];
    private PadInput padPressed = PadInput.NONE;

    public Controls(Bindings bindings, Supplier<Pad> source) {
        this.bindings = bindings;
        this.source = source;
    }

    public void poll() {
        Pad now = source.get();
        boolean fresh = now != pad;
        pad = now;
        padPressed = PadInput.NONE;
        if (pad == null) {
            down = new boolean[0];
            axisDir = new int[0];
            return;
        }
        if (fresh || down.length != pad.buttonCount() || axisDir.length != pad.axisCount()) {
            down = new boolean[pad.buttonCount()];
            axisDir = new int[pad.axisCount()];
            fresh = true;
        }
        for (int code = 0; code < down.length; code++) {
            boolean d = pad.button(code);
            if (d && !down[code] && !fresh && padPressed.isNone()) {
                padPressed = PadInput.button(code);
            }
            down[code] = d;
        }
        for (int i = 0; i < axisDir.length; i++) {
            float v = pad.axis(i);
            int dir = axisDir[i];
            if (v > Bindings.DEAD_ZONE) {
                dir = 1;
            } else if (v < -Bindings.DEAD_ZONE) {
                dir = -1;
            } else if (Math.abs(v) < Bindings.RECENTRE) {
                dir = 0;
            }
            if (dir != 0 && dir != axisDir[i] && !fresh && padPressed.isNone()) {
                padPressed = PadInput.axis(i, dir);
            }
            axisDir[i] = dir;
        }
    }

    public Bindings bindings() {
        return bindings;
    }

    public Pad pad() {
        return pad;
    }

    public PadInput padPressed() {
        return padPressed;
    }

    public int held(IntPredicate keyDown) {
        return bindings.keyHeld(keyDown) | bindings.padHeld(pad);
    }
}
