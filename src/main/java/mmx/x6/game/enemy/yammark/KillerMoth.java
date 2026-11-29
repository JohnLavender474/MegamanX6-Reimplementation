package mmx.x6.game.enemy.yammark;

import mmx.x6.anim.Animator;
import mmx.x6.game.DamageTables;
import mmx.x6.game.Entity;
import mmx.x6.game.World;
import mmx.x6.game.enemy.Enemy;
import mmx.x6.game.enemy.Projectile;
import mmx.x6.game.fx.Explosion;
import mmx.x6.level.RecordDef;
import mmx.x6.physics.Rect;

public final class KillerMoth extends Enemy {

    public enum Step { HOVER, SWOOP, CIRCLE, ENTER }

    private static final String SET = "killer-moth";
    private static final int[] ENTER_DELAYS = {0, 8, 16, 32, 48, 64, 80, 96};
    private static final int[][] ENTER_POINTS = {
            {-16, 30}, {-16, 90}, {-16, 150}, {-16, 210},
            {336, 30}, {336, 90}, {336, 150}, {336, 210},
            {40, -16}, {120, -16}, {200, -16}, {280, -16},
            {40, 256}, {120, 256}, {200, 256}, {280, 256}};
    private static final float ENTER_SPEED = 1.25f;
    private static final int[] FLAME_ANIMS = {-1, 1, 3, 5};
    private static final double TURN = Math.PI * 2 * 32 / 4096;

    private Step step = Step.HOVER;
    private int sub;
    private int timer;
    private int flameMode = 1;
    private float cx;
    private float cy;
    private double angle;
    private double turn;
    private int shots;
    private float homeX;
    private float homeY;

    public KillerMoth(World w, RecordDef r) {
        super(w, r, SET);
        hp = 8;
        contactDamage = 4;
        damageTable = DamageTables.Table.NORMAL;
        offMarginX = 80;
        offMarginY = 160;
        if (r.id() == 0) {
            facePlayer(w);
            startHover();
        } else {
            step = Step.ENTER;
            sub = 0;
            flameMode = 0;
            anim.play(0);
        }
        w.add(new Flame(w, this));
    }

    public Step step() {
        return step;
    }

    public int flameMode() {
        return flameMode;
    }

    private boolean hidden() {
        return step == Step.ENTER && sub < 2;
    }

    @Override
    protected void facePlayer(World w) {
        faceRight = x < w.player.x;
    }

    private void startHover() {
        step = Step.HOVER;
        anim.play(0);
        flameMode = 1;
        timer = 180;
        sub = 1;
    }

    @Override
    public void update(World w) {
        if (step != Step.ENTER) {
            facePlayer(w);
        }
        anim.tick();
        switch (step) {
            case HOVER -> {
                if (sub == 0) {
                    startHover();
                } else if (sub == 1) {
                    timer--;
                    if (timer <= 0 || Math.abs(w.player.x - x) < 48) {
                        anim.play(2);
                        flameMode = 2;
                        sub = 2;
                    }
                } else if (anim.entered(1)) {
                    step = Step.SWOOP;
                    anim.play(4);
                    flameMode = 3;
                }
            }
            case SWOOP -> {
                float tx = w.player.x;
                float ty = w.player.y - 48;
                if (Math.abs(tx - x) < 3 && Math.abs(ty - y) < 3) {
                    x = tx;
                    y = ty;
                    startCircle();
                    break;
                }
                double a = Math.atan2(ty - y, tx - x);
                x += (float) (Math.cos(a) * 2.5);
                y += (float) (Math.sin(a) * 1.25);
            }
            case CIRCLE -> {
                angle += turn;
                x = cx + (float) (Math.cos(angle) * 16);
                y = cy - (float) (Math.sin(angle) * 16);
                if (--timer <= 0) {
                    w.sfx.play(2, 5);
                    w.add(new Projectile(w, SET, 7, x, y, 0, 0.25f, 4, 6, 6).priority(4).margin(32));
                    timer = 20;
                    if (--shots <= 0) {
                        startHover();
                    }
                }
            }
            case ENTER -> enter(w);
        }
        checkOffScreen(w);
    }

    private void enter(World w) {
        // TODO: the delay and the start point use World.rng in place of GetRNG() & 7 and & 15 (docs/gaps.md, "Killer Moth")
        switch (sub) {
            case 0 -> {
                float camX = w.camera.x();
                float camY = w.camera.y();
                if (Math.abs(camX - (x - 160)) < 160 && Math.abs(camY - (y - 120)) < 120) {
                    timer = ENTER_DELAYS[w.rng.nextInt(ENTER_DELAYS.length)];
                    sub = 1;
                }
            }
            case 1 -> {
                if (--timer != -1) {
                    return;
                }
                homeX = x;
                homeY = y;
                flameMode = 3;
                anim.play(4);
                int[] p = ENTER_POINTS[w.rng.nextInt(ENTER_POINTS.length)];
                x = w.camera.x() + p[0];
                y = w.camera.y() + p[1];
                facePlayer(w);
                sub = 2;
            }
            default -> {
                double a = Math.atan2(homeY - y, homeX - x);
                x += (float) (Math.cos(a) * ENTER_SPEED);
                y += (float) (Math.sin(a) * ENTER_SPEED);
                if (Math.abs(homeX - x) < 3 && Math.abs(homeY - y) < 3) {
                    x = homeX;
                    y = homeY;
                    step = Step.HOVER;
                    sub = 0;
                }
            }
        }
    }

    private void startCircle() {
        step = Step.CIRCLE;
        cx = x;
        cy = y - 16;
        angle = Math.PI * 1.5;
        turn = faceRight ? TURN : -TURN;
        anim.play(6);
        flameMode = 1;
        timer = 20;
        shots = 8;
    }

    @Override
    protected void onDeath(World w) {
        w.add(new Explosion(w, x, y));
    }

    @Override
    public Rect hurtBox() {
        return hidden() ? null : new Rect(x - 8, y - 8, 16, 16);
    }

    @Override
    public Rect contactBox() {
        return hurtBox();
    }

    @Override
    public boolean visible() {
        return !hidden();
    }

    @Override
    public int drawPriority() {
        return 5;
    }

    private static final class Flame extends Entity {

        private final KillerMoth moth;
        private int mode = -1;

        Flame(World w, KillerMoth moth) {
            this.moth = moth;
            this.anim = new Animator(w.animSet(SET));
        }

        @Override
        public void update(World w) {
            if (moth.dead) {
                dead = true;
                return;
            }
            x = moth.x;
            y = moth.y;
            faceRight = moth.faceRight;
            if (moth.flameMode != mode) {
                mode = moth.flameMode;
                if (FLAME_ANIMS[mode] >= 0) {
                    anim.play(FLAME_ANIMS[mode]);
                }
            }
            anim.tick();
        }

        @Override
        public boolean visible() {
            return mode > 0;
        }

        @Override
        public boolean clearedByGate() {
            return true;
        }

        @Override
        public String spriteSet() {
            return SET;
        }

        @Override
        public int drawPriority() {
            return 6;
        }
    }
}
