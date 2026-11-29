package mmx.x6.input;

import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.utils.Array;
import java.util.function.Supplier;

public final class GdxPads implements Supplier<Pad> {

    static final int AXIS_TRIGGER_LEFT = 4;
    static final int AXIS_TRIGGER_RIGHT = 5;

    private GdxPad last;

    @Override
    public Pad get() {
        Array<Controller> all = Controllers.getControllers();
        if (all.isEmpty()) {
            last = null;
            return null;
        }
        Controller c = all.first();
        if (last == null || last.controller != c) {
            last = new GdxPad(c);
        }
        return last;
    }

    private static final class GdxPad implements Pad {

        private final Controller controller;

        GdxPad(Controller controller) {
            this.controller = controller;
        }

        @Override
        public String name() {
            return controller.getName();
        }

        @Override
        public boolean button(int code) {
            return controller.getButton(code);
        }

        @Override
        public int buttonCount() {
            return controller.getMaxButtonIndex() + 1;
        }

        @Override
        public float axis(int index) {
            return controller.getAxis(index);
        }

        @Override
        public int axisCount() {
            return controller.getAxisCount();
        }

        @Override
        public PadInput defaultInput(PadButton b) {
            ControllerMapping m = controller.getMapping();
            int code = switch (b) {
                case UP -> m.buttonDpadUp;
                case DOWN -> m.buttonDpadDown;
                case LEFT -> m.buttonDpadLeft;
                case RIGHT -> m.buttonDpadRight;
                case CROSS -> m.buttonA;
                case CIRCLE -> m.buttonB;
                case SQUARE -> m.buttonX;
                case TRIANGLE -> m.buttonY;
                case L1 -> m.buttonL1;
                case R1 -> m.buttonR1;
                case L2 -> m.buttonL2;
                case R2 -> m.buttonR2;
                case SELECT -> m.buttonBack;
                case START -> m.buttonStart;
            };
            if (code != ControllerMapping.UNDEFINED) {
                return PadInput.button(code);
            }
            if (b == PadButton.L2 || b == PadButton.R2) {
                // TODO: the triggers are taken as axes 4 and 5 (the SDL order of the desktop backend) when the mapping has no L2 or R2 button (docs/gaps.md, "Controls")
                int axis = b == PadButton.L2 ? AXIS_TRIGGER_LEFT : AXIS_TRIGGER_RIGHT;
                return axis < axisCount() ? PadInput.axis(axis, 1) : PadInput.NONE;
            }
            return PadInput.NONE;
        }

        @Override
        public PadInput defaultAlt(PadButton b) {
            ControllerMapping m = controller.getMapping();
            return switch (b) {
                case UP -> stick(m.axisLeftY, -1);
                case DOWN -> stick(m.axisLeftY, 1);
                case LEFT -> stick(m.axisLeftX, -1);
                case RIGHT -> stick(m.axisLeftX, 1);
                default -> PadInput.NONE;
            };
        }

        private PadInput stick(int axis, int sign) {
            if (axis == ControllerMapping.UNDEFINED || axis >= axisCount()) {
                return PadInput.NONE;
            }
            return PadInput.axis(axis, sign);
        }
    }
}
