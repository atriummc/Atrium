package io.atriummc.launcher.atrium;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Direct Atrium Fabric server entrypoint with embedded hybrid mods. */
public final class Main {
    private static final String[] EMBEDDED_MODS = {
            "atrium-fabric.jar", "Cardboard.jar", "fabric-api.jar", "iCommon.jar"
    };

    public static void main(String[] args) throws Exception {
        Path mods = Path.of("mods");
        Files.createDirectories(mods);
        for (String mod : EMBEDDED_MODS) {
            Path output = mods.resolve(mod);
            if (Files.exists(output)) continue;
            try (InputStream in = Main.class.getResourceAsStream("/META-INF/atrium/" + mod)) {
                if (in == null) throw new IllegalStateException("Embedded Fabric mod is missing: " + mod);
                Files.copy(in, output, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Class.forName("net.fabricmc.installer.ServerLauncher")
                .getMethod("main", String[].class)
                .invoke(null, (Object) args);
    }
}
