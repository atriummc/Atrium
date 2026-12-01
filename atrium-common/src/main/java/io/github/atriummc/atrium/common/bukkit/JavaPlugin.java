package io.github.atriummc.atrium.common.bukkit;

import java.io.File;
import java.util.Objects;
import java.util.logging.Logger;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minimal Bukkit-style base class for Atrium plugins.
 *
 * <p>Plugins should extend this class and expose the implementation through
 * the standard {@link java.util.ServiceLoader} registration. The loader fills
 * in the descriptor and data directory before the lifecycle starts.</p>
 */
public abstract class JavaPlugin implements Plugin {
    private PluginDescription description;
    private File dataFolder;
    private Logger logger;
    private PluginManager pluginManager;
    private Scheduler scheduler;
    private volatile boolean enabled;
    private final io.github.atriummc.atrium.common.scheduler.Scheduler schedulerBackend = new io.github.atriummc.atrium.common.scheduler.Scheduler();
    private final Map<String, PluginCommand> commands = new ConcurrentHashMap<>();

    protected JavaPlugin() {
        this.description = PluginDescription.of(getClass().getSimpleName(), "0.0.0", getClass().getName());
        this.dataFolder = new File("plugins", description.name());
        this.logger = Logger.getLogger(description.name());
        this.scheduler = new Scheduler();
    }

    @Override public final String name() { return description.name(); }
    @Override public boolean isEnabled() { return enabled; }
    @Override public final PluginDescription description() { return description; }
    public final File getDataFolder() { return dataFolder; }
    public final Logger getLogger() { return logger; }
    public final PluginManager getServer() { return pluginManager; }
    public final PluginManager getPluginManager() { return pluginManager; }
    public final Scheduler getScheduler() { return scheduler; }
    final io.github.atriummc.atrium.common.scheduler.Scheduler schedulerBackend() { return schedulerBackend; }
    public final PluginCommand getCommand(String name) { return commands.get(name.toLowerCase(java.util.Locale.ROOT)); }
    protected final PluginCommand registerCommand(String name) {
        PluginCommand command = new PluginCommand(name);
        commands.put(command.getName(), command);
        return command;
    }
    public final Map<String, PluginCommand> getRegisteredCommands() { return Map.copyOf(commands); }

    /** Called by Atrium's loader; not part of the plugin author API. */
    final void initialize(PluginDescription descriptor, File folder, PluginManager manager) {
        description = Objects.requireNonNull(descriptor, "descriptor");
        dataFolder = Objects.requireNonNull(folder, "folder");
        logger = Logger.getLogger(descriptor.name());
        pluginManager = manager;
    }

    final void markEnabled(boolean value) { enabled = value; }

    /** Called by Atrium's manager immediately before onDisable. */
    final void shutdownScheduler() {
        scheduler.close();
        schedulerBackend.close();
    }
}
