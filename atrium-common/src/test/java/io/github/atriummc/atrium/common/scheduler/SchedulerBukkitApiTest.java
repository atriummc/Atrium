package io.github.atriummc.atrium.common.scheduler;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SchedulerBukkitApiTest {
    @Test
    void synchronousBukkitAliasesRunAndCanBeCancelled() throws Exception {
        try (Scheduler scheduler = new Scheduler()) {
            CountDownLatch ran = new CountDownLatch(1);
            Scheduler.Task once = scheduler.runTaskLater(ran::countDown, 1);
            assertTrue(ran.await(1, TimeUnit.SECONDS));
            assertTrue(once.isDone());

            AtomicInteger calls = new AtomicInteger();
            Scheduler.Task repeating = scheduler.runTaskTimer(calls::incrementAndGet, 0, 1);
            assertTrue(waitFor(() -> calls.get() >= 2));
            assertTrue(repeating.cancel());
            int afterCancel = calls.get();
            Thread.sleep(120);
            assertEquals(afterCancel, calls.get());
        }
    }

    @Test
    void asynchronousBukkitAliasesRunAndCanBeCancelled() throws Exception {
        try (Scheduler scheduler = new Scheduler()) {
            CountDownLatch ran = new CountDownLatch(1);
            Scheduler.Task task = scheduler.runTaskAsynchronously(ran::countDown);
            assertTrue(ran.await(1, TimeUnit.SECONDS));
            assertTrue(task.isDone());

            Scheduler.Task delayed = scheduler.runTaskLaterAsynchronously(() -> { }, 10);
            assertTrue(delayed.cancel());
            assertTrue(delayed.isCancelled());
        }
    }

    @Test
    void negativeAndOverflowTicksAreRejected() {
        try (Scheduler scheduler = new Scheduler()) {
            assertThrows(IllegalArgumentException.class, () -> scheduler.runTaskLater(() -> { }, -1));
            assertThrows(IllegalArgumentException.class, () -> scheduler.runTaskTimer(() -> { }, 0, 0));
            assertThrows(IllegalArgumentException.class, () -> scheduler.runTaskLater(() -> { }, Long.MAX_VALUE));
        }
    }

    private static boolean waitFor(java.util.function.BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(1);
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) Thread.sleep(10);
        return condition.getAsBoolean();
    }
}
