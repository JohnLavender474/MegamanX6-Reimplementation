package mmx.x6.input;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class FakePad implements Pad {

    public static final int AXES = 6;

    public final Set<Integer> down = new HashSet<>();
    public final float[] axes = new float[AXES];
    public final Map<PadButton, PadInput> defaults = new EnumMap<>(PadButton.class);
    public final Map<PadButton, PadInput> alts = new EnumMap<>(PadButton.class);
    private final String name;

    public FakePad(String name) {
        this.name = name;
        for (PadButton b : PadButton.values()) {
            defaults.put(b, PadInput.button(b.ordinal()));
        }
    }

    public FakePad withLeftStick() {
        alts.put(PadButton.LEFT, PadInput.axis(0, -1));
        alts.put(PadButton.RIGHT, PadInput.axis(0, 1));
        alts.put(PadButton.UP, PadInput.axis(1, -1));
        alts.put(PadButton.DOWN, PadInput.axis(1, 1));
        return this;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean button(int code) {
        return down.contains(code);
    }

    @Override
    public int buttonCount() {
        return 16;
    }

    @Override
    public float axis(int index) {
        return axes[index];
    }

    @Override
    public int axisCount() {
        return AXES;
    }

    @Override
    public PadInput defaultInput(PadButton b) {
        return defaults.getOrDefault(b, PadInput.NONE);
    }

    @Override
    public PadInput defaultAlt(PadButton b) {
        return alts.getOrDefault(b, PadInput.NONE);
    }
}
