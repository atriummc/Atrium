package io.github.atriummc.atrium.common.operation;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/** Simple stable key/value configuration for backend-neutral server settings. */
public final class ServerConfiguration {
    private final Path file;
    private final Map<String, String> values = new LinkedHashMap<>();

    public ServerConfiguration(Path file) { this.file = Objects.requireNonNull(file, "file"); }
    public Path file() { return file; }
    public synchronized String get(String key, String fallback) { return values.getOrDefault(key, fallback); }
    public synchronized boolean getBoolean(String key, boolean fallback) { return Boolean.parseBoolean(get(key, Boolean.toString(fallback))); }
    public synchronized int getInt(String key, int fallback) {
        try { return Integer.parseInt(get(key, Integer.toString(fallback))); }
        catch (NumberFormatException ignored) { return fallback; }
    }
    public synchronized ServerConfiguration set(String key, String value) {
        values.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value")); return this;
    }
    public synchronized Map<String, String> values() { return Map.copyOf(values); }
    public synchronized void load() throws IOException {
        values.clear();
        if (!Files.exists(file)) return;
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) { properties.load(reader); }
        properties.stringPropertyNames().stream().sorted().forEach(key -> values.put(key, properties.getProperty(key)));
    }
    public synchronized void save() throws IOException {
        Path parent = file.getParent(); if (parent != null) Files.createDirectories(parent);
        Properties properties = new Properties(); values.forEach(properties::setProperty);
        try (Writer writer = Files.newBufferedWriter(file)) { properties.store(writer, "Atrium server configuration"); }
    }
}
