package mmx.x6.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import mmx.x6.AutoRun;
import mmx.x6.game.StepClock;
import mmx.x6.input.Buttons;
import mmx.x6.input.Controls;
import mmx.x6.save.SlotMenu;

public final class SaveScreen extends ScreenAdapter {

    private static final int W = 960;
    private static final int H = 720;

    private final Controls controls;
    private final Buttons buttons = new Buttons();
    private final SlotMenu menu;
    private final Runnable done;
    private final StepClock clock = new StepClock();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final OrthographicCamera cam = new OrthographicCamera();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final ShotClock shots = ShotClock.fromProperties();
    private int updates;
    private boolean finished;

    public SaveScreen(Controls controls, SlotMenu menu, Runnable done) {
        this.controls = controls;
        this.menu = menu;
        this.done = done;
        cam.setToOrtho(false, W, H);
        controls.poll();
        buttons.set(controls.held(Gdx.input::isKeyPressed));
    }

    @Override
    public void render(float delta) {
        if (!AutoRun.active() && Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            Gdx.app.exit();
            return;
        }
        controls.poll();
        int n = shots.active() ? 1 : clock.advance(delta);
        for (int i = 0; i < n && !finished; i++) {
            int pressed = 0;
            if (!AutoRun.active()) {
                buttons.set(controls.held(Gdx.input::isKeyPressed));
                pressed = buttons.pressed();
            }
            SlotMenu.Result r = menu.update(pressed);
            updates++;
            if (r == SlotMenu.Result.SAVED || r == SlotMenu.Result.SKIPPED) {
                finished = true;
                done.run();
            }
        }
        ScreenUtils.clear(0.02f, 0.03f, 0.08f, 1);
        batch.setProjectionMatrix(cam.combined);
        batch.begin();
        SlotMenuText.draw(batch, font, menu, W, H);
        batch.end();
        Shots.saveWindow(shots, updates);
        AutoRun.drawBorder(shapes, cam);
    }

    @Override
    public void dispose() {
        batch.dispose();
        font.dispose();
        shapes.dispose();
    }
}
