package dev.wiktorfila.filamcui.internal;

/** One reusable resource. Replacement commits only after successful creation. */
final class SizedResource<T extends AutoCloseable> implements AutoCloseable {
    private T resource;
    private int width;
    private int height;

    T get(int width, int height, Factory<T> factory) {
        if (resource != null && this.width == width && this.height == height) return resource;
        T next = factory.create(width, height);
        try {
            close();
        } catch (RuntimeException | Error failure) {
            try {
                release(next);
            } catch (RuntimeException | Error cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
        resource = next;
        this.width = width;
        this.height = height;
        return resource;
    }

    long pixels() {
        return resource == null ? 0 : (long) width * height;
    }

    @Override
    public void close() {
        if (resource != null) {
            T previous = resource;
            resource = null;
            release(previous);
        }
    }

    private static void release(AutoCloseable resource) {
        try {
            resource.close();
        } catch (RuntimeException failure) {
            throw failure;
        } catch (Exception failure) {
            throw new IllegalStateException("Resource disposal failed", failure);
        }
    }

    interface Factory<T> {
        T create(int width, int height);
    }
}
