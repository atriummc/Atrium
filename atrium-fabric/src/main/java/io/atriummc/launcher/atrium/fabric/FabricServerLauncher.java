package io.atriummc.launcher.atrium.fabric;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/** Atrium-owned Fabric bootstrap included in the executable server JAR. */
public final class FabricServerLauncher {
    private static final List<String> EMBEDDED_MODS = List.of(
            "atrium-fabric.jar", "Cardboard.jar", "fabric-api.jar", "iCommon.jar");

    private FabricServerLauncher() {}

    public static void main(String[] args) throws Exception {
        installEmbeddedMods();
        Class<?> loader = Class.forName("net.fabricmc.installer.ServerLauncher");
        Method main = loader.getMethod("main", String[].class);
        try {
            main.invoke(null, (Object) args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception exception) throw exception;
            if (cause instanceof Error error) throw error;
            throw e;
        }
    }

    private static void installEmbeddedMods() throws Exception {
        Path mods = Path.of("mods");
        Files.createDirectories(mods);
        for (String name : EMBEDDED_MODS) {
            Path target = mods.resolve(name);
            try (InputStream input = FabricServerLauncher.class.getResourceAsStream("/META-INF/atrium/" + name)) {
                if (input == null) throw new IllegalStateException("Missing embedded Atrium Fabric dependency: " + name);
                Path temporary = Files.createTempFile(mods, name, ".tmp");
                try {
                    Files.copy(input, temporary, StandardCopyOption.REPLACE_EXISTING);
                    try {
                        Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
                    }
                } finally {
                    Files.deleteIfExists(temporary);
                }
            }
        }
    }
}
