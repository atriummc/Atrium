package io.github.atriummc.atrium.common.bukkit;

import java.util.*;

public final class PluginManager implements org.bukkit.plugin.PluginManager, org.bukkit.Server {
    private final Map<String, Plugin> plugins = new LinkedHashMap<>();
    private final org.bukkit.scheduler.BukkitScheduler scheduler = new AtriumBukkitScheduler();

    public synchronized void enable(Plugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        PluginDescription descriptor = plugin.description();
        if (plugins.containsKey(descriptor.name())) throw new IllegalArgumentException("Duplicate plugin: " + descriptor.name());
        for (String dependency : descriptor.depend()) if (!isEnabled(dependency)) throw new IllegalStateException("Missing dependency: " + dependency);
        if (plugin instanceof JavaPlugin javaPlugin)
            javaPlugin.initialize(descriptor, new java.io.File("plugins", descriptor.name()), this);
        plugins.put(descriptor.name(), plugin); states.put(descriptor.name(), State.ENABLING);
        try { plugin.onEnable(); if (plugin instanceof JavaPlugin javaPlugin) javaPlugin.markEnabled(true); states.put(descriptor.name(), State.ENABLED); }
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
            if (plugin instanceof JavaPlugin javaPlugin) javaPlugin.markEnabled(false);
            if (plugin instanceof JavaPlugin javaPlugin) javaPlugin.shutdownScheduler();
            states.put(name, State.DISABLED);
        }
    }

    public synchronized Optional<Plugin> plugin(String name) { return Optional.ofNullable(plugins.get(name)); }
    public synchronized Collection<Plugin> plugins() { return List.copyOf(plugins.values()); }

    @Override public synchronized org.bukkit.plugin.Plugin getPlugin(String name) {
        Plugin plugin = plugins.get(name);
        return plugin instanceof org.bukkit.plugin.Plugin bukkitPlugin ? bukkitPlugin : null;
    }
    @Override public synchronized Collection<org.bukkit.plugin.Plugin> getPlugins() {
        return plugins.values().stream().filter(p -> p instanceof org.bukkit.plugin.Plugin)
                .map(p -> (org.bukkit.plugin.Plugin) p).toList();
    }
    @Override public synchronized boolean isPluginEnabled(String name) { return isEnabled(name); }
    @Override public org.bukkit.plugin.PluginManager getPluginManager() { return this; }
    @Override public org.bukkit.scheduler.BukkitScheduler getScheduler() {
        return scheduler;
        /*return new org.bukkit.scheduler.BukkitScheduler() {
            private final java.util.concurrent.atomic.AtomicInteger ids = new java.util.concurrent.atomic.AtomicInteger();
            private final java.util.Map<org.bukkit.plugin.Plugin, java.util.Set<org.bukkit.scheduler.BukkitTask>> owned = new java.util.concurrent.ConcurrentHashMap<>();
            private org.bukkit.scheduler.BukkitTask schedule(org.bukkit.plugin.Plugin plugin, Runnable task, long delay, long period, boolean async) {
                java.util.concurrent.ScheduledExecutorService executor = java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
                java.util.concurrent.ScheduledFuture<?> future = period < 0 ? executor.schedule(task, Math.max(0, delay) * 50L, java.util.concurrent.TimeUnit.MILLISECONDS)
                        : executor.scheduleAtFixedRate(task, Math.max(0, delay) * 50L, Math.max(1, period) * 50L, java.util.concurrent.TimeUnit.MILLISECONDS);
                org.bukkit.scheduler.BukkitTask result = new org.bukkit.scheduler.BukkitTask() {
                    private final int id = ids.incrementAndGet();
                    public int getTaskId() { return id; }
                    public boolean isCancelled() { return future.isCancelled(); }
                    public void cancel() { future.cancel(false); executor.shutdownNow(); }
                };
                owned.computeIfAbsent(plugin, ignored -> java.util.concurrent.ConcurrentHashMap.newKeySet()).add(result);
                return result;
            }
            public org.bukkit.scheduler.BukkitTask runTask(org.bukkit.plugin.Plugin p, Runnable r) { return schedule(p, r, 0, -1, false); }
            public org.bukkit.scheduler.BukkitTask runTaskLater(org.bukkit.plugin.Plugin p, Runnable r, long d) { return schedule(p, r, d, -1, false); }
            public org.bukkit.scheduler.BukkitTask runTaskTimer(org.bukkit.plugin.Plugin p, Runnable r, long d, long period) { return schedule(p, r, d, period, false); }
            public org.bukkit.scheduler.BukkitTask runTaskAsynchronously(org.bukkit.plugin.Plugin p, Runnable r) { return schedule(p, r, 0, -1, true); }
            public void cancelTasks(org.bukkit.plugin.Plugin p) { owned.remove(p); }
        };*/
    }
    @Override public void registerEvents(Object listener, org.bukkit.plugin.Plugin plugin) { /* facade hook */ }

    public synchronized boolean isEnabled(String name) { return states.get(name) == State.ENABLED; }
    public synchronized Optional<State> state(String name) { return Optional.ofNullable(states.get(name)); }
    public synchronized void disableAll() {
        RuntimeException failure = null;
        for (String name : new ArrayList<>(plugins.keySet()).reversed()) {
            try { disable(name); }
            catch (RuntimeException error) { if (failure == null) failure = error; else failure.addSuppressed(error); }
        }
        ((AtriumBukkitScheduler) scheduler).cancelAll();
        if (failure != null) throw failure;
    }

    private final Map<String, State> states = new LinkedHashMap<>();
    public enum State { ENABLING, ENABLED, DISABLING, DISABLED }

    private static final class AtriumBukkitScheduler implements org.bukkit.scheduler.BukkitScheduler {
        private final java.util.concurrent.atomic.AtomicInteger ids = new java.util.concurrent.atomic.AtomicInteger();
        private final java.util.Map<org.bukkit.plugin.Plugin, java.util.Set<AtriumBukkitTask>> owned = new java.util.concurrent.ConcurrentHashMap<>();
        private org.bukkit.scheduler.BukkitTask schedule(org.bukkit.plugin.Plugin plugin, Runnable action, long delay, long period, boolean async) {
            Objects.requireNonNull(plugin, "plugin"); Objects.requireNonNull(action, "action");
            if (delay < 0 || period == 0 || period < -1) throw new IllegalArgumentException("Invalid task delay or period");
            if (!(plugin instanceof JavaPlugin javaPlugin)) throw new IllegalArgumentException("Plugin is not an Atrium JavaPlugin");
            io.github.atriummc.atrium.common.scheduler.Scheduler scheduler = javaPlugin.schedulerBackend();
            io.github.atriummc.atrium.common.scheduler.Scheduler.Task task = period < 0
                    ? (async ? scheduler.runTaskLaterAsynchronously(action, delay) : scheduler.runTaskLater(action, delay))
                    : (async ? scheduler.runTaskTimerAsynchronously(action, delay, period) : scheduler.runTaskTimer(action, delay, period));
            AtriumBukkitTask result = new AtriumBukkitTask(ids.incrementAndGet(), task, plugin, owned);
            owned.computeIfAbsent(plugin, ignored -> java.util.concurrent.ConcurrentHashMap.newKeySet()).add(result);
            return result;
        }
        public org.bukkit.scheduler.BukkitTask runTask(org.bukkit.plugin.Plugin p, Runnable r) { return schedule(p, r, 0, -1, false); }
        public org.bukkit.scheduler.BukkitTask runTaskLater(org.bukkit.plugin.Plugin p, Runnable r, long d) { return schedule(p, r, d, -1, false); }
        public org.bukkit.scheduler.BukkitTask runTaskTimer(org.bukkit.plugin.Plugin p, Runnable r, long d, long period) { return schedule(p, r, d, period, false); }
        public org.bukkit.scheduler.BukkitTask runTaskAsynchronously(org.bukkit.plugin.Plugin p, Runnable r) { return schedule(p, r, 0, -1, true); }
        public void cancelTasks(org.bukkit.plugin.Plugin p) {
            java.util.Set<AtriumBukkitTask> tasks = owned.remove(p);
            if (tasks != null) for (AtriumBukkitTask task : tasks) task.cancel();
        }
        void cancelAll() { for (org.bukkit.plugin.Plugin plugin : owned.keySet()) cancelTasks(plugin); }
    }

    private static final class AtriumBukkitTask implements org.bukkit.scheduler.BukkitTask {
        private final int id; private final io.github.atriummc.atrium.common.scheduler.Scheduler.Task task;
        private final org.bukkit.plugin.Plugin plugin; private final java.util.Map<org.bukkit.plugin.Plugin, java.util.Set<AtriumBukkitTask>> owner;
        private AtriumBukkitTask(int id, io.github.atriummc.atrium.common.scheduler.Scheduler.Task task, org.bukkit.plugin.Plugin plugin, java.util.Map<org.bukkit.plugin.Plugin, java.util.Set<AtriumBukkitTask>> owner) { this.id=id; this.task=task; this.plugin=plugin; this.owner=owner; }
        public int getTaskId() { return id; }
        public boolean isCancelled() { return task.isCancelled(); }
        public void cancel() { task.cancel(); var tasks=owner.get(plugin); if(tasks!=null){tasks.remove(this); if(tasks.isEmpty()) owner.remove(plugin,tasks);} }
    }
}
