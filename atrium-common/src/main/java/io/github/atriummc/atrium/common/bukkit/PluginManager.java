package io.github.atriummc.atrium.common.bukkit;

import java.util.*;

public final class PluginManager {
    private final Map<String, Plugin> plugins = new LinkedHashMap<>();

    public synchronized void enable(Plugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        PluginDescription descriptor = plugin.description();
        if (plugins.containsKey(descriptor.name())) throw new IllegalArgumentException("Duplicate plugin: " + descriptor.name());
        for (String dependency : descriptor.depend()) if (!isEnabled(dependency)) throw new IllegalStateException("Missing dependency: " + dependency);
        if (plugin instanceof JavaPlugin javaPlugin)
            javaPlugin.initialize(descriptor, new java.io.File("plugins", descriptor.name()), this);
        plugins.put(descriptor.name(), plugin); states.put(descriptor.name(), State.ENABLING);
        try { plugin.onEnable(); states.put(descriptor.name(), State.ENABLED); }
        catch (RuntimeException failure) { plugins.remove(descriptor.name()); states.remove(descriptor.name()); throw failure; }
    }

    /** Enables a batch in dependency order; soft dependencies influence order when present. */
    public synchronized void enableAll(Collection<? extends Plugin> candidates) {
        Map<String, Plugin> pending = new LinkedHashMap<>();
        for (Plugin plugin : candidates) {
            String name = plugin.description().name();
            if (pending.put(name, plugin) != null) throw new IllegalArgumentException("Duplicate plugin: " + name);
        }
        while (!pending.isEmpty()) {
            boolean progress = false;
            for (Iterator<Map.Entry<String, Plugin>> it = pending.entrySet().iterator(); it.hasNext();) {
                Plugin plugin = it.next().getValue();
                PluginDescription d = plugin.description();
                boolean requiredReady = d.depend().stream().allMatch(this::isEnabled);
                boolean softReady = d.softDepend().stream().noneMatch(dep -> pending.containsKey(dep) && !isEnabled(dep));
                if (requiredReady && softReady) {
                    enable(plugin); it.remove(); progress = true;
                }
            }
            if (!progress) throw new IllegalStateException("Unresolvable plugin dependencies: " + pending.keySet());
        }
    }

    public synchronized void disable(String name) {
        var plugin = plugins.remove(name);
        if (plugin == null) return;
        states.put(name, State.DISABLING);
        try { plugin.onDisable(); } finally {
            if (plugin instanceof JavaPlugin javaPlugin) javaPlugin.shutdownScheduler();
            states.put(name, State.DISABLED);
        }
    }

    public synchronized Optional<Plugin> plugin(String name) { return Optional.ofNullable(plugins.get(name)); }
    public synchronized Collection<Plugin> plugins() { return List.copyOf(plugins.values()); }

    public synchronized boolean isEnabled(String name) { return states.get(name) == State.ENABLED; }
    public synchronized Optional<State> state(String name) { return Optional.ofNullable(states.get(name)); }
    public synchronized void disableAll() { for (String name : new ArrayList<>(plugins.keySet()).reversed()) disable(name); }

    private final Map<String, State> states = new LinkedHashMap<>();
    public enum State { ENABLING, ENABLED, DISABLING, DISABLED }
}
