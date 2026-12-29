package io.github.zhangrongshun.util.time;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StopwatchTest {

    @Test
    void measuresElapsedAndFreezesOnStop() {
        AtomicLong clock = new AtomicLong(1_000_000_000L);
        Stopwatch sw = Stopwatch.createUnstarted(clock::get);
        assertFalse(sw.isRunning());
        assertEquals(0, sw.elapsedNanos());

        sw.start();
        assertTrue(sw.isRunning());
        clock.addAndGet(2_000_000_000L); // +2s
        assertEquals(2_000_000_000L, sw.elapsedNanos());
        assertEquals(2000, sw.elapsedMillis());

        sw.stop();
        assertFalse(sw.isRunning());
        clock.addAndGet(5_000_000_000L); // 停止后时钟前进不影响结果
        assertEquals(2_000_000_000L, sw.elapsedNanos());
    }

    @Test
    void accumulatesAcrossRuns() {
        AtomicLong clock = new AtomicLong(0);
        Stopwatch sw = Stopwatch.createUnstarted(clock::get);
        sw.start();
        clock.addAndGet(1_000_000_000L);
        sw.stop();
        sw.start();
        clock.addAndGet(3_000_000_000L);
        sw.stop();
        assertEquals(4_000_000_000L, sw.elapsedNanos());
    }

    @Test
    void resetZeroes() {
        AtomicLong clock = new AtomicLong(0);
        Stopwatch sw = Stopwatch.createUnstarted(clock::get);
        sw.start();
        clock.addAndGet(1_000_000_000L);
        sw.stop();
        assertEquals(1000, sw.elapsedMillis());
        sw.reset();
        assertFalse(sw.isRunning());
        assertEquals(0, sw.elapsedNanos());
    }

    @Test
    void startTwiceRejected() {
        Stopwatch sw = Stopwatch.createUnstarted(System::nanoTime);
        sw.start();
        assertThrows(IllegalStateException.class, sw::start);
    }

    @Test
    void stopWhenNotRunningRejected() {
        Stopwatch sw = Stopwatch.createUnstarted(System::nanoTime);
        assertThrows(IllegalStateException.class, sw::stop);
    }

    @Test
    void createStartedRuns() {
        Stopwatch sw = Stopwatch.createStarted();
        assertTrue(sw.isRunning());
        assertTrue(sw.elapsedMillis() >= 0);
        sw.stop();
        assertFalse(sw.isRunning());
    }
}
