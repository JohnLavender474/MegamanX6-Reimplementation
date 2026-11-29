package mmx.x6.input;

public interface Pad {

    String name();

    boolean button(int code);

    int buttonCount();

    float axis(int index);

    int axisCount();

    PadInput defaultInput(PadButton b);

    PadInput defaultAlt(PadButton b);
}
