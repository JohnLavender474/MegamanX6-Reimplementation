package mmx.x6.input;

public record RawInput(int key, PadInput padInput, Pad pad) {

    public static final RawInput NONE = new RawInput(Bindings.NONE, PadInput.NONE, null);
}
