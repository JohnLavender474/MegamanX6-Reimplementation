package mmx.x6.game;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mmx.x6.level.Checkpoint;
import org.junit.jupiter.api.Test;

class QuakeTest {

    private static int[] run(Quake q, int n) {
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            out[i] = q.step();
        }
        return out;
    }

    @Test
    void offsetChangesDirectionEveryCUpdatesAndEndsAfterAUpdates() {
        Quake q = new Quake();
        q.start(8, 2, 2);
        assertArrayEquals(new int[] {2, 2, -2, -2, 2, 2, -2, -2, 0, 0}, run(q, 10));
        assertFalse(q.running());
    }

    @Test
    void periodOneAlternatesEachUpdate() {
        Quake q = new Quake();
        q.start(5, 3, 1);
        assertArrayEquals(new int[] {3, -3, 3, -3, 3, 0}, run(q, 6));
    }

    @Test
    void timeIsAnUnsignedByte() {
        Quake q = new Quake();
        q.start(-106, 4, 2);
        assertEquals(150, q.time());
        run(q, 149);
        assertTrue(q.running());
        q.step();
        assertFalse(q.running());
    }

    @Test
    void periodZeroActsAsOne() {
        Quake q = new Quake();
        q.start(3, 1, 0);
        assertArrayEquals(new int[] {1, -1, 1, 0}, run(q, 4));
    }

    @Test
    void newCallRestartsTimeDirectionAndCounter() {
        Quake q = new Quake();
        q.start(60, 2, 2);
        run(q, 3);
        q.start(4, 3, 2);
        assertEquals(4, q.time());
        assertArrayEquals(new int[] {3, 3, -3, -3, 0}, run(q, 5));
    }

    @Test
    void cameraAddsBothSlotsToYAndDoesNotDrift() {
        CameraController cam = new CameraController();
        cam.reset(new Checkpoint(0, 0, 0, 944, 0, 8000, 0, 2000, true, 1));
        cam.setFollow(true);
        cam.quake(4, 2, 2);
        cam.quake2(2, 1, 1);
        int[] ys = new int[6];
        for (int i = 0; i < ys.length; i++) {
            cam.update(160, 944 + 150);
            ys[i] = (int) cam.y();
        }
        assertArrayEquals(new int[] {947, 945, 942, 942, 944, 944}, ys);
        assertFalse(cam.quakeRunning());
    }

    @Test
    void cameraMovesWhenTheFollowIsOff() {
        CameraController cam = new CameraController();
        cam.reset(new Checkpoint(0, 0, 0, 944, 0, 8000, 0, 2000, true, 1));
        cam.quake(2, 2, 1);
        cam.update(160, 944 + 150);
        assertEquals(946, cam.y());
        cam.update(160, 944 + 150);
        assertEquals(942, cam.y());
        cam.update(160, 944 + 150);
        assertEquals(944, cam.y());
    }

    @Test
    void cameraSkipsTheQuakeDuringAGatePass() {
        CameraController cam = new CameraController();
        cam.reset(new Checkpoint(0, 0, 0, 944, 0, 8000, 0, 2000, true, 1));
        cam.quake(3, 2, 1);
        cam.update(160, 944 + 150, false);
        assertEquals(944, cam.y());
        assertTrue(cam.quakeRunning());
        cam.update(160, 944 + 150, true);
        assertEquals(946, cam.y());
    }

    @Test
    void checkpointStartStopsTheQuakes() {
        CameraController cam = new CameraController();
        Checkpoint cp = new Checkpoint(0, 0, 0, 944, 0, 8000, 0, 2000, true, 1);
        cam.reset(cp);
        cam.quake(60, 2, 2);
        cam.quake2(60, 2, 2);
        cam.update(160, 944 + 150);
        cam.reset(cp);
        assertFalse(cam.quakeRunning());
        assertEquals(944, cam.y());
    }
}
