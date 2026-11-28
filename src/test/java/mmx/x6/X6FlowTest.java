package mmx.x6;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mmx.x6.frontend.Phase;
import mmx.x6.stage.Stages;
import org.junit.jupiter.api.Test;

class X6FlowTest {

    @Test
    void bootStartsAtTheReadyScreen() {
        GameFlow f = new GameFlow(null, null);
        assertEquals(GameFlow.Screen.FRONT_END, f.first());
        assertEquals(Phase.READY, f.frontStart());
    }

    @Test
    void frontPropertyCanStillStartAtTheLogo() {
        assertEquals(Phase.LOGO, new GameFlow(null, "logo").frontStart());
    }

    @Test
    void frontPropertyPicksTheStartPhase() {
        assertEquals(Phase.MENU, new GameFlow(null, "menu").frontStart());
        assertEquals(GameFlow.Screen.SELECT, new GameFlow(null, "select").first());
    }

    @Test
    void stageKeyStillSkips() {
        assertEquals(GameFlow.Screen.STAGE, new GameFlow("yammark", null).first());
    }

    @Test
    void levelPathStartsStage() {
        assertEquals(GameFlow.Screen.STAGE, new GameFlow(null, null, "/x.tmx").first());
    }

    @Test
    void stageClearOffersTheSaveThenTheSelect() {
        GameFlow f = new GameFlow(null, null);
        assertEquals(GameFlow.Screen.SAVE, f.afterStageClear(Stages.INTRO));
        assertEquals(GameFlow.Screen.SAVE, f.afterStageClear(Stages.YAMMARK));
        assertEquals(GameFlow.Screen.SELECT, f.afterSave());
    }

    @Test
    void continueOpensTheSelect() {
        assertEquals(GameFlow.Screen.SELECT, new GameFlow(null, null).afterContinue());
    }

    @Test
    void frontPropertyCanStartAtTheSaveOrTheLoadScreen() {
        assertEquals(GameFlow.Screen.SAVE, new GameFlow(null, "save").first());
        GameFlow f = new GameFlow(null, "continue");
        assertEquals(GameFlow.Screen.FRONT_END, f.first());
        assertEquals(Phase.CONTINUE, f.frontStart());
    }

    @Test
    void introEscapeReturnsToTheTitle() {
        GameFlow f = new GameFlow(null, null);
        assertEquals(GameFlow.Screen.FRONT_END, f.afterStageEscape(Stages.INTRO));
        assertEquals(Phase.TITLE, f.frontStart());
    }

    @Test
    void bossStageEscapeReturnsToSelect() {
        assertEquals(GameFlow.Screen.SELECT, new GameFlow(null, null).afterStageEscape(Stages.YAMMARK));
    }

    @Test
    void selectListHasNoIntro() {
        assertFalse(Stages.BOSSES.contains(Stages.INTRO));
        assertEquals(Stages.ALL.size() - 1, Stages.BOSSES.size());
    }

    @Test
    void missingDataFallsBackToSelect() {
        assertTrue(new GameFlow(null, null).fallback(false));
        assertFalse(new GameFlow(null, null).fallback(true));
    }
}
