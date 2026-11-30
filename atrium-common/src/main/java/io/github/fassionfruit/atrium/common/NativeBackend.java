package io.github.fassionfruit.atrium.common;

public interface NativeBackend extends AutoCloseable {
    String id();
    boolean available();
    String diagnostic();

    @Override default void close() { }
}
