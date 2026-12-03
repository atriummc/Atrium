package io.atriummc.launcher.atrium;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Direct Atrium server entrypoint; the Youer bootstrap is merged into this JAR. */
public final class Main {
    public static void main(String[] args) throws Exception {
        System.setProperty("log4j2.configurationFile", "log4j2_atrium.xml");
        Path mods = Path.of("mods");
        Files.createDirectories(mods);
        Path atrium = mods.resolve("atrium-neoforge.jar");
        if (!Files.exists(atrium)) {
            try (InputStream in = Main.class.getResourceAsStream("/META-INF/atrium/atrium-neoforge.jar")) {
                if (in == null) throw new IllegalStateException("Embedded Atrium NeoForge mod is missing");
                Files.copy(in, atrium, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Class.forName("com.mohistmc.launcher.youer.Main")
                .getMethod("main", String[].class)
                .invoke(null, (Object) args);
    }
}
