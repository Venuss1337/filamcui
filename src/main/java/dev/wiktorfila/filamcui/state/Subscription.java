package dev.wiktorfila.filamcui.state;

/**
 * A registered listener. Closing it removes the listener. Closing twice does nothing.
 *
 * <p>Elements close their subscriptions automatically when they are removed from an interface, so subscriptions
 * made through {@code Element.subscribe} never outlive the screen. Subscriptions you make yourself are yours to
 * close.
 */
@FunctionalInterface
public interface Subscription extends AutoCloseable {
    Subscription NONE = () -> {};

    @Override
    void close();
}
