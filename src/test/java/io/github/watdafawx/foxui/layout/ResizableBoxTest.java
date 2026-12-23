package io.github.watdafawx.foxui.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import net.minecraft.client.gui.screens.Screen;

class ResizableBoxTest {
    private static final class Saved implements ResizableBox.Memory {
        int w, h;

        @Override
        public int width() {
            return w;
        }

        @Override
        public int height() {
            return h;
        }

        @Override
        public void save(int width, int height) {
            w = width;
            h = height;
        }
    }

    private final Screen screen = mock(Screen.class);
    private final Saved saved = new Saved();
    private final List<String> fills = new ArrayList<>();
    private ResizableBox box;
    private LayoutView view;

    /** A 200x100 box (at least 100x60) centred on a 400x300 screen: 100..300 by 100..200. */
    @BeforeEach
    void build() {
        screen.width = 400;
        screen.height = 300;
        open();
    }

    private void open() {
        fills.clear();
        box = new ResizableBox(null, saved, 200, 100, 100, 60);
        box.padding(Insets.of(5));
        box.content((b, w, h) -> fills.add(w + "x" + h));
        Box root = Box.column(Size.fill(), Size.fill()).align(Box.Align.CENTER, Box.Align.CENTER);
        view = new LayoutView(screen, root.child(box));
    }

    private void drag(double x, double y, double toX, double toY) {
        assertTrue(view.mouseClicked(x, y, 0));
        view.mouseDragged(toX, toY, 0, toX - x, toY - y);
        view.layout();
        view.mouseReleased(toX, toY, 0);
    }

    @Test
    void draggingAnEdgeChangesOnlyThatAxisByTwiceTheDistance() {
        drag(301, 150, 321, 180);
        assertEquals(240, box.width());
        assertEquals(100, box.height());
        assertEquals(80, box.x());
        assertEquals(240, saved.w);
        assertEquals(0, saved.h);
        assertEquals(List.of("190x90", "230x90"), fills);
    }

    @Test
    void theCornerChangesBothAndTheSizeSurvivesReopening() {
        drag(298, 198, 278, 188);
        open();
        assertEquals(160, box.width());
        assertEquals(80, box.height());
    }

    @Test
    void itStopsAtItsMinimumAndAtTheScreen() {
        drag(100, 150, 290, 150);
        assertEquals(100, box.width());
        drag(150, 150, -900, 150);
        assertEquals(384, box.width());
        assertEquals(ResizableBox.MAX, saved.w);
    }

    @Test
    void aRightClickOnAnEdgeGoesBackToTheDefault() {
        saved.w = 300;
        saved.h = 200;
        open();
        assertTrue(view.mouseClicked(350, 150, 1));
        view.layout();
        assertEquals(200, box.width());
        assertEquals(200, box.height());
        assertEquals(0, saved.w);
    }
}
