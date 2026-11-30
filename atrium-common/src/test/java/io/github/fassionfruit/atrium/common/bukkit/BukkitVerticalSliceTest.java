package io.github.fassionfruit.atrium.common.bukkit;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class BukkitVerticalSliceTest {
    @Test void pluginLifecycleAndDependenciesAreDeterministic() {
        PluginManager manager = new PluginManager();
        List<String> calls = new ArrayList<>();
        Plugin dependency = plugin("dep", List.of(), calls);
        Plugin dependent = plugin("app", List.of("dep"), calls);
        assertThrows(IllegalStateException.class, () -> manager.enable(dependent));
        manager.enable(dependency); manager.enable(dependent);
        assertEquals(List.of("dep+", "app+"), calls);
        assertTrue(manager.isEnabled("app"));
        manager.disableAll();
        assertEquals(List.of("dep+", "app+", "app-", "dep-"), calls);
    }

    @Test void eventPriorityCancellationAndUnregisterWork() throws Exception {
        EventBus bus = new EventBus(); List<String> calls = new ArrayList<>();
        AutoCloseable removed = bus.register(TestEvent.class, EventBus.Priority.HIGH, event -> calls.add("high"));
        bus.register(TestEvent.class, EventBus.Priority.LOW, event -> { calls.add("low"); event.cancelled(true); });
        bus.register(TestEvent.class, EventBus.Priority.MONITOR, true, event -> calls.add("monitor"));
        bus.dispatch(new TestEvent()); assertEquals(List.of("low", "high"), calls);
        removed.close(); calls.clear(); bus.dispatch(new TestEvent()); assertEquals(List.of("low"), calls);
    }

    @Test void schedulerRunsAndCancelsRepeatingTask() throws Exception {
        try (Scheduler scheduler = new Scheduler()) {
            AtomicInteger count = new AtomicInteger(); CountDownLatch latch = new CountDownLatch(1);
            Scheduler.Task task = scheduler.runRepeating(() -> { if (count.incrementAndGet() >= 2) latch.countDown(); }, Duration.ZERO, Duration.ofMillis(10));
            assertTrue(latch.await(1, TimeUnit.SECONDS)); assertTrue(task.cancel()); int observed = count.get();
            Thread.sleep(40); assertEquals(observed, count.get());
        }
    }

    @Test void commandDispatchAndCompletionHaveStableResults() {
        CommandRegistry registry = new CommandRegistry(); List<String> messages = new ArrayList<>();
        registry.register("say", (sender, args) -> { sender.sendMessage(String.join(" ", args)); return true; });
        assertEquals(CommandRegistry.Result.EXECUTED, registry.dispatch("say hello world", messages::add));
        assertEquals(List.of("hello world"), messages);
        assertEquals(CommandRegistry.Result.NOT_FOUND, registry.dispatch("unknown", messages::add));
        assertEquals(List.of("say"), registry.tabComplete("s"));
    }

    private static Plugin plugin(String name, List<String> depend, List<String> calls) {
        return new Plugin() {
            public String name() { return name; }
            public PluginDescription description() { return new PluginDescription(name, "1.0", getClass().getName(), depend, List.of()); }
            public void onEnable() { calls.add(name + "+"); }
            public void onDisable() { calls.add(name + "-"); }
        };
    }

    private static final class TestEvent implements CancellableEvent {
        private boolean cancelled;
        public boolean cancelled() { return cancelled; }
        public void cancelled(boolean value) { cancelled = value; }
    }
}
