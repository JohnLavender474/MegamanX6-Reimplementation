package mmx.x6.game.enemy;

import java.util.List;
import mmx.x6.game.Entity;
import mmx.x6.game.Progress;
import mmx.x6.game.ShapeFx;
import mmx.x6.game.World;
import mmx.x6.game.player.PlayerConst;
import mmx.x6.level.RecordDef;
import mmx.x6.physics.Body;
import mmx.x6.physics.Rect;
import mmx.x6.physics.TerrainMover;

public final class Item extends Entity {

    public enum State { FALL, HEAL }

    public static final int SMALL_LIFE = 0x20;
    public static final int LARGE_LIFE = 0x21;
    public static final int SMALL_WEAPON = 0x23;
    public static final int LARGE_WEAPON = 0x24;
    public static final int RARE = 0x26;

    // TODO: the heal amounts of the life energy items are not in the docs; 2 and 8 HP are used (docs/gaps.md, "Item drops")
    public static final int SMALL_HEAL = 2;
    public static final int LARGE_HEAL = 8;
    // TODO: the heal rate and sound are copied from the Rescue Reploid heal (1 HP every 4 updates, sound 0/13) (docs/gaps.md, "Item drops")
    public static final int HEAL_EVERY = 4;
    // TODO: the fall values and the terrain box of the item are not read; gravity 0.25, fall max 6, a 12 x 12 px box (docs/gaps.md, "Item drops")
    public static final float GRAVITY = 0.25f;
    public static final float FALL_MAX = 6;
    public static final float HALF = 6;
    // TODO: the life time of a dropped item is not read; 300 updates, blinking in the last 90 (docs/gaps.md, "Item drops")
    public static final int LIFETIME = 300;
    public static final int BLINK = 90;
    public static final float OFF_MARGIN = 64;

    private final int kind;
    private final boolean dropped;
    private final Body body;
    private State state = State.FALL;
    private float vy;
    private int age;
    private int timer;
    private int healLeft;

    public Item(float x, float y, int kind, RecordDef r) {
        this.record = r;
        this.x = x;
        this.y = y;
        this.prevX = x;
        this.prevY = y;
        this.kind = kind;
        this.dropped = r == null;
        this.body = new Body(x, y, 0, 0, HALF, HALF);
    }

    public static boolean known(int kind) {
        return kind == SMALL_LIFE || kind == LARGE_LIFE || kind == SMALL_WEAPON || kind == LARGE_WEAPON
                || kind == RARE;
    }

    public static Item placed(RecordDef r) {
        // TODO: placed items with other ids (heart tanks, sub tanks and others) are not made (docs/gaps.md, "Item drops")
        return known(r.id()) ? new Item(r.x(), r.y(), r.id(), r) : null;
    }

    public int kind() {
        return kind;
    }

    public State state() {
        return state;
    }

    public int age() {
        return age;
    }

    @Override
    public void update(World w) {
        if (state == State.HEAL) {
            heal(w);
            return;
        }
        if (dropped && ++age >= LIFETIME) {
            dead = true;
            return;
        }
        if (w.offScreen(x, y, OFF_MARGIN, OFF_MARGIN)) {
            dead = true;
            w.spawner.released(record);
            return;
        }
        vy = Math.min(vy + GRAVITY, FALL_MAX);
        body.x = x;
        body.y = y;
        int f = w.mover.move(body, 0, vy, false, w.solids());
        if ((f & TerrainMover.FLOOR) != 0) {
            vy = 0;
        }
        x = body.x;
        y = body.y;
        if (touchesPlayer(w)) {
            collect(w);
        }
    }

    private boolean touchesPlayer(World w) {
        return !w.player.dying() && w.player.body().hasBox && body.box().overlaps(w.player.body().box());
    }

    private void collect(World w) {
        dead = true;
        w.spawner.kept(record);
        switch (kind) {
            case SMALL_LIFE, LARGE_LIFE -> startHeal(w, kind == SMALL_LIFE ? SMALL_HEAL : LARGE_HEAL);
            case RARE -> {
                // TODO: kind 0x26 is taken as an extra life, as the docs guess (docs/gaps.md, "Item drops")
                if (w.progress.lives < Progress.MAX_LIVES) {
                    w.progress.lives++;
                    w.sfx.play(0, 21);
                }
            }
            default -> {
                // TODO: X has no weapon gauges yet, so the weapon energy items do nothing (docs/gaps.md, "Item drops")
            }
        }
    }

    private void startHeal(World w, int amount) {
        if (w.player.hp >= PlayerConst.MAX_HP || w.pauseOwner != null) {
            return;
        }
        dead = false;
        healLeft = amount;
        timer = 0;
        state = State.HEAL;
        w.pauseOwner = this;
        w.lockCount++;
    }

    private void heal(World w) {
        if (++timer % HEAL_EVERY != 0) {
            return;
        }
        w.player.hp++;
        w.sfx.play(0, 13);
        healLeft--;
        if (healLeft <= 0 || w.player.hp >= PlayerConst.MAX_HP) {
            w.player.hp = Math.min(w.player.hp, PlayerConst.MAX_HP);
            w.pauseOwner = null;
            w.lockCount = Math.max(0, w.lockCount - 1);
            dead = true;
        }
    }

    @Override
    public boolean visible() {
        if (state == State.HEAL) {
            return false;
        }
        return !dropped || age < LIFETIME - BLINK || (age & 2) == 0;
    }

    @Override
    public boolean clearedByGate() {
        return false;
    }

    public Rect box() {
        return body.box();
    }

    @Override
    public List<ShapeFx> shapes() {
        if (!visible()) {
            return List.of();
        }
        // TODO: the item sprites are not exported; the items are drawn as circles (docs/gaps.md, "Drawn with shapes (no exported art)")
        return switch (kind) {
            case SMALL_LIFE -> List.of(new ShapeFx(x, y, 4, 1f, 0.35f, 0.3f, 1f), new ShapeFx(x, y, 2, 1f, 1f, 1f, 1f));
            case LARGE_LIFE -> List.of(new ShapeFx(x, y, 7, 1f, 0.35f, 0.3f, 1f), new ShapeFx(x, y, 3, 1f, 1f, 1f, 1f));
            case SMALL_WEAPON -> List.of(new ShapeFx(x, y, 4, 0.3f, 0.6f, 1f, 1f), new ShapeFx(x, y, 2, 1f, 1f, 1f, 1f));
            case LARGE_WEAPON -> List.of(new ShapeFx(x, y, 7, 0.3f, 0.6f, 1f, 1f), new ShapeFx(x, y, 3, 1f, 1f, 1f, 1f));
            default -> List.of(new ShapeFx(x, y, 6, 0.3f, 1f, 0.4f, 1f), new ShapeFx(x, y, 3, 1f, 1f, 1f, 1f));
        };
    }
}
