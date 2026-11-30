package io.github.fassionfruit.atrium.common;

public final class Lifecycle {
    private State state = State.NEW;

    public synchronized void start() {
        if (state != State.NEW && state != State.STOPPED) throw invalid(State.STARTED);
        state = State.STARTED;
    }

    public synchronized void stop() {
        if (state != State.STARTED) throw invalid(State.STOPPED);
        state = State.STOPPED;
    }

    public synchronized State state() { return state; }

    private IllegalStateException invalid(State target) {
        return new IllegalStateException("Cannot transition " + state + " -> " + target);
    }

    public enum State { NEW, STARTED, STOPPED }
}
