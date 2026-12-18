package com.github.bordertech.taskmaster.impl;

import com.github.bordertech.taskmaster.TaskFuture;
import com.github.bordertech.taskmaster.exception.RejectedTaskException;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link TaskMasterProviderExecutorService}.
 */
public class TaskMasterProviderExecutorServiceTest {

	@AfterEach
	public void tearDown() {
		TaskMasterPoolUtil.shutdownNow();
	}

	// -------------------------------------------------------------------------
	// Validation
	// -------------------------------------------------------------------------
	@Test
	public void testSubmitNullTaskThrowsIllegalArgumentException() {
		TaskMasterProviderExecutorService provider = new TaskMasterProviderExecutorService();

		Assertions.assertThrows(IllegalArgumentException.class,
				() -> provider.submit(null, "result"));
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> provider.submit(null, "result", "default"));
	}

	@Test
	public void testSubmitNullResultThrowsIllegalArgumentException() {
		TaskMasterProviderExecutorService provider = new TaskMasterProviderExecutorService();
		Runnable noop = new Runnable() {
			@Override
			public void run() {
				// No-op
			}
		};

		Assertions.assertThrows(IllegalArgumentException.class,
				() -> provider.submit(noop, null));
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> provider.submit(noop, null, "default"));
	}

	// -------------------------------------------------------------------------
	// Task submission
	// -------------------------------------------------------------------------
	@Test
	public void testSubmitDefaultPoolSuccess() throws Exception {
		TaskMasterProviderExecutorService provider = new TaskMasterProviderExecutorService();
		AtomicBoolean executed = new AtomicBoolean(false);

		TaskFuture<String> future = provider.submit(new Runnable() {
			@Override
			public void run() {
				executed.set(true);
			}
		}, "done-default");

		Assertions.assertInstanceOf(TaskFutureWrapper.class, future);
		Assertions.assertEquals("done-default", future.get(5, TimeUnit.SECONDS));
		Assertions.assertTrue(executed.get());
	}

	@Test
	public void testSubmitNamedPoolSuccess() throws Exception {
		AtomicReference<String> requestedPool = new AtomicReference<>();
		final ExecutorService backingPool = TaskMasterPoolUtil.getPool(null);

		TaskMasterProviderExecutorService provider = new TaskMasterProviderExecutorService() {
			@Override
			protected ExecutorService getPool(final String pool) {
				requestedPool.set(pool);
				return backingPool;
			}
		};

		AtomicBoolean executed = new AtomicBoolean(false);
		TaskFuture<String> future = provider.submit(new Runnable() {
			@Override
			public void run() {
				executed.set(true);
			}
		}, "done-named", "custom-pool");

		Assertions.assertEquals("custom-pool", requestedPool.get());
		Assertions.assertEquals("done-named", future.get(5, TimeUnit.SECONDS));
		Assertions.assertTrue(executed.get());
	}

	@Test
	public void testSubmitUndefinedPoolThrowsIllegalStateException() {
		TaskMasterProviderExecutorService provider = new TaskMasterProviderExecutorService();
		Runnable noop = new Runnable() {
			@Override
			public void run() {
				// No-op
			}
		};

		Assertions.assertThrows(IllegalStateException.class,
				() -> provider.submit(noop, "res", "non-existent-pool"));
	}

	@Test
	public void testSubmitWrapsRejectedExecutionExceptionInRejectedTaskException() {
		final ExecutorService rejectingExecutor = new RejectingExecutorService();
		TaskMasterProviderExecutorService provider = new TaskMasterProviderExecutorService() {
			@Override
			protected ExecutorService getPool(final String pool) {
				return rejectingExecutor;
			}
		};

		Runnable noop = new Runnable() {
			@Override
			public void run() {
				// No-op
			}
		};

		RejectedTaskException ex = Assertions.assertThrows(RejectedTaskException.class,
				() -> provider.submit(noop, "res", "busy-pool"));
		Assertions.assertTrue(ex.getMessage().contains("busy-pool"));
		Assertions.assertInstanceOf(RejectedExecutionException.class, ex.getCause());
	}

	// -------------------------------------------------------------------------
	// Shutdown
	// -------------------------------------------------------------------------
	@Test
	public void testShutdownAndShutdownNowTerminatePools() throws Exception {
		TaskMasterProviderExecutorService provider = new TaskMasterProviderExecutorService();
		ExecutorService pool = TaskMasterPoolUtil.getPool(null);
		Assertions.assertFalse(pool.isShutdown());

		provider.shutdown();
		Assertions.assertTrue(pool.isShutdown());
		Assertions.assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));

		// Re-acquire fresh pool and test shutdownNow() directly
		ExecutorService rebuilt = TaskMasterPoolUtil.getPool(null);
		Assertions.assertFalse(rebuilt.isShutdown());

		provider.shutdownNow();
		Assertions.assertTrue(rebuilt.isShutdown());
		Assertions.assertTrue(rebuilt.awaitTermination(5, TimeUnit.SECONDS));
	}

	/**
	 * Stub ExecutorService that always rejects task execution.
	 */
	private static class RejectingExecutorService extends AbstractExecutorService {

		@Override
		public void shutdown() {
			// No-op
		}

		@Override
		public List<Runnable> shutdownNow() {
			return null;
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
			throw new RejectedExecutionException("Queue capacity exceeded");
		}
	}

}
