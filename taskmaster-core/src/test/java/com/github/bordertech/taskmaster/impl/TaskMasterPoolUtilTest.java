package com.github.bordertech.taskmaster.impl;

import com.github.bordertech.taskmaster.exception.TaskMasterException;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link TaskMasterPoolUtil}.
 */
public class TaskMasterPoolUtilTest {

	@AfterEach
	public void tearDown() {
		// Ensure pools are left in a clean state for subsequent tests
		TaskMasterPoolUtil.shutdownNow();
	}

	@Test
	public void testGetDefaultPoolWhenNameIsNull() throws Exception {
		ExecutorService pool = TaskMasterPoolUtil.getPool(null);
		Assertions.assertNotNull(pool);
		Assertions.assertFalse(pool.isShutdown());

		Future<String> future = pool.submit(new Callable<String>() {
			@Override
			public String call() {
				return "ok";
			}
		});
		Assertions.assertEquals("ok", future.get(5, TimeUnit.SECONDS));
	}

	@Test
	public void testGetDefaultPoolByName() {
		String defaultName = TaskMasterProperties.getDefaultThreadPoolName();
		ExecutorService poolByName = TaskMasterPoolUtil.getPool(defaultName);
		ExecutorService poolByNull = TaskMasterPoolUtil.getPool(null);

		Assertions.assertNotNull(poolByName);
		Assertions.assertSame(poolByName, poolByNull);
	}

	@Test
	public void testGetUndefinedPoolThrowsIllegalStateException() {
		IllegalStateException ex = Assertions.assertThrows(IllegalStateException.class,
				() -> TaskMasterPoolUtil.getPool("undefined-test-pool-xyz"));
		Assertions.assertTrue(ex.getMessage().contains("undefined-test-pool-xyz"));
	}

	@Test
	public void testShutdownNowAndReactivateTerminatedPool() throws Exception {
		ExecutorService initialPool = TaskMasterPoolUtil.getPool(null);
		Assertions.assertFalse(initialPool.isShutdown());

		// Shutdown all pools
		TaskMasterPoolUtil.shutdownNow();
		Assertions.assertTrue(initialPool.isShutdown());
		Assertions.assertTrue(initialPool.awaitTermination(5, TimeUnit.SECONDS));

		// Calling getPool after termination should rebuild and return a fresh ExecutorService
		ExecutorService rebuiltPool = TaskMasterPoolUtil.getPool(null);
		Assertions.assertNotNull(rebuiltPool);
		Assertions.assertNotSame(initialPool, rebuiltPool);
		Assertions.assertFalse(rebuiltPool.isShutdown());
	}

	@Test
	public void testGetPoolThrowsWhenTerminatedAndCurrentThreadInterrupted() throws Exception {
		ExecutorService initialPool = TaskMasterPoolUtil.getPool(null);
		TaskMasterPoolUtil.shutdownNow();
		Assertions.assertTrue(initialPool.awaitTermination(5, TimeUnit.SECONDS));

		AtomicBoolean threwExpected = new AtomicBoolean(false);
		Thread worker = new Thread(() -> {
			Thread.currentThread().interrupt();
			try {
				TaskMasterPoolUtil.getPool(null);
			} catch (IllegalStateException e) {
				threwExpected.set(e.getMessage().contains("interrupted"));
			}
		});

		worker.start();
		worker.join(2000);

		Assertions.assertTrue(threwExpected.get(),
				"Expected IllegalStateException when pool is terminated and calling thread is interrupted");
	}

	@Test
	public void testShutdownNowThrowsTaskMasterExceptionWhenPoolShutdownFails() throws Exception {
		Map<String, ExecutorService> pools = getInternalThreadPoolsMap();
		String failingKey = "test-failing-shutdown-pool";
		pools.put(failingKey, new FailingShutdownExecutorService());

		try {
			Assertions.assertThrows(TaskMasterException.class, TaskMasterPoolUtil::shutdownNow);
		} finally {
			pools.remove(failingKey);
		}
	}

	@SuppressWarnings("unchecked")
	private static Map<String, ExecutorService> getInternalThreadPoolsMap() throws Exception {
		Field field = TaskMasterPoolUtil.class.getDeclaredField("THREAD_POOLS");
		field.setAccessible(true);
		return (Map<String, ExecutorService>) field.get(null);
	}

	/**
	 * Stub ExecutorService that throws an exception on {@link #shutdownNow()}.
	 */
	private static class FailingShutdownExecutorService extends AbstractExecutorService {

		@Override
		public void shutdown() {
			// No-op
		}

		@Override
		public List<Runnable> shutdownNow() {
			throw new RuntimeException("Simulated shutdown failure");
		}

		@Override
		public boolean isShutdown() {
			return false;
		}

		@Override
		public boolean isTerminated() {
			return false;
		}

		@Override
		public boolean awaitTermination(final long timeout, final TimeUnit unit) {
			return true;
		}

		@Override
		public void execute(final Runnable command) {
			command.run();
		}
	}

}
