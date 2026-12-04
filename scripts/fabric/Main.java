package io.atriummc.launcher.atrium;

/** @deprecated The maintained launcher lives in atrium-fabric. */
@Deprecated(forRemoval = true)
public final class Main {
    private Main() {}
    public static void main(String[] args) throws Exception {
        io.atriummc.launcher.atrium.fabric.FabricServerLauncher.main(args);
    }
}
