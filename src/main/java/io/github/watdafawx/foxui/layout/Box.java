package io.github.watdafawx.foxui.layout;

import java.util.ArrayList;
import java.util.List;

/** Children in a row, a column, or a row that wraps onto further lines. */
public class Box extends Node {
    public enum Flow { ROW, COLUMN, WRAP }

    public enum Align { START, CENTER, END }

    private final Flow flow;
    private final List<Node> children = new ArrayList<>();
    private int gap;
    private Align alignX = Align.START;
    private Align alignY = Align.START;

    public Box(Flow flow, Size horizontal, Size vertical) {
        super(horizontal, vertical);
        this.flow = flow;
    }

    public static Box row(Size horizontal, Size vertical) {
        return new Box(Flow.ROW, horizontal, vertical);
    }

    public static Box column(Size horizontal, Size vertical) {
        return new Box(Flow.COLUMN, horizontal, vertical);
    }

    public static Box wrap(Size horizontal, Size vertical) {
        return new Box(Flow.WRAP, horizontal, vertical);
    }

    public Box child(Node child) {
        child.parent = this;
        children.add(child);
        invalidate();
        return this;
    }

    public Box remove(Node child) {
        if (children.remove(child)) {
            child.parent = null;
            invalidate();
        }
        return this;
    }

    public Box clear() {
        children.forEach(c -> c.parent = null);
        children.clear();
        invalidate();
        return this;
    }

    public Box gap(int gap) {
        this.gap = gap;
        invalidate();
        return this;
    }

    /** Where the children sit when they do not use all the room. */
    public Box align(Align horizontal, Align vertical) {
        this.alignX = horizontal;
        this.alignY = vertical;
        invalidate();
        return this;
    }

    @Override
    public List<Node> children() {
        return children;
    }

    private static int offset(Align align, int free) {
        return switch (align) {
            case START -> 0;
            case CENTER -> free / 2;
            case END -> free;
        };
    }

    /** Sizes of every child, in order, as {width, height}. */
    private int[][] measure(int width, int height) {
        boolean row = flow == Flow.ROW;
        int n = children.size();
        int[][] sizes = new int[n][2];
        int used = gap * Math.max(0, n - 1), weights = 0;
        for (int i = 0; i < n; i++) {
            Node c = children.get(i);
            Insets m = c.margins;
            Size main = row ? c.horizontal : c.vertical;
            if (flow != Flow.WRAP && main.kind() == Size.Kind.EXPAND) {
                weights += main.value();
                used += row ? m.width() : m.height();
                continue;
            }
            sizes[i][0] = c.measureWidth(Math.max(0, width - m.width()));
            sizes[i][1] = c.measureHeight(sizes[i][0], Math.max(0, height - m.height()));
            used += row ? sizes[i][0] + m.width() : sizes[i][1] + m.height();
        }
        if (weights == 0)
            return sizes;
        int free = Math.max(0, (row ? width : height) - used);
        for (int i = 0; i < n; i++) {
            Node c = children.get(i);
            Size main = row ? c.horizontal : c.vertical;
            if (main.kind() != Size.Kind.EXPAND)
                continue;
            // Each takes its part of what is left, so rounding never leaves a pixel over
            int share = free * main.value() / weights;
            free -= share;
            weights -= main.value();
            Insets m = c.margins;
            if (row) {
                sizes[i][0] = share;
                sizes[i][1] = c.vertical.kind() == Size.Kind.FIXED ? c.vertical.value()
                        : c.measureHeight(share, Math.max(0, height - m.height()));
            } else {
                sizes[i][0] = c.measureWidth(Math.max(0, width - m.width()));
                sizes[i][1] = share;
            }
        }
        return sizes;
    }

    @Override
    protected int contentWidth(int available) {
        int total = 0, widest = 0;
        for (Node c : children) {
            // An expanding child has no natural width along a row: it only takes what is left
            boolean expands = flow == Flow.ROW && c.horizontal.kind() == Size.Kind.EXPAND;
            int w = expands ? c.margins.width() : c.measureWidth(Math.max(0, available - c.margins.width())) + c.margins.width();
            total += w;
            widest = Math.max(widest, w);
        }
        if (flow == Flow.COLUMN)
            return widest;
        total += gap * Math.max(0, children.size() - 1);
        return flow == Flow.WRAP ? Math.min(total, available) : total;
    }

    @Override
    protected int contentHeight(int width, int available) {
        if (flow == Flow.WRAP)
            return wrap(0, 0, width, available, false);
        int total = 0, tallest = 0;
        for (Node c : children) {
            Insets m = c.margins;
            boolean expands = c.vertical.kind() == Size.Kind.EXPAND;
            int w = c.measureWidth(Math.max(0, width - m.width()));
            int h = (expands ? 0 : c.measureHeight(w, Math.max(0, available - m.height()))) + m.height();
            total += h;
            tallest = Math.max(tallest, h);
        }
        return flow == Flow.ROW ? tallest : total + gap * Math.max(0, children.size() - 1);
    }

    @Override
    protected void arrangeContent(int x, int y, int width, int height) {
        if (flow == Flow.WRAP) {
            wrap(x, y, width, height, true);
            return;
        }
        boolean row = flow == Flow.ROW;
        int[][] sizes = measure(width, height);
        int used = gap * Math.max(0, children.size() - 1);
        for (int i = 0; i < sizes.length; i++) {
            Insets m = children.get(i).margins;
            used += row ? sizes[i][0] + m.width() : sizes[i][1] + m.height();
        }
        int at = (row ? x : y) + offset(row ? alignX : alignY, (row ? width : height) - used);
        for (int i = 0; i < sizes.length; i++) {
            Node c = children.get(i);
            Insets m = c.margins;
            int w = sizes[i][0], h = sizes[i][1];
            if (row) {
                c.arrange(at + m.left(), y + m.top() + offset(alignY, height - h - m.height()), w, h);
                at += w + m.width() + gap;
            } else {
                c.arrange(x + m.left() + offset(alignX, width - w - m.width()), at + m.top(), w, h);
                at += h + m.height() + gap;
            }
        }
    }

    /** Lays the children out line by line and returns the height used; places them only when {@code place}. */
    private int wrap(int x, int y, int width, int height, boolean place) {
        int top = y, i = 0;
        int[][] sizes = measure(width, height);
        while (i < sizes.length) {
            int end = i, lineW = 0, lineH = 0;
            while (end < sizes.length) {
                Insets m = children.get(end).margins;
                int w = sizes[end][0] + m.width() + (end > i ? gap : 0);
                if (end > i && lineW + w > width)
                    break;
                lineW += w;
                lineH = Math.max(lineH, sizes[end][1] + m.height());
                end++;
            }
            int at = x + offset(alignX, width - lineW);
            for (; i < end; i++) {
                Node c = children.get(i);
                Insets m = c.margins;
                if (place)
                    c.arrange(at + m.left(), top + m.top() + offset(alignY, lineH - sizes[i][1] - m.height()), sizes[i][0], sizes[i][1]);
                at += sizes[i][0] + m.width() + gap;
            }
            top += lineH + (i < sizes.length ? gap : 0);
        }
        return top - y;
    }
}
