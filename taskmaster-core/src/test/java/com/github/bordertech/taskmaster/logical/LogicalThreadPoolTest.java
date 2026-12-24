package com.github.bordertech.taskmaster.logical;

import com.github.bordertech.config.Config;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link LogicalThreadPool}.
 */
public class LogicalThreadPoolTest {

	@BeforeEach
	public void setUp() {
		Config.reset();
	}

	@AfterEach
	public void tearDown() {
		Config.reset();
	}

	// -------------------------------------------------------------------------
	// Constructors & defaults
	// -------------------------------------------------------------------------
	@Test
	public void testConstructor1() {
		LogicalThreadPool pool = new LogicalThreadPool();
		Assertions.assertEquals("default", pool.getName(), "Incorrect pool name for default constructor");
		Assertions.assertEquals(0, pool.getMax(), "Incorrect max threads for default constructor");
		Assertions.assertEquals(0, pool.getCurrent(), "Incorrect current threads for default constructor");
	}

	@Test
	public void testConstructor2() {
		LogicalThreadPool pool = new LogicalThreadPool("foo", 5);
		Assertions.assertEquals("foo", pool.getName(), "Incorrect name for constructor");
		Assertions.assertEquals(5, pool.getMax(), "Incorrect default max threads for constructor");
		Assertions.assertEquals(0, pool.getCurrent(), "Incorrect current threads for constructor");
	}

	@Test
	public void testDefaultShutdown() {
		Assertions.assertFalse(new LogicalThreadPool().isShutdown(), "Pool should not be shutdown.");
	}

	@Test
	public void testNameDefault() {
		Assertions.assertEquals("default", new LogicalThreadPool().getName(), "Pool name should be default for default constructor");
	}

	@Test
	public void testNameNull() {
		Assertions.assertEquals("default", new LogicalThreadPool(null, 0).getName(), "Pool name should be default for null in constructor");
	}

	@Test
	public void testNameEmpty() {
		Assertions.assertEquals("default", new LogicalThreadPool("", 0).getName(), "Pool name should be default for empty in constructor");
	}

	@Test
	public void testNameValue() {
		Assertions.assertEquals("foo", new LogicalThreadPool("foo", 0).getName(), "Pool name should be value in constructor");
	}

	@Test
	public void testMaxDefault() {
		Assertions.assertEquals(0, new LogicalThreadPool().getMax(), "Pool max should default to zero (no limit).");
	}

	@Test
	public void testMaxNegative() {
		Assertions.assertEquals(0, new LogicalThreadPool(null, -1).getMax(), "Pool max should be zero for negative constructor value.");
	}

	@Test
	public void testMaxZero() {
		Assertions.assertEquals(0, new LogicalThreadPool(null, 0).getMax(), "Pool max should be zero for zero constructor value.");
	}

	@Test
	public void testMaxPositive() {
		Assertions.assertEquals(10, new LogicalThreadPool(null, 10).getMax(), "Pool max should be positive value.");
	}

	// -------------------------------------------------------------------------
	// Shutdown & start lifecycle
	// -------------------------------------------------------------------------
	@Test
	public void testShutdownAndStartPool() {
		LogicalThreadPool pool = new LogicalThreadPool("lifecycle", 2);
		Assertions.assertFalse(pool.isShutdown());

		pool.shutdownPool();
		Assertions.assertTrue(pool.isShutdown());
		Assertions.assertThrows(IllegalStateException.class, pool::getAccess);
		Assertions.assertThrows(IllegalStateException.class, () -> pool.getAccess(10, TimeUnit.MILLISECONDS));
		Assertions.assertThrows(IllegalStateException.class, pool::waitAccess);
		Assertions.assertThrows(IllegalStateException.class, () -> pool.waitAccess(10, 1));

		pool.startPool();
		Assertions.assertFalse(pool.isShutdown());
		Assertions.assertTrue(pool.getAccess());
		Assertions.assertEquals(1, pool.getCurrent());
		pool.finished();
		Assertions.assertEquals(0, pool.getCurrent());
	}

	// -------------------------------------------------------------------------
	// Access acquisition & release (unlimited vs bounded)
	// -------------------------------------------------------------------------
	@Test
	public void testUnlimitedPoolAlwaysGrantsAccess() {
		LogicalThreadPool pool = new LogicalThreadPool("unlimited", 0);

		Assertions.assertTrue(pool.getAccess());
		Assertions.assertTrue(pool.getAccess(10, TimeUnit.MILLISECONDS));
		pool.waitAccess(10, 1);
		Assertions.assertEquals(0, pool.getCurrent());

		// Calling finished() when current == 0 should be a safe no-op
		pool.finished();
		Assertions.assertEquals(0, pool.getCurrent());
	}

	@Test
	public void testBoundedPoolAcquireAndFinished() {
		LogicalThreadPool pool = new LogicalThreadPool("bounded", 2);

		Assertions.assertTrue(pool.getAccess());
		Assertions.assertEquals(1, pool.getCurrent());

		Assertions.assertTrue(pool.getAccess());
		Assertions.assertEquals(2, pool.getCurrent());

		// Pool full -> non-blocking and short timeout both return false
		Assertions.assertFalse(pool.getAccess());
		Assertions.assertFalse(pool.getAccess(10, TimeUnit.MILLISECONDS));
		Assertions.assertEquals(2, pool.getCurrent());

		// Release one permit -> can acquire again
		pool.finished();
		Assertions.assertEquals(1, pool.getCurrent());
		Assertions.assertTrue(pool.getAccess());
		Assertions.assertEquals(2, pool.getCurrent());

		// Release all permits; extra finished() calls do not push current below 0
		pool.finished();
		pool.finished();
		pool.finished();
		Assertions.assertEquals(0, pool.getCurrent());
	}

	// -------------------------------------------------------------------------
	// waitAccess() & interruption
	// -------------------------------------------------------------------------
	@Test
	public void testWaitAccessSucceedsWhenPermitReleased() throws Exception {
		LogicalThreadPool pool = new LogicalThreadPool("wait-pool", 1);
		Assertions.assertTrue(pool.getAccess());

		ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
		try {
			scheduler.schedule(pool::finished, 60, TimeUnit.MILLISECONDS);

			pool.waitAccess(20, 20);
			Assertions.assertEquals(1, pool.getCurrent());
			pool.finished();
			Assertions.assertEquals(0, pool.getCurrent());
		} finally {
			scheduler.shutdownNow();
		}
	}

	@Test
	public void testWaitAccessUsingConfiguredDefaultProperties() throws Exception {
		Config.getInstance().setProperty("bordertech.taskmaster.logicalthreadpool.wait.interval", 15);
		Config.getInstance().setProperty("bordertech.taskmaster.logicalthreadpool.wait.max.intervals", 20);

		LogicalThreadPool pool = new LogicalThreadPool("default-wait-pool", 1);
		Assertions.assertTrue(pool.getAccess());

		ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
		try {
			scheduler.schedule(pool::finished, 45, TimeUnit.MILLISECONDS);

			pool.waitAccess();
			Assertions.assertEquals(1, pool.getCurrent());
			pool.finished();
		} finally {
			scheduler.shutdownNow();
		}
	}

	@Test
	public void testWaitAccessThrowsWhenMaxWaitIntervalsExceeded() {
		LogicalThreadPool pool = new LogicalThreadPool("exhaust-pool", 1);
		Assertions.assertTrue(pool.getAccess());

		IllegalStateException ex = Assertions.assertThrows(IllegalStateException.class,
				() -> pool.waitAccess(10, 2));
		Assertions.assertTrue(ex.getMessage().contains("exhaust-pool"));
		Assertions.assertTrue(ex.getMessage().contains("Maximum attempts"));
	}

	@Test
	public void testGetAccessRestoresInterruptFlagAndThrowsIllegalStateException() throws Exception {
		LogicalThreadPool pool = new LogicalThreadPool("interrupt-pool", 1);
		Assertions.assertTrue(pool.getAccess());

		AtomicBoolean wasInterrupted = new AtomicBoolean(false);
		AtomicReference<IllegalStateException> thrownRef = new AtomicReference<>();

		Thread waiter = new Thread(() -> {
			try {
				pool.getAccess(10, TimeUnit.SECONDS);
			} catch (IllegalStateException e) {
				thrownRef.set(e);
				wasInterrupted.set(Thread.currentThread().isInterrupted());
			}
		});

		waiter.start();
		Thread.sleep(40);
		waiter.interrupt();
		waiter.join(2000);

		Assertions.assertNotNull(thrownRef.get());
		Assertions.assertTrue(thrownRef.get().getMessage().contains("interrupt-pool"));
		Assertions.assertInstanceOf(InterruptedException.class, thrownRef.get().getCause());
		Assertions.assertTrue(wasInterrupted.get(), "Interrupted status should be restored on current thread");
	}

	// -------------------------------------------------------------------------
	// Serialization
	// -------------------------------------------------------------------------
	@Test
	public void testSerializationRoundTrip() throws Exception {
		LogicalThreadPool original = new LogicalThreadPool("session-pool", 3);
		Assertions.assertTrue(original.getAccess());

		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
			oos.writeObject(original);
		}

		LogicalThreadPool deserialized;
		try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
			deserialized = LogicalThreadPool.class.cast(ois.readObject());
		}

		Assertions.assertEquals("session-pool", deserialized.getName());
		Assertions.assertEquals(3, deserialized.getMax());
		Assertions.assertEquals(1, deserialized.getCurrent());
		Assertions.assertFalse(deserialized.isShutdown());

		deserialized.finished();
		Assertions.assertEquals(0, deserialized.getCurrent());
	}

}
