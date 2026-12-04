package io.github.atrium.build;

import javax.tools.ToolProvider;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.util.zip.ZipEntry;

/** Cross-platform Gradle packaging entry point. No shell or OS-specific tools are used. */
public final class HybridPackager {
    private static final HttpClient HTTP = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
    private static final String MC = "1.21.1";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("Usage: HybridPackager <project> <output>");
        Path root = Path.of(args[0]).toAbsolutePath();
        Path output = Path.of(args[1]).toAbsolutePath();
        Files.createDirectories(output);
        Path fabricMod = root.resolve("target/1.21.1/fabric/atrium-1.21.1-fabric-0.1.0.jar");
        Path neoMod = root.resolve("target/1.21.1/neoforge/atrium-1.21.1-neoforge-0.1.0.jar");
        if (!Files.isRegularFile(fabricMod) || !Files.isRegularFile(neoMod)) throw new FileNotFoundException("Platform jars are missing");
        packageFabric(root, fabricMod, output.resolve("Atrium-Fabric-1.21.1.jar"));
        packageNeoForge(root, neoMod, output.resolve("Atrium-NeoForge-1.21.1.jar"));
    }

    private static void packageFabric(Path root, Path mod, Path output) throws Exception {
        Path temp = Files.createTempDirectory("atrium-fabric-");
        try {
            Path launcher = temp.resolve("fabric-server-launch.jar");
            download("https://meta.fabricmc.net/v2/versions/loader/" + MC + "/0.16.10/1.0.1/server/jar", launcher);
            extract(launcher, temp);
            Path embedded = temp.resolve("META-INF/atrium"); Files.createDirectories(embedded);
            Files.copy(mod, embedded.resolve("atrium-fabric.jar"), StandardCopyOption.REPLACE_EXISTING);
            downloadModrinth("cardboard", embedded.resolve("Cardboard.jar"));
            downloadModrinth("fabric-api", embedded.resolve("fabric-api.jar"));
            downloadModrinth("icommon", embedded.resolve("iCommon.jar"));
            addLauncherClass(root, temp);
            writeJar(output, temp, "io.atriummc.launcher.atrium.Main");
        } finally { deleteTree(temp); }
    }

    private static void packageNeoForge(Path root, Path mod, Path output) throws Exception {
        Path libs = root.resolve("Atrium-Hybrid/projects/atrium-server/build/libs");
        try (var files = Files.list(libs)) {
            Path source = files.filter(p -> p.getFileName().toString().endsWith("-server.jar"))
                    .filter(HybridPackager::containsAtriumLauncher)
                    .max(Comparator.comparingLong(p -> p.toFile().lastModified())).orElseThrow(() -> new FileNotFoundException("Hybrid server jar is missing"));
            Path temp = Files.createTempDirectory("atrium-neoforge-");
            try { extract(source, temp); Files.createDirectories(temp.resolve("META-INF/atrium")); Files.copy(mod, temp.resolve("META-INF/atrium/atrium-neoforge.jar"), StandardCopyOption.REPLACE_EXISTING); writeJar(output, temp, null); }
            finally { deleteTree(temp); }
        }
    }

    private static boolean containsAtriumLauncher(Path jar) {
        try (JarFile file = new JarFile(jar.toFile())) {
            return file.getEntry("io/atriummc/launcher/atrium/Main.class") != null;
        } catch (IOException ignored) { return false; }
    }

    private static void addLauncherClass(Path root, Path temp) throws IOException {
        Path source = root.resolve("scripts/fabric/Main.java");
        Path classes = Files.createTempDirectory("atrium-launcher-classes-");
        try { if (ToolProvider.getSystemJavaCompiler().run(null, null, null, "-d", classes.toString(), source.toString()) != 0) throw new IOException("Launcher compilation failed"); copyTree(classes, temp); }
        finally { deleteTree(classes); }
    }

    private static void downloadModrinth(String project, Path target) throws Exception {
        String json = get("https://api.modrinth.com/v2/project/" + project + "/version");
        int game = json.indexOf("\"game_versions\"");
        int version = json.indexOf(MC, game);
        int url = json.indexOf("\"url\"", version);
        int start = json.indexOf(':', url) + 1; start = json.indexOf('"', start) + 1;
        int end = json.indexOf('"', start);
        download(json.substring(start, end), target);
    }

    private static String get(String url) throws Exception { return HTTP.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofString()).body(); }
    private static void download(String url, Path target) throws Exception { var r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofByteArray()); if (r.statusCode() / 100 != 2) throw new IOException("Download failed: " + url); Files.createDirectories(target.getParent()); Files.write(target, r.body()); }
    private static void extract(Path jar, Path dir) throws IOException { try (JarFile jf = new JarFile(jar.toFile())) { jf.stream().filter(e -> !e.isDirectory()).forEach(e -> { try { Path out = dir.resolve(e.getName()).normalize(); if (!out.startsWith(dir)) throw new IOException("Invalid archive entry"); Files.createDirectories(out.getParent()); try (InputStream in = jf.getInputStream(e)) { Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING); } } catch (IOException x) { throw new UncheckedIOException(x); } }); } }
    private static void writeJar(Path output, Path dir, String main) throws IOException {
        Files.createDirectories(output.getParent());
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        manifest.getMainAttributes().putValue("Main-Class", "io.atriummc.launcher.atrium.Main");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(output), manifest)) {
            Files.walk(dir).filter(Files::isRegularFile).forEach(p -> { try { String n = dir.relativize(p).toString().replace(File.separatorChar, '/'); if (n.equals("META-INF/MANIFEST.MF")) return; JarEntry e = new JarEntry(n); out.putNextEntry(e); Files.copy(p, out); out.closeEntry(); } catch (IOException x) { throw new UncheckedIOException(x); } });
        }
    }
    private static void copyTree(Path from, Path to) throws IOException { Files.walk(from).filter(Files::isRegularFile).forEach(p -> { try { Path out = to.resolve(from.relativize(p)); Files.createDirectories(out.getParent()); Files.copy(p, out, StandardCopyOption.REPLACE_EXISTING); } catch (IOException x) { throw new UncheckedIOException(x); } }); }
    private static void deleteTree(Path p) throws IOException { if (Files.exists(p)) try (var s = Files.walk(p)) { s.sorted(Comparator.reverseOrder()).forEach(x -> { try { Files.deleteIfExists(x); } catch (IOException e) { throw new UncheckedIOException(e); } }); } }
}
