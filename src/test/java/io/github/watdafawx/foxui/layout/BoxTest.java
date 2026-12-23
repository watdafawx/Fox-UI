package io.github.watdafawx.foxui.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BoxTest {
    private static void assertRect(Node n, int x, int y, int w, int h) {
        assertEquals(x + "," + y + " " + w + "x" + h, n.x() + "," + n.y() + " " + n.width() + "x" + n.height());
    }

    private static Node fixed(int w, int h) {
        return new Node(Size.fixed(w), Size.fixed(h));
    }

    @Test
    void expandTakesWhatSiblingsLeave() {
        Node head = fixed(50, 10), body = new Node(Size.fill(), Size.expand()), foot = fixed(20, 18);
        Box box = Box.column(Size.fixed(100), Size.fixed(100)).gap(4).child(head).child(body).child(foot);
        box.padding(Insets.of(5));
        box.arrange(0, 0, 100, 100);
        assertRect(head, 5, 5, 50, 10);
        assertRect(body, 5, 19, 90, 54);
        assertRect(foot, 5, 77, 20, 18);
    }

    @Test
    void expandShareLosesNoPixel() {
        Node a = new Node(Size.expand(), Size.fixed(1)), b = new Node(Size.expand(), Size.fixed(1)),
                c = new Node(Size.expand(), Size.fixed(1));
        Box.row(Size.fixed(100), Size.fixed(1)).child(a).child(b).child(c).arrange(0, 0, 100, 1);
        assertEquals(100, a.width() + b.width() + c.width());
    }

    @Test
    void contentWrapsChildrenWithPaddingGapsAndMargins() {
        Box inner = Box.row(Size.content(), Size.content()).gap(3).child(fixed(10, 8))
                .child(fixed(20, 12).margins(Insets.left(2)));
        inner.padding(Insets.of(1));
        Box outer = Box.column(Size.fixed(200), Size.fixed(200)).child(inner);
        outer.align(Box.Align.CENTER, Box.Align.END).arrange(0, 0, 200, 200);
        assertRect(inner, 81, 186, 37, 14);
    }

    @Test
    void wrapStartsANewLineWhenFull() {
        Node a = fixed(40, 10), b = fixed(40, 12), c = fixed(40, 10);
        Box wrap = Box.wrap(Size.fixed(90), Size.content()).gap(2).child(a).child(b).child(c);
        Box outer = Box.column(Size.fixed(90), Size.fixed(100)).child(wrap);
        outer.arrange(0, 0, 90, 100);
        assertRect(wrap, 0, 0, 90, 24);
        assertRect(b, 42, 0, 40, 12);
        assertRect(c, 0, 14, 40, 10);
    }

    @Test
    void scrollClampsAndKeepsItsPlaceThroughARefill() {
        Box list = Box.column(Size.fill(), Size.content());
        for (int i = 0; i < 10; i++) list.child(fixed(10, 20));
        Scroll scroll = new Scroll(null, Size.fixed(100), Size.fixed(50), list);
        scroll.arrange(0, 0, 100, 50);
        assertEquals(150, scroll.maxOffset());
        scroll.scrollTo(999);
        assertEquals(150, scroll.offset());
        list.clear();
        for (int i = 0; i < 10; i++) list.child(fixed(10, 20));
        scroll.arrange(0, 0, 100, 50);
        assertEquals(150, scroll.offset());
        assertEquals(-150, list.y());
    }
}
