package io.github.watdafawx.foxui.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import net.minecraft.client.gui.screens.Screen;

class LayoutViewTest {
    private final List<Integer> clicked = new ArrayList<>();
    private Scroll scroll;
    private LayoutView view;

    /** Ten 20 px rows in a 50 px high scroll at the top left of a 200x100 screen. */
    @BeforeEach
    void build() {
        Screen screen = mock(Screen.class);
        screen.width = 200;
        screen.height = 100;
        Box list = Box.column(Size.fill(), Size.content());
        for (int i = 0; i < 10; i++) {
            int row = i;
            list.child(new Node(Size.fill(), Size.fixed(20)).onClick((x, y, button) -> button == 0 && clicked.add(row)));
        }
        scroll = new Scroll(null, Size.fixed(100), Size.fixed(50), list);
        view = new LayoutView(screen, Box.column(Size.fill(), Size.fill()).child(scroll));
    }

    private void press(double x, double y) {
        view.mouseClicked(x, y, 0);
        view.mouseReleased(x, y, 0);
    }

    @Test
    void aPressReachesTheRowUnderItAlsoAfterScrolling() {
        press(10, 25);
        assertTrue(view.mouseScrolled(10, 25, 0, -2));
        assertEquals(30, scroll.offset());
        press(10, 25);
        assertEquals(List.of(1, 2), clicked);
    }

    @Test
    void rowsOutsideTheScrollCannotBePressed() {
        assertFalse(view.mouseClicked(10, 60, 0));
        assertTrue(clicked.isEmpty());
    }

    @Test
    void draggingTheBarScrollsAndPressesNoRow() {
        assertTrue(view.mouseClicked(96, 2, 0));
        view.mouseDragged(96, 500, 0, 0, 498);
        view.mouseReleased(96, 500, 0);
        assertEquals(150, scroll.offset());
        assertTrue(clicked.isEmpty());
    }

    @Test
    void theScreenFindsTheViewUnderTheMouse() {
        assertTrue(view.isMouseOver(10, 25));
        assertFalse(view.isMouseOver(10, 500));
    }

    @Test
    void aScrollPositionSetBeforeTheFirstLayoutIsKept() {
        Box list = Box.column(Size.fill(), Size.content()).child(new Node(Size.fill(), Size.fixed(200)));
        Scroll fresh = new Scroll(null, Size.fixed(100), Size.fixed(50), list);
        fresh.scrollTo(40);
        fresh.arrange(0, 0, 100, 50);
        assertEquals(40, fresh.offset());
    }

    @Test
    void theWheelOverNothingScrollableIsNotUsed() {
        assertFalse(view.mouseScrolled(150, 80, 0, -1));
    }
}
