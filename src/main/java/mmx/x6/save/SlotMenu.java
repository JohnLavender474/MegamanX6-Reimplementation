package mmx.x6.save;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import mmx.x6.audio.Sfx;
import mmx.x6.frontend.FrontEnd;
import mmx.x6.frontend.OptionsMenu;
import mmx.x6.input.Buttons;

public final class SlotMenu {

    public enum Mode { LOAD, SAVE }

    public enum Result { NONE, BACK, LOADED, SAVED, SKIPPED }

    @FunctionalInterface
    public interface Writer {
        void write(int number, SaveGame game) throws IOException;
    }

    // TODO: the save screen shows "SAVED TO SLOT n" for 60 updates before the stage select; X6's memory card screens are not read (docs/gaps.md, "Save and CONTINUE")
    public static final int SAVED_UPDATES = 60;
    private static final int PICK = Buttons.START | Buttons.JUMP;

    private final Sfx sfx;
    private final Mode mode;
    private final SaveGame toSave;
    private final Writer writer;
    private final List<SaveSlots.Slot> slots = new ArrayList<>();
    private int row;
    private String message;
    private int messageTimer;
    private int savedTimer;
    private SaveGame picked;

    private SlotMenu(Sfx sfx, Mode mode, SaveGame toSave, Writer writer, List<SaveSlots.Slot> slots) {
        this.sfx = sfx;
        this.mode = mode;
        this.toSave = toSave;
        this.writer = writer;
        open(slots);
    }

    public static SlotMenu load(Sfx sfx, List<SaveSlots.Slot> slots) {
        return new SlotMenu(sfx, Mode.LOAD, null, null, slots);
    }

    public static SlotMenu save(Sfx sfx, List<SaveSlots.Slot> slots, SaveGame game, Writer writer) {
        return new SlotMenu(sfx, Mode.SAVE, game, writer, slots);
    }

    public void open(List<SaveSlots.Slot> list) {
        slots.clear();
        slots.addAll(list);
        row = 0;
        message = null;
        messageTimer = 0;
        savedTimer = 0;
        picked = null;
    }

    public Mode mode() {
        return mode;
    }

    public int row() {
        return row;
    }

    public String message() {
        return message;
    }

    public SaveGame picked() {
        return picked;
    }

    public List<SaveSlots.Slot> slots() {
        return List.copyOf(slots);
    }

    public String title() {
        return mode == Mode.LOAD ? "CONTINUE" : "SAVE THE GAME?";
    }

    public List<String> rows() {
        List<String> out = new ArrayList<>();
        for (SaveSlots.Slot s : slots) {
            out.add(slotText(s));
        }
        out.add(mode == Mode.LOAD ? "BACK" : "DO NOT SAVE");
        return out;
    }

    public static String slotText(SaveSlots.Slot s) {
        String head = "SLOT " + s.number() + "   ";
        return switch (s.state()) {
            case EMPTY -> head + "NO DATA";
            case DAMAGED -> head + "DAMAGED DATA";
            case FILLED -> head + "LIVES " + s.game().lives() + "  SOULS " + s.game().souls()
                    + "  CLEARED " + s.game().cleared().size();
        };
    }

    public Result update(int pressed) {
        if (savedTimer > 0) {
            return --savedTimer == 0 ? Result.SAVED : Result.NONE;
        }
        if (messageTimer > 0 && --messageTimer == 0) {
            message = null;
        }
        int rows = slots.size() + 1;
        if ((pressed & Buttons.UP) != 0) {
            row = (row + rows - 1) % rows;
            sfx.play(0, FrontEnd.SOUND_MOVE);
        } else if ((pressed & Buttons.DOWN) != 0) {
            row = (row + 1) % rows;
            sfx.play(0, FrontEnd.SOUND_MOVE);
        } else if ((pressed & PICK) != 0) {
            return pick();
        }
        return Result.NONE;
    }

    private Result pick() {
        if (row == slots.size()) {
            sfx.play(0, FrontEnd.SOUND_PICK);
            return mode == Mode.LOAD ? Result.BACK : Result.SKIPPED;
        }
        SaveSlots.Slot s = slots.get(row);
        if (mode == Mode.LOAD) {
            if (s.state() != SaveSlots.State.FILLED) {
                sfx.play(0, OptionsMenu.SOUND_ERROR);
                show(s.state() == SaveSlots.State.EMPTY ? "NO DATA IN SLOT " + s.number()
                        : "SLOT " + s.number() + " IS DAMAGED");
                return Result.NONE;
            }
            sfx.play(0, FrontEnd.SOUND_PICK);
            picked = s.game();
            return Result.LOADED;
        }
        try {
            writer.write(s.number(), toSave);
        } catch (IOException | RuntimeException e) {
            System.err.println("save to slot " + s.number() + " failed: " + e.getMessage());
            sfx.play(0, OptionsMenu.SOUND_ERROR);
            show("SAVE FAILED");
            return Result.NONE;
        }
        sfx.play(0, FrontEnd.SOUND_PICK);
        slots.set(row, new SaveSlots.Slot(s.number(), SaveSlots.State.FILLED, toSave));
        message = "SAVED TO SLOT " + s.number();
        messageTimer = 0;
        savedTimer = SAVED_UPDATES;
        return Result.NONE;
    }

    private void show(String text) {
        message = text;
        messageTimer = OptionsMenu.MESSAGE_UPDATES;
    }
}
