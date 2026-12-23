package io.github.watdafawx.foxui.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.AbstractContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;

/**
 * Puts a tree of {@link Node}s on an ordinary screen: {@code addRenderableWidget(new LayoutView(screen, root))} in
 * {@code init()}. The root is given the whole screen. It lays out again by itself whenever the tree changes, and its hosted
 * widgets are its children, so keyboard focus works as on any screen.
 */
public class LayoutView extends AbstractContainerEventHandler implements Renderable, NarratableEntry {
    private final Screen screen;
    private final Node root;
    private @Nullable Node pressed;
    private BooleanSupplier quiet = () -> false;

    public LayoutView(Screen screen, Node root) {
        this.screen = screen;
        this.root = root;
        layout();
    }

    /** No tooltips while {@code quiet} says so, as with a popover open over the screen. */
    public LayoutView quietWhile(BooleanSupplier quiet) {
        this.quiet = quiet;
        return this;
    }

    public Node root() {
        return root;
    }

    /** Lays the tree out now if it changed since the last time. */
    public void layout() {
        if (!root.dirty())
            return;
        root.arrange(0, 0, screen.width, screen.height);
        // A widget taken out of the tree must not go on receiving keys
        GuiEventListener focused = getFocused();
        if (focused != null) {
            List<GuiEventListener> widgets = new ArrayList<>();
            collect(root, widgets);
            if (!widgets.contains(focused))
                setFocused(null);
        }
    }

    /** The nodes under the point, outermost first; for a screen that draws its own hover help. */
    public List<Node> nodesAt(double x, double y) {
        layout();
        return path(x, y);
    }

    /** A screen hands the wheel only to a child that says the mouse is over it. */
    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return root.contains(mouseX, mouseY);
    }

    @Override
    public List<? extends GuiEventListener> children() {
        layout();
        List<GuiEventListener> widgets = new ArrayList<>();
        collect(root, widgets);
        return widgets;
    }

    private static void collect(Node node, List<GuiEventListener> into) {
        if (node instanceof Widget<?> w)
            into.add(w.widget());
        node.children().forEach(c -> collect(c, into));
    }

    private static @Nullable ResizableBox edgeAt(Node node, double x, double y) {
        // The grab zone reaches outside the box, so this cannot go by what is under the point
        if (node instanceof ResizableBox box && box.edgesAt(x, y) != 0)
            return box;
        for (Node child : node.children()) {
            ResizableBox found = edgeAt(child, x, y);
            if (found != null)
                return found;
        }
        return null;
    }

    /** The nodes under the point, outermost first. */
    private List<Node> path(double x, double y) {
        List<Node> path = new ArrayList<>();
        find(root, x, y, path);
        return path;
    }

    private static boolean find(Node node, double x, double y, List<Node> path) {
        path.add(node);
        if (!node.clips(x, y)) {
            // Later children are drawn over earlier ones, so they are asked first
            List<Node> children = node.children();
            for (int i = children.size() - 1; i >= 0; i--) {
                if (find(children.get(i), x, y, path))
                    return true;
            }
        }
        if (node.contains(x, y))
            return true;
        path.remove(path.size() - 1);
        return false;
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        layout();
        List<Node> path = path(mouseX, mouseY);
        hover(root, path);
        layout(); // a hover handler may have changed the tree
        root.render(gg, mouseX, mouseY, partialTick);
        if (quiet.getAsBoolean())
            return;
        ResizableBox edge = edgeAt(root, mouseX, mouseY);
        if (edge != null) {
            // The edge takes the mouse, so nothing under it says anything
            if (edge.hint() != null && pressed == null)
                screen.setTooltipForNextRenderPass(Minecraft.getInstance().font.split(edge.hint(), 170));
            return;
        }
        for (int i = path.size() - 1; i >= 0; i--) {
            Node node = path.get(i);
            if (node.help() != null) {
                // Its z keeps it over whatever the screen draws after this
                TooltipDraw.draw(gg, Minecraft.getInstance().font, node.help(), mouseX, mouseY);
                break;
            }
            // A widget's own tooltip was queued while it drew
            if (node instanceof Widget<?> w && w.widget().getTooltip() != null)
                break;
            if (node.tooltip() != null) {
                screen.setTooltipForNextRenderPass(Minecraft.getInstance().font.split(node.tooltip(), node.tooltipWidth()));
                break;
            }
        }
    }

    private static void hover(Node node, List<Node> path) {
        node.setHovered(path.contains(node));
        node.children().forEach(c -> hover(c, path));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        layout();
        ResizableBox edge = edgeAt(root, mouseX, mouseY);
        if (edge != null && edge.pressEdge(mouseX, mouseY, button)) {
            if (button == 0) {
                pressed = edge;
                setDragging(true);
            }
            return true;
        }
        List<Node> path = path(mouseX, mouseY);
        for (Node node : path) {
            if (node instanceof Scroll scroll && scroll.pressBar(mouseX, mouseY, button)) {
                pressed = scroll;
                setDragging(true);
                return true;
            }
        }
        for (int i = path.size() - 1; i >= 0; i--) {
            Node node = path.get(i);
            GuiEventListener before = getFocused();
            if (node instanceof Widget<?> w && w.widget().mouseClicked(mouseX, mouseY, button)) {
                // A press that moved the focus itself (a button typing into a field) keeps it there
                if (getFocused() == before)
                    setFocused(w.widget());
                if (button == 0)
                    setDragging(true);
                return true;
            }
            if (node.mouseClicked(mouseX, mouseY, button)) {
                pressed = node;
                setDragging(true);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (pressed != null) {
            pressed.mouseDragged(mouseX, mouseY, button, dragX, dragY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (pressed != null) {
            pressed.mouseReleased(mouseX, mouseY, button);
            pressed = null;
            setDragging(false);
            return true;
        }
        setDragging(false);
        GuiEventListener focused = getFocused();
        return focused != null && focused.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        layout();
        List<Node> path = path(mouseX, mouseY);
        for (int i = path.size() - 1; i >= 0; i--) {
            Node node = path.get(i);
            if (node instanceof Widget<?> w && w.widget().mouseScrolled(mouseX, mouseY, scrollX, scrollY))
                return true;
            if (node.mouseScrolled(mouseX, mouseY, scrollX, scrollY))
                return true;
        }
        return false;
    }

    /** Tabbing onto a widget that is scrolled out of sight brings it into view. */
    @Override
    public void setFocused(@Nullable GuiEventListener focused) {
        super.setFocused(focused);
        if (focused != null && Minecraft.getInstance().getLastInputType().isKeyboard())
            reveal(root, focused);
    }

    private static @Nullable Node reveal(Node node, GuiEventListener target) {
        if (node instanceof Widget<?> w && w.widget() == target)
            return node;
        for (Node child : node.children()) {
            Node found = reveal(child, target);
            if (found != null) {
                if (node instanceof Scroll scroll)
                    scroll.reveal(found.y(), found.height());
                return found;
            }
        }
        return null;
    }

    @Override
    public NarrationPriority narrationPriority() {
        return NarrationPriority.NONE;
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
        if (getFocused() instanceof NarratableEntry entry)
            entry.updateNarration(output);
    }
}
