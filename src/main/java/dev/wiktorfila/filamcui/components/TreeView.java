package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A hierarchy with expandable branches, such as mods and their nested modules, or folders.
 *
 * <pre>{@code
 * Ui.tree(rootFolders, Folder::children, folder -> text(folder.name())).selectable().onChange(this::open)
 * }</pre>
 *
 * <p>The visible nodes are flattened into a virtualized {@link ListView}, so deep and wide trees stay cheap. Click
 * the arrow, or press Right and Left while a row is selected, to expand and collapse. Expansion is remembered per
 * node, by {@link Object#equals}.
 */
public final class TreeView<T> extends Container<TreeView<T>> {
    private record Node<T>(T value, int depth, boolean branch) {}

    private final List<T> roots;
    private final Function<? super T, ? extends List<T>> children;
    private final Function<? super T, ? extends Element<?>> labels;
    private final Set<T> expanded = new HashSet<>();
    private final ListView<Node<T>> list;
    private Consumer<? super T> selectionListener;

    public TreeView(List<T> roots, Function<? super T, ? extends List<T>> children, Function<? super T, ? extends Element<?>> labels) {
        this.roots = List.copyOf(roots);
        this.children = Objects.requireNonNull(children);
        this.labels = Objects.requireNonNull(labels);
        list = new ListView<>(List.of(), node -> new TreeRow(node));
        list.key(node -> node.value());
        list.onChange(node -> {
            if (selectionListener != null) selectionListener.accept(node == null ? null : node.value());
        });
        list.onKeyPress(this::handleKey);
        list.grow(1);
        addChild(list);
        refresh();
    }

    public TreeView<T> selectable() {
        list.selectable();
        return this;
    }

    public TreeView<T> onChange(Consumer<? super T> listener) {
        selectionListener = listener;
        return this;
    }

    public TreeView<T> expand(T node) {
        expanded.add(node);
        refresh();
        return this;
    }

    public TreeView<T> collapse(T node) {
        expanded.remove(node);
        refresh();
        return this;
    }

    /** The selected node, or null. */
    public T selected() {
        Node<T> node = list.value();
        return node == null ? null : node.value();
    }

    private void toggle(T node) {
        if (!expanded.remove(node)) expanded.add(node);
        refresh();
    }

    /** Rebuilds the flat list of visible nodes: roots, and the children of expanded nodes, depth first. */
    private void refresh() {
        List<Node<T>> flat = new ArrayList<>();
        for (T root : roots) flatten(root, 0, flat);
        list.items(flat);
    }

    private void flatten(T value, int depth, List<Node<T>> out) {
        List<T> kids = children.apply(value);
        boolean branch = kids != null && !kids.isEmpty();
        out.add(new Node<>(value, depth, branch));
        if (branch && expanded.contains(value)) {
            for (T child : kids) flatten(child, depth + 1, out);
        }
    }

    private boolean handleKey(KeyPress key) {
        Node<T> node = list.value();
        if (node == null || !node.branch()) return false;
        if (key.isRight() && !expanded.contains(node.value())) {
            toggle(node.value());
            return true;
        }
        if (key.isLeft() && expanded.contains(node.value())) {
            toggle(node.value());
            return true;
        }
        return false;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return list.measure(constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        list.place(x, y, width, height);
    }

    /** One visible node: indentation, an expand arrow for branches, and the label. */
    private final class TreeRow extends Element<TreeRow> {
        private static final float INDENT = 9;
        private final Node<T> node;
        private final FlexLayout row = new FlexLayout(Axis.HORIZONTAL);
        private final Arrow arrow;

        TreeRow(Node<T> node) {
            this.node = node;
            row.setAlignItems(Align.CENTER);
            row.setGap(3);
            arrow = new Arrow();
            addChild(arrow);
            addChild(labels.apply(node.value()));
            padding(0, 0, 0, node.depth() * INDENT);
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            return row.measure(children(), constraints);
        }

        @Override
        protected void arrangeContent(float x, float y, float width, float height) {
            row.arrange(children(), x, y, width, height);
        }

        /** The expand arrow. It rotates from right to down as the branch opens. */
        private final class Arrow extends Element<Arrow> {
            private final AnimatedFloat turn = new AnimatedFloat(expanded.contains(node.value()) ? 1 : 0, MotionSpec.INSTANT);

            @Override
            protected Size measureContent(Constraints constraints) {
                return constraints.clamp(7, 7);
            }

            @Override
            protected boolean onPointerDown(PointerEvent event) {
                if (!event.isPrimary() || !node.branch()) return false;
                toggle(node.value());
                return true;
            }

            @Override
            protected void paint(PaintContext context) {
                if (!node.branch()) return;
                turn.setSpec(context.theme().motion().quick());
                turn.animateTo(expanded.contains(node.value()) ? 1 : 0, context);
                float t = turn.value(context);
                // Interpolating between the right and down chevrons by fading is simpler than rotating a path and
                // reads the same at icon size.
                int color = context.theme().colors().textTertiary();
                try (var right = context.fade(1 - t)) {
                    context.icon(Icons.CHEVRON_RIGHT, context.x(), context.y(), context.width(), color);
                }
                try (var down = context.fade(t)) {
                    context.icon(Icons.CHEVRON_DOWN, context.x(), context.y(), context.width(), color);
                }
            }
        }
    }
}
