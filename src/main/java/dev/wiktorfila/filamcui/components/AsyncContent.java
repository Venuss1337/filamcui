package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Function;

/**
 * Shows the result of work done off the client thread: a spinner while it runs, then the content, or an error
 * callout if it failed.
 *
 * <pre>{@code
 * Ui.async(serverList.fetch(), servers -> list(servers, ServerRow::new))
 * }</pre>
 *
 * <h2>Threading</h2>
 * The future may complete on any thread. This element only reads its state once per frame, on the client thread,
 * and builds the content there, so the content builder never runs on a background thread. Never touch elements
 * from the future's callbacks yourself; return data and let this element build from it.
 */
public final class AsyncContent<T> extends Element<AsyncContent<T>> {
    private final CompletableFuture<T> future;
    private final Function<? super T, ? extends Element<?>> builder;
    private Element<?> shown;
    private boolean settled;

    public AsyncContent(CompletableFuture<T> future, Function<? super T, ? extends Element<?>> builder) {
        this.future = Objects.requireNonNull(future);
        this.builder = Objects.requireNonNull(builder);
        shown = new Spinner();
        addChild(shown);
        setWantsFrames(true);
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        if (settled || !future.isDone()) return;
        settled = true;
        Element<?> next;
        try {
            next = builder.apply(future.join());
        } catch (CompletionException | java.util.concurrent.CancellationException failure) {
            Throwable cause = failure.getCause() != null ? failure.getCause() : failure;
            String message = cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName();
            next = new Callout(Tone.DANGER, "Could not load", message);
        }
        removeChild(shown);
        shown = next;
        addChild(shown);
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return shown.measure(constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        // The spinner centres itself; content fills the space.
        Size size = shown.measure(new Constraints(0, width, 0, height));
        if (shown instanceof Spinner) shown.place(x + (width - size.width()) / 2, y + (height - size.height()) / 2, size.width(), size.height());
        else shown.place(x, y, width, height);
    }
}
