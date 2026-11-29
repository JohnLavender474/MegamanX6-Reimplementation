package mmx.x6.input;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntPredicate;

public final class Bindings {

    public static final int NONE = -1;
    // TODO: the dead zone of 0.5 is a guess (docs/gaps.md, "Controls")
    public static final float DEAD_ZONE = 0.5f;
    // TODO: the re-centre limit of 0.25 is a guess (docs/gaps.md, "Controls")
    public static final float RECENTRE = 0.25f;

    private static final PadButton[] ALL = PadButton.values();

    private final int[] keys = new int[ALL.length];
    private final Map<String, PadLayout> pads = new HashMap<>();

    public Bindings() {
        resetKeys();
    }

    public int key(PadButton b) {
        return keys[b.ordinal()];
    }

    public void bindKey(PadButton b, int code) {
        int old = keys[b.ordinal()];
        for (int i = 0; i < keys.length; i++) {
            if (keys[i] == code) {
                keys[i] = old;
            }
        }
        keys[b.ordinal()] = code;
    }

    public void resetKeys() {
        for (PadButton b : ALL) {
            keys[b.ordinal()] = b.defaultKey;
        }
    }

    public int keyHeld(IntPredicate keyDown) {
        int held = 0;
        for (PadButton b : ALL) {
            if (keyDown.test(keys[b.ordinal()])) {
                held |= b.bit;
            }
        }
        return held;
    }

    public PadInput padInput(Pad pad, PadButton b) {
        return layout(pad).main[b.ordinal()];
    }

    public PadInput padAlt(Pad pad, PadButton b) {
        return layout(pad).alt[b.ordinal()];
    }

    public void bindPad(Pad pad, PadButton b, PadInput in) {
        if (in.isNone()) {
            return;
        }
        PadLayout l = layout(pad);
        PadInput old = l.main[b.ordinal()];
        for (int i = 0; i < ALL.length; i++) {
            if (l.main[i].equals(in)) {
                l.main[i] = old;
            }
            if (l.alt[i].equals(in)) {
                l.alt[i] = PadInput.NONE;
            }
        }
        l.main[b.ordinal()] = in;
    }

    public void resetPad(Pad pad) {
        pads.remove(pad.name());
    }

    public int padHeld(Pad pad) {
        if (pad == null) {
            return 0;
        }
        PadLayout l = layout(pad);
        int held = 0;
        for (PadButton b : ALL) {
            if (l.main[b.ordinal()].held(pad) || l.alt[b.ordinal()].held(pad)) {
                held |= b.bit;
            }
        }
        return held;
    }

    private PadLayout layout(Pad pad) {
        return pads.computeIfAbsent(pad.name(), n -> PadLayout.defaults(pad));
    }

    private static final class PadLayout {

        final PadInput[] main = new PadInput[ALL.length];
        final PadInput[] alt = new PadInput[ALL.length];

        static PadLayout defaults(Pad pad) {
            PadLayout l = new PadLayout();
            for (PadButton b : ALL) {
                l.main[b.ordinal()] = orNone(pad.defaultInput(b));
                l.alt[b.ordinal()] = orNone(pad.defaultAlt(b));
            }
            for (PadButton b : ALL) {
                PadInput a = l.alt[b.ordinal()];
                for (PadInput m : l.main) {
                    if (m.equals(a)) {
                        l.alt[b.ordinal()] = PadInput.NONE;
                    }
                }
            }
            return l;
        }

        private static PadInput orNone(PadInput in) {
            return in == null ? PadInput.NONE : in;
        }
    }
}
