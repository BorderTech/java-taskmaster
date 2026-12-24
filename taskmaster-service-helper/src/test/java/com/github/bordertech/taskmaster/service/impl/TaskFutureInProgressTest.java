package com.github.bordertech.taskmaster.service.impl;

import com.github.bordertech.taskmaster.cache.CachingHelper;
import com.github.bordertech.taskmaster.service.ResultHolder;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.cache.Cache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link TaskFutureInProgress}.
 */
public class TaskFutureInProgressTest {

	private static final String RESULT_CACHE_NAME = "test-future-inprogress-result-cache";
	private static final String IN_PROGRESS_CACHE_NAME = "test-future-inprogress-tracking-cache";
	private static final String CACHE_KEY = "result-key-1";
	private static final String IN_PROGRESS_KEY = "inprogress-key-1";

	private Cache<String, ResultHolder> resultCache;
	private Cache<String, Boolean> inProgressCache;

	@BeforeEach
	public void setUp() {
		resultCache = CachingHelper.getOrCreateCache(RESULT_CACHE_NAME, String.class, ResultHolder.class);
		inProgressCache = CachingHelper.getOrCreateCache(IN_PROGRESS_CACHE_NAME, String.class, Boolean.class);
		resultCache.clear();
		inProgressCache.clear();
	}

	@AfterEach
	public void tearDown() {
		if (resultCache != null) {
			resultCache.clear();
		}
		if (inProgressCache != null) {
			inProgressCache.clear();
		}
	}

	// -------------------------------------------------------------------------
	// Constructor validation
	// -------------------------------------------------------------------------
	@Test
	public void testConstructorNullCache() {
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> new TaskFutureInProgress<String, String>(null, CACHE_KEY, inProgressCache, IN_PROGRESS_KEY));
	}

	@Test
	public void testConstructorNullCacheKey() {
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> new TaskFutureInProgress<String, String>(resultCache, null, inProgressCache, IN_PROGRESS_KEY));
	}

	@Test
	public void testConstructorNullInProgressCache() {
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> new TaskFutureInProgress<String, String>(resultCache, CACHE_KEY, null, IN_PROGRESS_KEY));
	}

	@Test
	public void testConstructorNullInProgressKey() {
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> new TaskFutureInProgress<String, String>(resultCache, CACHE_KEY, inProgressCache, null));
	}

	// -------------------------------------------------------------------------
	// Cancel / state checks
	// -------------------------------------------------------------------------
	@Test
	public void testCancelAndIsCancelledAlwaysFalse() {
		TaskFutureInProgress<String, String> future = new TaskFutureInProgress<>(resultCache, CACHE_KEY, inProgressCache, IN_PROGRESS_KEY);
		Assertions.assertFalse(future.cancel(true));
		Assertions.assertFalse(future.cancel(false));
		Assertions.assertFalse(future.isCancelled());
	}

	@Test
	public void testIsDoneLifecycle() {
		inProgressCache.put(IN_PROGRESS_KEY, Boolean.TRUE);
		TaskFutureInProgress<String, String> future = new TaskFutureInProgress<>(resultCache, CACHE_KEY, inProgressCache, IN_PROGRESS_KEY);

		// Not in result cache yet
		Assertions.assertFalse(future.isDone());

		// Populate result cache -> isDone becomes true
		ResultHolder<String, String> expected = ResultHolderDefault.success("criteria", "done-value");
		resultCache.put(CACHE_KEY, expected);
		Assertions.assertTrue(future.isDone());
	}

	// -------------------------------------------------------------------------
	// get() and get(timeout, unit)
	// -------------------------------------------------------------------------
	@Test
	public void testGetImmediateWhenResultAlreadyCached() throws Exception {
		ResultHolder<String, String> expected = ResultHolderDefault.success("criteria", "cached-value");
		resultCache.put(CACHE_KEY, expected);

		TaskFutureInProgress<String, String> future = new TaskFutureInProgress<>(resultCache, CACHE_KEY, inProgressCache, IN_PROGRESS_KEY);
		ResultHolder<String, String> actual = future.get();

		Assertions.assertEquals("cached-value", actual.getResult());
		// Subsequent calls return cached local field even if cache is cleared
		resultCache.clear();
		Assertions.assertSame(actual, future.get());
	}

	@Test
	public void testGetWaitsUntilResultPopulatedInCache() throws Exception {
		inProgressCache.put(IN_PROGRESS_KEY, Boolean.TRUE);
		TaskFutureInProgress<String, String> future = new TaskFutureInProgress<>(resultCache, CACHE_KEY, inProgressCache, IN_PROGRESS_KEY);

		ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
		try {
			scheduler.schedule(() -> {
				resultCache.put(CACHE_KEY, ResultHolderDefault.success("criteria", "async-value"));
				inProgressCache.remove(IN_PROGRESS_KEY);
			}, 150, TimeUnit.MILLISECONDS);

			ResultHolder<String, String> actual = future.get();
			Assertions.assertTrue(actual.isSuccess());
			Assertions.assertEquals("async-value", actual.getResult());
			Assertions.assertTrue(future.isDone());
		} finally {
			scheduler.shutdownNow();
		}
	}

	@Test
	public void testGetWithTimeoutDelegatesToGet() throws Exception {
		inProgressCache.put(IN_PROGRESS_KEY, Boolean.TRUE);
		TaskFutureInProgress<String, String> future = new TaskFutureInProgress<>(resultCache, CACHE_KEY, inProgressCache, IN_PROGRESS_KEY);

		ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
		try {
			scheduler.schedule(() -> {
				resultCache.put(CACHE_KEY, ResultHolderDefault.success("criteria", "timeout-delegated-value"));
				inProgressCache.remove(IN_PROGRESS_KEY);
			}, 150, TimeUnit.MILLISECONDS);

			ResultHolder<String, String> actual = future.get(1, TimeUnit.MILLISECONDS);
			Assertions.assertEquals("timeout-delegated-value", actual.getResult());
		} finally {
			scheduler.shutdownNow();
		}
	}

	@Test
	public void testGetThrowsExecutionExceptionWhenInProgressFlagRemovedWithoutResult() {
		// In-progress flag is absent and result cache is empty
		TaskFutureInProgress<String, String> future = new TaskFutureInProgress<>(resultCache, CACHE_KEY, inProgressCache, IN_PROGRESS_KEY);

		ExecutionException firstEx = Assertions.assertThrows(ExecutionException.class, future::get);
		Assertions.assertInstanceOf(IllegalStateException.class, firstEx.getCause());
		Assertions.assertTrue(future.isDone());

		// Subsequent get() calls immediately throw ExecutionException via completedWithoutResult flag
		ExecutionException secondEx = Assertions.assertThrows(ExecutionException.class, future::get);
		Assertions.assertInstanceOf(IllegalStateException.class, secondEx.getCause());
	}

	@Test
	public void testGetHandlesRaceWhereResultPopulatedRightAsInProgressCleared() throws Exception {
		// Simulate the exact race condition: in-progress key already removed, but result cache has the value
		inProgressCache.remove(IN_PROGRESS_KEY);
		resultCache.put(CACHE_KEY, ResultHolderDefault.success("criteria", "race-safe-value"));

		TaskFutureInProgress<String, String> future = new TaskFutureInProgress<>(resultCache, CACHE_KEY, inProgressCache, IN_PROGRESS_KEY);
		ResultHolder<String, String> actual = future.get();

		Assertions.assertEquals("race-safe-value", actual.getResult());
	}

	@Test
	public void testGetPropagatesInterruptedException() throws Exception {
		inProgressCache.put(IN_PROGRESS_KEY, Boolean.TRUE);
		TaskFutureInProgress<String, String> future = new TaskFutureInProgress<>(resultCache, CACHE_KEY, inProgressCache, IN_PROGRESS_KEY);

		AtomicBoolean interruptedThrown = new AtomicBoolean(false);
		Thread waiter = new Thread(() -> {
			try {
				future.get();
			} catch (InterruptedException e) {
				interruptedThrown.set(true);
				Thread.currentThread().interrupt();
			} catch (ExecutionException e) {
				Assertions.fail("Unexpected ExecutionException", e);
			}
		});

		waiter.start();
		Thread.sleep(50);
		waiter.interrupt();
		waiter.join(2000);

		Assertions.assertTrue(interruptedThrown.get(), "Expected InterruptedException when thread interrupted during sleep");
	}

	// -------------------------------------------------------------------------
	// Serialization / transient cache recovery
	// -------------------------------------------------------------------------
	@Test
	public void testSerializationRestoresTransientCaches() throws Exception {
		inProgressCache.put(IN_PROGRESS_KEY, Boolean.TRUE);
		TaskFutureInProgress<String, String> original = new TaskFutureInProgress<>(resultCache, CACHE_KEY, inProgressCache, IN_PROGRESS_KEY);

		// Round-trip through Java serialization so transient Cache fields become null
		TaskFutureInProgress<String, String> deserialized = serializeAndDeserialize(original);

		Assertions.assertFalse(deserialized.isDone());

		ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
		try {
			scheduler.schedule(() -> {
				resultCache.put(CACHE_KEY, ResultHolderDefault.success("criteria", "post-serialization-value"));
				inProgressCache.remove(IN_PROGRESS_KEY);
			}, 150, TimeUnit.MILLISECONDS);

			ResultHolder<String, String> actual = deserialized.get();
			Assertions.assertEquals("post-serialization-value", actual.getResult());
			Assertions.assertTrue(deserialized.isDone());
		} finally {
			scheduler.shutdownNow();
		}
	}

	private static <T> T serializeAndDeserialize(final T object) throws Exception {
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
			oos.writeObject(object);
		}
		try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
			Object deserialized = ois.readObject();
			return (T) deserialized;
		}
	}
}
