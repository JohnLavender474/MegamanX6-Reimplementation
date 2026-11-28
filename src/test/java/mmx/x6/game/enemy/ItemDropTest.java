package mmx.x6.game.enemy;

import static mmx.x6.physics.Grids.grid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Random;
import mmx.x6.game.DamageTables;
import mmx.x6.game.Entity;
import mmx.x6.game.Progress;
import mmx.x6.game.Sim;
import mmx.x6.game.TestTarget;
import mmx.x6.game.World;
import mmx.x6.game.player.PlayerConst;
import mmx.x6.level.Checkpoint;
import mmx.x6.level.RecordDef;
import mmx.x6.stage.StageRun;
import mmx.x6.stage.Stages;
import org.junit.jupiter.api.Test;

class ItemDropTest {

    private static final String SKY = "................................................................";
    private static final String FLOOR = "################################################################";

    private static Sim flat(float playerX) {
        String[] rows = new String[16];
        Arrays.fill(rows, SKY);
        rows[10] = FLOOR;
        rows[11] = FLOOR;
        Sim s = Sim.on(grid(rows)).playerAt(playerX, 160);
        s.world.camera.reset(new Checkpoint(0, 0, 0, 0, 0, 0, 0, 0, true, 1));
        s.world.camera.setFollow(false);
        return s;
    }

    private static int seedFor(int table, int wanted) {
        for (int seed = 0; seed < 100000; seed++) {
            if (DropItem.pick(table, new Random(seed).nextInt(256)) == wanted) {
                return seed;
            }
        }
        throw new AssertionError("no seed");
    }

    private static Item spawn(Sim s, Item i) {
        s.world.entities.add(i);
        return i;
    }

    @Test
    void eachSlotGetsItsWeightOutOf256() {
        for (int table = 6; table < DropItem.TABLES; table++) {
            int[] weights = DropItem.weights(table);
            assertNotNull(weights, "table " + table);
            assertEquals(256, Arrays.stream(weights).sum(), "table " + table);
            int[] counts = new int[weights.length];
            for (int roll = 0; roll < 256; roll++) {
                int kind = DropItem.pick(table, roll);
                int slot = Arrays.stream(DropItem.SLOT_KINDS).boxed().toList().indexOf(kind);
                counts[slot]++;
            }
            assertTrue(Arrays.equals(weights, counts), "table " + table + " " + Arrays.toString(counts));
        }
    }

    @Test
    void table18IsCumulativeInColumnOrder() {
        assertEquals(DropItem.NONE, DropItem.pick(18, 0));
        assertEquals(DropItem.NONE, DropItem.pick(18, 191));
        assertEquals(Item.SMALL_LIFE, DropItem.pick(18, 192));
        assertEquals(Item.SMALL_LIFE, DropItem.pick(18, 221));
        assertEquals(Item.LARGE_LIFE, DropItem.pick(18, 222));
        assertEquals(Item.LARGE_LIFE, DropItem.pick(18, 228));
        assertEquals(Item.SMALL_WEAPON, DropItem.pick(18, 229));
        assertEquals(Item.SMALL_WEAPON, DropItem.pick(18, 244));
        assertEquals(Item.LARGE_WEAPON, DropItem.pick(18, 245));
        assertEquals(Item.LARGE_WEAPON, DropItem.pick(18, 254));
        assertEquals(Item.RARE, DropItem.pick(18, 255));
    }

    @Test
    void normalRollsOneByteOfTheWorldRandom() {
        Sim s = flat(40);
        int seed = seedFor(6, Item.SMALL_LIFE);
        s.world.rng.setSeed(seed);
        Item i = DropItem.drop(s.world, 200, 100, 6, World.DIFFICULTY);
        assertNotNull(i);
        assertEquals(Item.SMALL_LIFE, i.kind());
        Random check = new Random(seed);
        check.nextInt(256);
        assertEquals(check.nextInt(), s.world.rng.nextInt());
        s.step(0);
        assertTrue(s.world.entities.contains(i));
    }

    @Test
    void hardDropsNothingAndRollsNothing() {
        Sim s = flat(40);
        s.world.rng.setSeed(seedFor(6, Item.SMALL_LIFE));
        long before = new Random(seedFor(6, Item.SMALL_LIFE)).nextLong();
        assertNull(DropItem.drop(s.world, 200, 100, 6, DropItem.HARD));
        assertEquals(before, s.world.rng.nextLong());
    }

    @Test
    void tablesWithNoKnownSlotDropNothing() {
        Sim s = flat(40);
        for (int table = 0; table < 6; table++) {
            assertNull(DropItem.weights(table));
            assertNull(DropItem.drop(s.world, 200, 100, table, World.DIFFICULTY));
        }
        assertNull(DropItem.drop(s.world, 200, 100, 24, World.DIFFICULTY));
    }

    @Test
    void weapon55KillDropsNothing() {
        Sim s = flat(40);
        Entity obj = new TestTarget(200, 100, 16, 16, 1, DamageTables.Table.NORMAL);
        int seed = seedFor(6, Item.SMALL_LIFE);
        s.world.rng.setSeed(seed);
        assertNull(DropItem.dropUnlessWeapon55(s.world, obj, 6, DropItem.NO_DROP_WEAPON));
        s.world.rng.setSeed(seed);
        Item i = DropItem.dropUnlessWeapon55(s.world, obj, 6, 0);
        assertNotNull(i);
        assertEquals(200, i.x, 0.01);
    }

    @Test
    void itemFallsToTheFloor() {
        Sim s = flat(400);
        Item i = spawn(s, new Item(200, 100, Item.SMALL_LIFE, null));
        s.steps(60, 0);
        assertFalse(i.dead);
        assertEquals(160, i.box().bottom(), 0.01);
        assertEquals(200, i.x, 0.01);
    }

    @Test
    void largeLifeHealsEightWithAPause() {
        Sim s = flat(40);
        s.world.player.hp = 20;
        Item i = spawn(s, new Item(40, 150, Item.LARGE_LIFE, null));
        s.step(0);
        assertEquals(Item.State.HEAL, i.state());
        assertSame(i, s.world.pauseOwner);
        assertTrue(s.world.locked());
        assertFalse(i.visible());
        s.steps(Item.LARGE_HEAL * Item.HEAL_EVERY + 2, 0);
        assertEquals(28, s.world.player.hp);
        assertEquals(Item.LARGE_HEAL, s.sfx.count(0, 13));
        assertTrue(i.dead || !s.world.entities.contains(i));
        assertNull(s.world.pauseOwner);
        assertFalse(s.world.locked());
    }

    @Test
    void healStopsAtTheMaximum() {
        Sim s = flat(40);
        s.world.player.hp = PlayerConst.MAX_HP - 1;
        spawn(s, new Item(40, 150, Item.LARGE_LIFE, null));
        s.steps(40, 0);
        assertEquals(PlayerConst.MAX_HP, s.world.player.hp);
        assertEquals(1, s.sfx.count(0, 13));
        assertNull(s.world.pauseOwner);
    }

    @Test
    void fullHpTakesTheItemWithNoHeal() {
        Sim s = flat(40);
        Item i = spawn(s, new Item(40, 150, Item.SMALL_LIFE, null));
        s.step(0);
        assertTrue(i.dead);
        assertNull(s.world.pauseOwner);
        assertEquals(0, s.sfx.count(0, 13));
        assertEquals(PlayerConst.MAX_HP, s.world.player.hp);
    }

    @Test
    void rareItemGivesALifeUpToTheCap() {
        Sim s = flat(40);
        int lives = s.world.progress.lives;
        Item i = spawn(s, new Item(40, 150, Item.RARE, null));
        s.step(0);
        assertTrue(i.dead);
        assertEquals(lives + 1, s.world.progress.lives);
        s.world.progress.lives = Progress.MAX_LIVES;
        spawn(s, new Item(40, 150, Item.RARE, null));
        s.step(0);
        assertEquals(Progress.MAX_LIVES, s.world.progress.lives);
        assertEquals(1, s.sfx.count(0, 21));
    }

    @Test
    void droppedItemBlinksThenGoes() {
        Sim s = flat(40);
        Item i = spawn(s, new Item(250, 100, Item.SMALL_WEAPON, null));
        s.steps(Item.LIFETIME - Item.BLINK - 1, 0);
        assertTrue(i.visible());
        boolean hidden = false;
        for (int n = 0; n < Item.BLINK - 2; n++) {
            s.step(0);
            hidden |= !i.visible();
            assertFalse(i.dead);
        }
        assertTrue(hidden);
        s.steps(3, 0);
        assertTrue(i.dead);
        assertFalse(s.world.entities.contains(i));
    }

    @Test
    void placedItemStaysAndOnlyKnownKindsAreMade() {
        Sim s = flat(40);
        RecordDef r = new RecordDef(3, "Item", "main", 0, 47, Item.LARGE_LIFE, 0, 250, 100);
        Item i = Item.placed(r);
        assertNotNull(i);
        spawn(s, i);
        s.steps(Item.LIFETIME + 10, 0);
        assertFalse(i.dead);
        assertNull(Item.placed(new RecordDef(4, "Item", "main", 0, 47, 5, 0, 250, 100)));
        assertNull(Item.placed(new RecordDef(5, "Item", "main", 0, 47, 34, 0, 250, 100)));
    }

    @Test
    void itemOffScreenIsDeleted() {
        Sim s = flat(40);
        Item i = spawn(s, new Item(320 + 80, 100, Item.SMALL_LIFE, null));
        s.step(0);
        assertTrue(i.dead);
    }

    @Test
    void bossGateDoesNotClearItems() {
        Sim s = flat(40);
        Item i = spawn(s, new Item(250, 100, Item.SMALL_LIFE, null));
        s.world.clearEnemies();
        assertFalse(i.dead);
    }

    @Test
    void turtloidPlacedLifeItemsAreMade() {
        StageRun run = StageRun.at(Stages.TURTLOID, 0);
        int made = 0;
        int skipped = 0;
        for (RecordDef r : run.world.level.records()) {
            if (!"Item".equals(r.name())) {
                continue;
            }
            Entity e = Stages.TURTLOID.factory().get().create(run.world, r);
            if (e instanceof Item) {
                made++;
            } else {
                assertNull(e);
                skipped++;
            }
        }
        assertEquals(7, made);
        assertEquals(1, skipped);
    }
}
