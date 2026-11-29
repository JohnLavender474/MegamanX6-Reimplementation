package mmx.x6.game.enemy.yammark;

import static mmx.x6.physics.Grids.grid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import mmx.x6.game.Sim;
import mmx.x6.game.fx.Explosion;
import mmx.x6.game.player.BusterShot;
import mmx.x6.level.Checkpoint;
import mmx.x6.level.RecordDef;
import org.junit.jupiter.api.Test;

class KillerMothTest {

    private static final String SKY = "................................................................";
    private static final String FLOOR = "################################################################";
    private static final float FLOOR_Y = 160;
    private static final int HOME_X = 200;
    private static final int HOME_Y = 100;
    private static final long SPREAD = 0x9E3779B97F4A7C15L;
    private static final Set<Integer> APPEAR_UPDATES = Set.of(2, 10, 18, 34, 50, 66, 82, 98);
    private static final Set<String> START_POINTS = new HashSet<>();

    static {
        for (int y : new int[] {30, 90, 150, 210}) {
            START_POINTS.add(-16 + "," + y);
            START_POINTS.add(336 + "," + y);
        }
        for (int x : new int[] {40, 120, 200, 280}) {
            START_POINTS.add(x + "," + -16);
            START_POINTS.add(x + "," + 256);
        }
    }

    private static Sim flat(float playerX, int camX) {
        String[] rows = new String[16];
        Arrays.fill(rows, SKY);
        rows[10] = FLOOR;
        rows[11] = FLOOR;
        Sim s = Sim.on(grid(rows)).playerAt(playerX, FLOOR_Y);
        camera(s, camX);
        return s;
    }

    private static void camera(Sim s, int camX) {
        s.world.camera.reset(new Checkpoint(0, 0, camX, 0, camX, camX, 0, 0, true, 1));
    }

    private static KillerMoth moth(Sim s, int id, int x, int y) {
        KillerMoth m = new KillerMoth(s.world, new RecordDef(9, "KillerMoth", "main", 0, 4, id, 0, x, y));
        s.world.entities.add(m);
        return m;
    }

    private static int stepUntilVisible(Sim s, KillerMoth m, int limit) {
        for (int i = 1; i <= limit; i++) {
            s.step(0);
            if (m.visible()) {
                return i;
            }
        }
        throw new AssertionError("the moth did not appear in " + limit + " updates");
    }

    private static int edge(KillerMoth m) {
        if (m.x == -16) {
            return 0;
        }
        if (m.x == 336) {
            return 1;
        }
        return -1;
    }

    private static Sim entering(int wantedEdge, float playerX) {
        for (long seed = 0; seed < 200; seed++) {
            Sim s = flat(playerX, 0);
            s.world.rng.setSeed(seed * SPREAD);
            KillerMoth m = moth(s, 1, HOME_X, HOME_Y);
            stepUntilVisible(s, m, 120);
            if (edge(m) == wantedEdge) {
                return s;
            }
        }
        throw new AssertionError("no seed gives edge " + wantedEdge);
    }

    private static KillerMoth find(Sim s) {
        return s.world.entities.stream().filter(e -> e instanceof KillerMoth).map(e -> (KillerMoth) e)
                .findFirst().orElse(null);
    }

    private static long flames(Sim s) {
        return s.world.entities.stream().filter(e -> e.getClass().getSimpleName().equals("Flame")).count();
    }

    private static void flyHome(Sim s, KillerMoth m, boolean faceRight) {
        assertEquals(KillerMoth.Step.ENTER, m.step());
        assertEquals(3, m.flameMode());
        assertEquals(4, m.anim().anim());
        assertNotNull(m.hurtBox());
        assertNotNull(m.contactBox());
        float startDist = (float) Math.hypot(HOME_X - m.x, HOME_Y - m.y);
        for (int i = 0; i < 400 && m.step() == KillerMoth.Step.ENTER; i++) {
            float px = m.x;
            float py = m.y;
            float before = (float) Math.hypot(HOME_X - px, HOME_Y - py);
            s.step(0);
            assertEquals(faceRight, m.faceRight, "facing at update " + i);
            if (m.step() == KillerMoth.Step.ENTER) {
                assertEquals(1.25, Math.hypot(m.x - px, m.y - py), 0.01, "speed at update " + i);
                float after = (float) Math.hypot(HOME_X - m.x, HOME_Y - m.y);
                assertEquals(before - 1.25f, after, 0.05f, "straight line at update " + i);
            }
        }
        assertTrue(startDist > 50);
        assertEquals(KillerMoth.Step.HOVER, m.step());
        assertEquals(HOME_X, m.x, 0);
        assertEquals(HOME_Y, m.y, 0);
    }

    @Test
    void waitsHiddenWhileItsSpawnPointIsOffScreen() {
        Sim s = flat(40, 0);
        KillerMoth m = moth(s, 1, 360, HOME_Y);
        for (int i = 0; i < 300; i++) {
            s.step(0);
            assertFalse(m.visible());
            assertNull(m.hurtBox());
            assertNull(m.contactBox());
            assertEquals(0, m.flameMode());
            assertEquals(360, m.x, 0);
            assertEquals(HOME_Y, m.y, 0);
            assertEquals(KillerMoth.Step.ENTER, m.step());
        }
        assertTrue(s.world.entities.contains(m));
        camera(s, 100);
        stepUntilVisible(s, m, 120);
        assertTrue(START_POINTS.contains((int) (m.x - 100) + "," + (int) m.y), m.x + "," + m.y);
    }

    @Test
    void appearsAtOneOfTheSixteenPointsAfterADelayFromTheTable() {
        Set<Integer> edges = new HashSet<>();
        Set<Integer> delays = new HashSet<>();
        for (long seed = 0; seed < 64; seed++) {
            Sim s = flat(40, 0);
            s.world.rng.setSeed(seed * SPREAD);
            KillerMoth m = moth(s, 1, HOME_X, HOME_Y);
            int at = stepUntilVisible(s, m, 120);
            assertTrue(APPEAR_UPDATES.contains(at), "appeared at update " + at);
            assertTrue(START_POINTS.contains((int) m.x + "," + (int) m.y), m.x + "," + m.y);
            edges.add(edge(m));
            delays.add(at);
        }
        assertTrue(edges.contains(0));
        assertTrue(edges.contains(1));
        assertTrue(delays.size() > 1);
    }

    @Test
    void entersFromTheLeftEdgeAndKeepsItsFacing() {
        Sim s = entering(0, 100);
        KillerMoth m = find(s);
        assertTrue(m.faceRight);
        flyHome(s, m, true);
    }

    @Test
    void entersFromTheRightEdgeAndKeepsItsFacing() {
        Sim s = entering(1, 100);
        KillerMoth m = find(s);
        assertFalse(m.faceRight);
        flyHome(s, m, false);
    }

    @Test
    void handsOverToHoverAtItsSpawnPoint() {
        Sim s = entering(1, 40);
        KillerMoth m = find(s);
        flyHome(s, m, false);
        s.step(0);
        assertEquals(KillerMoth.Step.HOVER, m.step());
        assertEquals(1, m.flameMode());
        assertEquals(0, m.anim().anim());
        assertFalse(m.faceRight);
        int swoopAt = -1;
        for (int i = 1; i <= 220 && swoopAt < 0; i++) {
            s.step(0);
            if (m.step() == KillerMoth.Step.SWOOP) {
                swoopAt = i;
            }
        }
        assertTrue(swoopAt >= 180 && swoopAt <= 192, "swoop at " + swoopAt);
    }

    @Test
    void cannotBeHitBeforeItAppearsAndDiesDuringTheEntry() {
        Sim s = flat(40, 0);
        s.world.rng.setSeed(3);
        KillerMoth m = moth(s, 1, HOME_X, HOME_Y);
        s.step(0);
        assertFalse(m.visible());
        s.world.entities.add(new BusterShot(s.world, 19, HOME_X - 4, HOME_Y, true));
        s.step(0);
        assertFalse(m.dead);
        assertEquals(8, m.hp);
        stepUntilVisible(s, m, 120);
        s.steps(20, 0);
        assertEquals(KillerMoth.Step.ENTER, m.step());
        s.world.entities.add(new BusterShot(s.world, 19, m.x - 4, m.y, true));
        s.step(0);
        assertTrue(m.dead);
        s.step(0);
        assertNull(find(s));
        assertEquals(0, flames(s));
        assertTrue(s.world.entities.stream().anyMatch(e -> e instanceof Explosion));
    }

    @Test
    void idZeroStartsInHoverAtItsSpawnPoint() {
        Sim s = flat(180, 0);
        KillerMoth m = moth(s, 0, HOME_X, HOME_Y);
        assertTrue(m.visible());
        assertEquals(KillerMoth.Step.HOVER, m.step());
        assertEquals(1, m.flameMode());
        assertNotNull(m.hurtBox());
        s.step(0);
        assertEquals(HOME_X, m.x, 0);
        assertEquals(HOME_Y, m.y, 0);
        int swoopAt = -1;
        for (int i = 1; i <= 30 && swoopAt < 0; i++) {
            s.step(0);
            assertTrue(m.visible());
            if (m.step() == KillerMoth.Step.SWOOP) {
                swoopAt = i;
            }
        }
        assertTrue(swoopAt > 0 && swoopAt <= 12, "swoop at " + swoopAt);
    }

    @Test
    void facesLeftWhenThePlayerHasTheSameX() {
        Sim s = flat(HOME_X, 0);
        KillerMoth m = moth(s, 0, HOME_X, HOME_Y);
        for (int i = 0; i < 5; i++) {
            s.step(0);
            assertEquals(m.x, s.world.player.x, 0, "x at update " + i);
            assertFalse(m.faceRight, "facing at update " + i);
        }
    }

    @Test
    void swoopSnapsInTheUpdateThatItArrives() {
        Sim s = flat(140, 0);
        KillerMoth m = moth(s, 0, HOME_X, HOME_Y);
        boolean circled = false;
        for (int i = 0; i < 400 && !circled; i++) {
            s.step(0);
            if (m.step() == KillerMoth.Step.SWOOP) {
                float tx = s.world.player.x;
                float ty = s.world.player.y - 48;
                assertTrue(Math.abs(tx - m.x) >= 3 || Math.abs(ty - m.y) >= 3,
                        "in SWOOP within 3 px of the target at update " + i + ": " + m.x + "," + m.y);
            }
            circled = m.step() == KillerMoth.Step.CIRCLE;
        }
        assertTrue(circled);
        assertEquals(s.world.player.x, m.x, 0);
        assertEquals(s.world.player.y - 48, m.y, 0);
    }
}
