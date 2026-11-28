package mmx.x6.game.enemy;

import mmx.x6.game.Entity;
import mmx.x6.game.World;

public final class DropItem {

    public static final int HARD = 2;
    public static final int TABLES = 24;
    public static final int NO_DROP_WEAPON = 55;
    public static final int NONE = 0;

    static final int[] SLOT_KINDS = {NONE, Item.SMALL_LIFE, Item.LARGE_LIFE, Item.SMALL_WEAPON, Item.LARGE_WEAPON,
        Item.RARE};

    private static final int[][] WEIGHTS = new int[TABLES][];

    static {
        WEIGHTS[6] = new int[] {64, 160, 32, 0, 0, 0};
        WEIGHTS[7] = new int[] {192, 48, 16, 0, 0, 0};
        WEIGHTS[8] = new int[] {192, 32, 32, 0, 0, 0};
        WEIGHTS[9] = new int[] {192, 16, 48, 0, 0, 0};
        WEIGHTS[10] = new int[] {64, 32, 160, 0, 0, 0};
        WEIGHTS[11] = new int[] {160, 0, 0, 64, 32, 0};
        WEIGHTS[12] = new int[] {192, 0, 0, 48, 16, 0};
        WEIGHTS[13] = new int[] {128, 0, 0, 64, 64, 0};
        WEIGHTS[14] = new int[] {192, 0, 0, 16, 48, 0};
        WEIGHTS[15] = new int[] {128, 0, 0, 48, 80, 0};
        WEIGHTS[16] = new int[] {128, 56, 36, 24, 8, 4};
        WEIGHTS[17] = new int[] {192, 28, 10, 6, 16, 4};
        WEIGHTS[18] = new int[] {192, 30, 7, 16, 10, 1};
        WEIGHTS[19] = new int[] {128, 8, 52, 40, 24, 4};
        WEIGHTS[20] = new int[] {128, 40, 56, 24, 8, 0};
        WEIGHTS[21] = new int[] {192, 10, 32, 6, 16, 0};
        WEIGHTS[22] = new int[] {192, 16, 10, 32, 6, 0};
        WEIGHTS[23] = new int[] {128, 24, 40, 56, 8, 0};
    }

    private DropItem() {
    }

    public static int[] weights(int table) {
        return table >= 0 && table < TABLES && WEIGHTS[table] != null ? WEIGHTS[table].clone() : null;
    }

    public static int pick(int table, int roll) {
        int[] weights = table >= 0 && table < TABLES ? WEIGHTS[table] : null;
        if (weights == null) {
            return NONE;
        }
        // TODO: the slots are tested in the column order of the table (none first) with roll < running sum (docs/gaps.md, "Item drops")
        int sum = 0;
        for (int slot = 0; slot < weights.length; slot++) {
            sum += weights[slot];
            if (roll < sum) {
                return SLOT_KINDS[slot];
            }
        }
        return NONE;
    }

    public static Item drop(World w, Entity obj, int table) {
        return drop(w, obj.x, obj.y, table, World.DIFFICULTY);
    }

    public static Item drop(World w, float x, float y, int table, int difficulty) {
        if (difficulty >= HARD) {
            return null;
        }
        if (table < 0 || table >= TABLES || WEIGHTS[table] == null) {
            // TODO: tables 0-5 give one fixed item, but the docs do not say which slot; they drop nothing (docs/gaps.md, "Item drops")
            return null;
        }
        int kind = pick(table, w.rng.nextInt(256));
        if (kind == NONE) {
            return null;
        }
        Item item = new Item(x, y, kind, null);
        w.add(item);
        return item;
    }

    public static Item dropUnlessWeapon55(World w, Entity obj, int table, int weaponId) {
        return weaponId == NO_DROP_WEAPON ? null : drop(w, obj, table);
    }
}
