package mmx.x6.save;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public final class SaveSlots {

    // TODO: X6 saves to a memory card; the slot count of 3 is a guess (docs/gaps.md, "Save and CONTINUE")
    public static final int COUNT = 3;
    public static final String DIR_PROPERTY = "mmx.saveDir";

    public enum State { EMPTY, DAMAGED, FILLED }

    public record Slot(int number, State state, SaveGame game) {
    }

    private final Path dir;

    public SaveSlots(Path dir) {
        this.dir = dir;
    }

    public static SaveSlots fromProperties() {
        String d = System.getProperty(DIR_PROPERTY);
        return new SaveSlots(d != null ? Path.of(d) : defaultDir());
    }

    public static Path defaultDir() {
        return Path.of(System.getProperty("user.home"), ".mmx-x6", "saves");
    }

    public Path dir() {
        return dir;
    }

    public Path file(int number) {
        check(number);
        return dir.resolve("slot-" + number + ".json");
    }

    public Slot read(int number) {
        Path f = file(number);
        if (!Files.isRegularFile(f)) {
            return new Slot(number, State.EMPTY, null);
        }
        try {
            return new Slot(number, State.FILLED, SaveGame.fromJson(Files.readString(f, StandardCharsets.UTF_8)));
        } catch (IOException | IllegalArgumentException e) {
            System.err.println(f + ": damaged save (" + e.getMessage() + ")");
            return new Slot(number, State.DAMAGED, null);
        }
    }

    public List<Slot> list() {
        List<Slot> out = new ArrayList<>();
        for (int n = 1; n <= COUNT; n++) {
            out.add(read(n));
        }
        return out;
    }

    public void write(int number, SaveGame game) throws IOException {
        Path f = file(number);
        Files.createDirectories(dir);
        Path tmp = dir.resolve("slot-" + number + ".json.tmp");
        Files.writeString(tmp, game.toJson(), StandardCharsets.UTF_8);
        try {
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static List<Slot> emptyList() {
        List<Slot> out = new ArrayList<>();
        for (int n = 1; n <= COUNT; n++) {
            out.add(new Slot(n, State.EMPTY, null));
        }
        return out;
    }

    private static void check(int number) {
        if (number < 1 || number > COUNT) {
            throw new IllegalArgumentException("no save slot " + number);
        }
    }
}
