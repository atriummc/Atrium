package io.github.atrium.launcher;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;

public final class SingleJarLauncher {
    public static void main(String[] args) throws Exception {
        String mode = readResource("runtime/atrium-launcher.mode").trim();
        Path home = Paths.get(System.getProperty("user.dir"));
        Path runtime = home.resolve(".atrium-runtime-" + mode);
        Path marker = runtime.resolve(".atrium-extracted");
        if (!Files.exists(marker)) {
            Files.createDirectories(runtime);
            extractRuntime(runtime);
            Files.writeString(marker, "Atrium single-jar runtime\n");
        }
        List<String> command = new ArrayList<>();
        String javaExecutable = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win") ? "java.exe" : "java";
        command.add(Paths.get(System.getProperty("java.home"), "bin", javaExecutable).toString());
        if (mode.equals("fabric")) {
            command.add("-Xms2G");
            command.add("-Xmx4G");
            command.add("-jar");
            command.add("fabric-server-launch.jar");
        } else if (mode.equals("neoforge")) {
            command.add("@data/user_jvm_args.txt");
            String argsFile = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")
                    ? "@data/win_args.txt" : "@data/unix_args.txt";
            command.add(argsFile);
        } else if (mode.equals("youer")) {
            command.add("-jar");
            command.add("youer.jar");
        } else {
            throw new IllegalStateException("Unknown Atrium runtime: " + mode);
        }
        command.addAll(Arrays.asList(args));
        Process process = new ProcessBuilder(command).directory(runtime.toFile()).inheritIO().start();
        System.exit(process.waitFor());
    }

    private static String readResource(String name) throws IOException {
        try (InputStream in = SingleJarLauncher.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null) throw new FileNotFoundException(name);
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private static void extractRuntime(Path target) throws IOException {
        try (JarFile jar = new JarFile(System.getProperty("java.class.path"))) {
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (!entry.getName().startsWith("runtime/") || entry.isDirectory()) continue;
                Path output = target.resolve(entry.getName().substring("runtime/".length())).normalize();
                if (!output.startsWith(target)) throw new IOException("Invalid runtime entry: " + entry.getName());
                Files.createDirectories(output.getParent());
                try (InputStream in = jar.getInputStream(entry)) { Files.copy(in, output, StandardCopyOption.REPLACE_EXISTING); }
            }
        }
    }
}
