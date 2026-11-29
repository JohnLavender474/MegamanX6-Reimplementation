package mmx.x6.input;

public record PadInput(Kind kind, int index, int sign) {

    public enum Kind { NONE, BUTTON, AXIS }

    public static final PadInput NONE = new PadInput(Kind.NONE, -1, 0);

    public static PadInput button(int code) {
        return code < 0 ? NONE : new PadInput(Kind.BUTTON, code, 0);
    }

    public static PadInput axis(int index, int sign) {
        return index < 0 || sign == 0 ? NONE : new PadInput(Kind.AXIS, index, sign < 0 ? -1 : 1);
    }

    public boolean isNone() {
        return kind == Kind.NONE;
    }

    public boolean held(Pad pad) {
        return switch (kind) {
            case NONE -> false;
            case BUTTON -> pad.button(index);
            case AXIS -> pad.axis(index) * sign > Bindings.DEAD_ZONE;
        };
    }

    public String label() {
        return switch (kind) {
            case NONE -> "-";
            case BUTTON -> "BUTTON " + index;
            case AXIS -> "AXIS " + index + (sign < 0 ? "-" : "+");
        };
    }
}
