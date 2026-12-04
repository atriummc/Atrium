package io.atriummc.launcher.atrium;

import java.lang.instrument.Instrumentation;

/** Atrium-owned agent entrypoint; bridges instrumentation to the embedded module loader. */
public final class Agent {
    public static void premain(String args, Instrumentation instrumentation) {
        setInstrumentation(instrumentation);
    }

    public static void agentmain(String args, Instrumentation instrumentation) {
        setInstrumentation(instrumentation);
    }

    private static void setInstrumentation(Instrumentation instrumentation) {
        try {
            Class<?> loader = Class.forName("io.atriummc.launcher.atrium.util.JarLoader");
            loader.getMethod("premain", String.class, Instrumentation.class)
                    .invoke(null, "", instrumentation);
        } catch (ReflectiveOperationException failure) {
            throw new ExceptionInInitializerError(failure);
        }
    }
}
