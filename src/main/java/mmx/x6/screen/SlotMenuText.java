package mmx.x6.screen;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.List;
import mmx.x6.save.SlotMenu;

final class SlotMenuText {

    private static final float ROW_STEP = 70;
    private static final float ROW_LEFT = 120;

    private SlotMenuText() {
    }

    static void draw(SpriteBatch batch, BitmapFont font, SlotMenu m, int w, int h) {
        font.getData().setScale(3);
        font.setColor(0.6f, 0.85f, 1f, 1);
        centred(batch, font, m.title(), w, h - 50);
        font.getData().setScale(2);
        List<String> rows = m.rows();
        float top = h - 220;
        for (int i = 0; i < rows.size(); i++) {
            boolean on = i == m.row();
            font.setColor(on ? 1f : 0.7f, on ? 1f : 0.7f, on ? 0.4f : 0.7f, 1);
            float y = top - i * ROW_STEP - (i == rows.size() - 1 ? ROW_STEP / 2 : 0);
            font.draw(batch, (on ? "> " : "   ") + rows.get(i), ROW_LEFT, y);
        }
        if (m.message() != null) {
            font.setColor(1, 0.4f, 0.4f, 1);
            centred(batch, font, m.message(), w, 50);
        }
        font.getData().setScale(3);
        font.setColor(1, 1, 1, 1);
    }

    private static void centred(SpriteBatch batch, BitmapFont font, String text, int w, float y) {
        GlyphLayout layout = new GlyphLayout(font, text);
        font.draw(batch, layout, (w - layout.width) / 2, y);
    }
}
