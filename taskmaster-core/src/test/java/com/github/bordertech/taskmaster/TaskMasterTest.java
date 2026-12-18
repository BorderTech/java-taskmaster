package com.github.bordertech.taskmaster;

import com.github.bordertech.taskmaster.impl.TaskMasterPoolUtil;
import com.github.bordertech.taskmaster.impl.TaskMasterProviderExecutorService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link TaskMaster}.
 */
public class TaskMasterTest {

	@AfterEach
	public void tearDown() {
		TaskMasterPoolUtil.shutdownNow();
	}

	@Test
	public void testGetProviderReturnsDefaultImplementation() {
		TaskMasterProvider provider = TaskMaster.getProvider();
		Assertions.assertNotNull(provider);
		Assertions.assertInstanceOf(TaskMasterProviderExecutorService.class, provider);
		Assertions.assertSame(provider, TaskMaster.getProvider());
	}

	@Test
	public void testSubmitDefaultPoolSuccess() throws Exception {
		AtomicBoolean ran = new AtomicBoolean(false);
		TaskFuture<String> future = TaskMaster.submit(new Runnable() {
			@Override
			public void run() {
				ran.set(true);
			}
		}, "default-pool-result");

		Assertions.assertNotNull(future);
		Assertions.assertEquals("default-pool-result", future.get(5, TimeUnit.SECONDS));
		Assertions.assertTrue(ran.get());
	}

	@Test
	public void testSubmitNamedPoolSuccess() throws Exception {
		AtomicBoolean ran = new AtomicBoolean(false);
		TaskFuture<String> future = TaskMaster.submit(new Runnable() {
			@Override
			public void run() {
				ran.set(true);
			}
		}, "named-pool-result", "default");

		Assertions.assertNotNull(future);
		Assertions.assertEquals("named-pool-result", future.get(5, TimeUnit.SECONDS));
		Assertions.assertTrue(ran.get());
	}

	@Test
	public void testSubmitNullTaskThrowsIllegalArgumentException() {
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> TaskMaster.submit(null, "result"));
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> TaskMaster.submit(null, "result", "default"));
	}

	@Test
	public void testSubmitNullResultThrowsIllegalArgumentException() {
		Runnable noop = new Runnable() {
			@Override
			public void run() {
				// No-op
			}
		};

		Assertions.assertThrows(IllegalArgumentException.class,
				() -> TaskMaster.submit(noop, null));
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> TaskMaster.submit(noop, null, "default"));
	}

	@Test
	public void testSubmitUndefinedPoolThrowsIllegalStateException() {
		Runnable noop = new Runnable() {
			@Override
			public void run() {
				// No-op
			}
		};

		Assertions.assertThrows(IllegalStateException.class,
				() -> TaskMaster.submit(noop, "result", "non-existent-pool"));
	}

	@Test
	public void testShutdownAndShutdownNow() throws Exception {
		ExecutorService pool = TaskMasterPoolUtil.getPool(null);
		Assertions.assertFalse(pool.isShutdown());

		TaskMaster.shutdown();
		Assertions.assertTrue(pool.isShutdown());
		Assertions.assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));

		// Re-acquire rebuilt pool and verify shutdownNow()
		ExecutorService rebuilt = TaskMasterPoolUtil.getPool(null);
		Assertions.assertFalse(rebuilt.isShutdown());

		TaskMaster.shutdownNow();
		Assertions.assertTrue(rebuilt.isShutdown());
		Assertions.assertTrue(rebuilt.awaitTermination(5, TimeUnit.SECONDS));
	}

}
