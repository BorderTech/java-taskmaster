package com.github.bordertech.taskmaster.impl;

import com.github.bordertech.taskmaster.cache.CachingHelper;
import com.github.bordertech.taskmaster.exception.TaskMasterException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.cache.Cache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link TaskFutureWrapper}.
 */
public class TaskFutureWrapperTest {

	@AfterEach
	public void tearDown() {
		Cache<String, Future> cache = CachingHelper.getOrCreateCache(
				TaskMasterProperties.FUTURE_TASK_CACHE_NAME, String.class, Future.class);
		if (cache != null) {
			cache.clear();
		}
	}

	// -------------------------------------------------------------------------
	// get() and caching lifecycle
	// -------------------------------------------------------------------------
	@Test
	public void testGetSuccessAndRemovesFromBackingCache() throws Exception {
		CompletableFuture<String> backing = CompletableFuture.completedFuture("hello-world");
		TaskFutureWrapper<String> wrapper = new TaskFutureWrapper<>(backing);

		Assertions.assertTrue(wrapper.isDone());
		Assertions.assertFalse(wrapper.isCancelled());
		Assertions.assertEquals("hello-world", wrapper.get());

		// Subsequent get() calls return cached futureResult even after backing cache entry was removed
		Assertions.assertEquals("hello-world", wrapper.get());
		Assertions.assertTrue(wrapper.isDone());
	}

	@Test
	public void testGetWithTimeoutSuccess() throws Exception {
		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			Future<String> backing = executor.submit(new Callable<String>() {
				@Override
				public String call() throws Exception {
					Thread.sleep(50);
					return "timed-result";
				}
			});

			TaskFutureWrapper<String> wrapper = new TaskFutureWrapper<>(backing);
			String result = wrapper.get(5, TimeUnit.SECONDS);

			Assertions.assertEquals("timed-result", result);
			// Second call with timeout returns memoized futureResult
			Assertions.assertEquals("timed-result", wrapper.get(1, TimeUnit.MILLISECONDS));
		} finally {
			executor.shutdownNow();
		}
	}

	@Test
	public void testGetWithTimeoutThrowsTimeoutExceptionWhenNotReady() throws Exception {
		CountDownLatch releaseLatch = new CountDownLatch(1);
		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			Future<String> backing = executor.submit(new Callable<String>() {
				@Override
				public String call() throws Exception {
					releaseLatch.await(5, TimeUnit.SECONDS);
					return "delayed-result";
				}
			});

			TaskFutureWrapper<String> wrapper = new TaskFutureWrapper<>(backing);
			Assertions.assertFalse(wrapper.isDone());

			// First call times out without marking wrapper expired or completed
			Assertions.assertThrows(TimeoutException.class, () -> wrapper.get(30, TimeUnit.MILLISECONDS));

			// Once backing task completes, subsequent get() succeeds
			releaseLatch.countDown();
			Assertions.assertEquals("delayed-result", wrapper.get(5, TimeUnit.SECONDS));
		} finally {
			releaseLatch.countDown();
			executor.shutdownNow();
		}
	}

	@Test
	public void testGetPropagatesBackingExecutionException() {
		CompletableFuture<String> backing = new CompletableFuture<>();
		backing.completeExceptionally(new IllegalStateException("Task failed"));

		TaskFutureWrapper<String> wrapper = new TaskFutureWrapper<>(backing);

		ExecutionException ex = Assertions.assertThrows(ExecutionException.class, wrapper::get);
		Assertions.assertInstanceOf(IllegalStateException.class, ex.getCause());
		Assertions.assertEquals("Task failed", ex.getCause().getMessage());
	}

	@Test
	public void testGetWithTimeoutPropagatesBackingExecutionException() {
		CompletableFuture<String> backing = new CompletableFuture<>();
		backing.completeExceptionally(new IllegalStateException("Timed task failed"));

		TaskFutureWrapper<String> wrapper = new TaskFutureWrapper<>(backing);

		ExecutionException ex = Assertions.assertThrows(ExecutionException.class,
				() -> wrapper.get(1, TimeUnit.SECONDS));
		Assertions.assertInstanceOf(IllegalStateException.class, ex.getCause());
		Assertions.assertEquals("Timed task failed", ex.getCause().getMessage());
	}

	// -------------------------------------------------------------------------
	// Cancellation
	// -------------------------------------------------------------------------
	@Test
	public void testCancelDelegatesToBackingFuture() {
		CompletableFuture<String> backing = new CompletableFuture<>();
		TaskFutureWrapper<String> wrapper = new TaskFutureWrapper<>(backing);

		Assertions.assertFalse(wrapper.isCancelled());
		Assertions.assertTrue(wrapper.cancel(true));
		Assertions.assertTrue(wrapper.isCancelled());
		Assertions.assertTrue(backing.isCancelled());
		Assertions.assertTrue(wrapper.isDone());
	}

	// -------------------------------------------------------------------------
	// Cache expiry / eviction handling
	// -------------------------------------------------------------------------
	@Test
	public void testGetThrowsExecutionExceptionWhenEvictedFromBackingCache() {
		CompletableFuture<String> backing = new CompletableFuture<>();
		TaskFutureWrapper<String> wrapper = new TaskFutureWrapper<>(backing);

		// Simulate cache expiry or eviction before get() is called
		Cache<String, Future> cache = CachingHelper.getOrCreateCache(
				TaskMasterProperties.FUTURE_TASK_CACHE_NAME, String.class, Future.class);
		cache.clear();

		ExecutionException firstEx = Assertions.assertThrows(ExecutionException.class, wrapper::get);
		Assertions.assertInstanceOf(TaskMasterException.class, firstEx.getCause());
		Assertions.assertTrue(firstEx.getCause().getMessage().contains("expired"));

		// Repeated get() and get(timeout, unit) also throw ExecutionException(TaskMasterException)
		ExecutionException secondEx = Assertions.assertThrows(ExecutionException.class, wrapper::get);
		Assertions.assertInstanceOf(TaskMasterException.class, secondEx.getCause());

		ExecutionException timedEx = Assertions.assertThrows(ExecutionException.class,
				() -> wrapper.get(1, TimeUnit.SECONDS));
		Assertions.assertInstanceOf(TaskMasterException.class, timedEx.getCause());
	}

	// -------------------------------------------------------------------------
	// Serialization (core purpose: wrapping non-serializable Future)
	// -------------------------------------------------------------------------
	@Test
	public void testSerializationRoundTripWhileInProgressAndAfterCompletion() throws Exception {
		CompletableFuture<String> backing = new CompletableFuture<>();
		TaskFutureWrapper<String> original = new TaskFutureWrapper<>(backing);

		// Serialize while backing Future is still running (CompletableFuture itself is not Serializable)
		TaskFutureWrapper<?> deserialized = serializeAndDeserialize(original);
		Assertions.assertFalse(deserialized.isDone());

		// Complete backing Future and retrieve via deserialized wrapper
		backing.complete("across-session-result");
		Assertions.assertTrue(deserialized.isDone());
		Assertions.assertEquals("across-session-result", deserialized.get());

		// Serialize again after completion (now holds local TaskFutureResult even though cache entry was removed)
		TaskFutureWrapper<?> deserializedAfterDone = serializeAndDeserialize(deserialized);
		Assertions.assertTrue(deserializedAfterDone.isDone());
		Assertions.assertEquals("across-session-result", deserializedAfterDone.get());
	}

	private static TaskFutureWrapper<?> serializeAndDeserialize(final TaskFutureWrapper<?> object) throws Exception {
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
			oos.writeObject(object);
		}
		try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
			return TaskFutureWrapper.class.cast(ois.readObject());
		}
	}

}
