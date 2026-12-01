package io.github.atriummc.atrium.common.operation;

import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Small, backend-neutral logging facade used by the server runtime. */
public final class AtriumLogger {
    private final Logger delegate;

    public AtriumLogger(String name) { this(Logger.getLogger(Objects.requireNonNull(name, "name"))); }
    public AtriumLogger(Logger delegate) { this.delegate = Objects.requireNonNull(delegate, "delegate"); }
    public Logger unwrap() { return delegate; }
    public void info(String message) { delegate.info(message); }
    public void warning(String message) { delegate.warning(message); }
    public void severe(String message) { delegate.severe(message); }
    public void debug(String message) { delegate.log(Level.FINE, message); }
    public void log(Level level, String message, Throwable error) { delegate.log(level, message, error); }
}
