package com.github.bordertech.taskmaster.service.impl;

import com.github.bordertech.taskmaster.TaskFuture;
import com.github.bordertech.taskmaster.cache.CachingHelper;
import com.github.bordertech.taskmaster.impl.TaskFutureResult;
import com.github.bordertech.taskmaster.service.ResultHolder;
import com.github.bordertech.taskmaster.service.ServiceAction;
import com.github.bordertech.taskmaster.service.exception.RejectedServiceException;
import com.github.bordertech.taskmaster.service.exception.ServiceException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.cache.Cache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ServiceHelperProviderDefault}.
 */
public class ServiceHelperProviderDefaultTest {

	private static final String RESULT_CACHE_NAME = "test-service-result-cache";
	private static final String IN_PROGRESS_CACHE_NAME = "test-service-inprogress-cache";
	private static final String CACHE_KEY = "key-1";
	private static final String TEST_POOL = "default";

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
	// invokeSync (uncached)
	// -------------------------------------------------------------------------
	@Test
	public void testInvokeSyncNullAction() {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		Assertions.assertThrows(IllegalArgumentException.class, () -> provider.invokeSync("criteria", null));
	}

	@Test
	public void testInvokeSyncSuccess() throws ServiceException {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		ResultHolder<String, String> holder = provider.invokeSync("abc", criteria -> criteria.toUpperCase());

		Assertions.assertTrue(holder.isSuccess());
		Assertions.assertFalse(holder.isFailure());
		Assertions.assertEquals("abc", holder.getMetaData());
		Assertions.assertEquals("ABC", holder.getResult());
		Assertions.assertNull(holder.getException());
	}

	@Test
	public void testInvokeSyncFailure() throws ServiceException {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		ResultHolder<String, String> holder = provider.invokeSync("abc", criteria -> {
			throw new ServiceException("Service failed");
		});

		Assertions.assertFalse(holder.isSuccess());
		Assertions.assertTrue(holder.isFailure());
		Assertions.assertEquals("abc", holder.getMetaData());
		Assertions.assertNull(holder.getResult());
		Assertions.assertNotNull(holder.getException());
		Assertions.assertEquals("Service failed", holder.getException().getMessage());
	}

	// -------------------------------------------------------------------------
	// invokeSync (cached)
	// -------------------------------------------------------------------------
	@Test
	public void testInvokeSyncCachedNullCache() {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> provider.invokeSync("abc", criteria -> "OK", null, CACHE_KEY, true));
	}

	@Test
	public void testInvokeSyncCachedNullCacheKey() {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> provider.invokeSync("abc", criteria -> "OK", resultCache, null, true));
	}

	@Test
	public void testInvokeSyncCachedCacheMissThenHit() throws ServiceException {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		AtomicInteger callCount = new AtomicInteger(0);
		ServiceAction<String, String> action = criteria -> {
			callCount.incrementAndGet();
			return "resp-" + criteria;
		};

		// First call: cache miss -> invokes action and caches result
		ResultHolder<String, String> first = provider.invokeSync("1", action, resultCache, CACHE_KEY, true);
		Assertions.assertEquals("resp-1", first.getResult());
		Assertions.assertEquals(1, callCount.get());
		Assertions.assertNotNull(resultCache.get(CACHE_KEY));

		// Second call: cache hit -> returns cached result without calling action
		ResultHolder<String, String> second = provider.invokeSync("1", action, resultCache, CACHE_KEY, true);
		Assertions.assertEquals("resp-1", second.getResult());
		Assertions.assertEquals(1, callCount.get());
	}

	@Test
	public void testInvokeSyncCachedFailureNotCachedWhenFlagFalse() throws ServiceException {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		AtomicInteger callCount = new AtomicInteger(0);

		ServiceAction<String, String> failingAction = criteria -> {
			callCount.incrementAndGet();
			throw new ServiceException("Boom");
		};

		ResultHolder<String, String> first = provider.invokeSync("1", failingAction, resultCache, CACHE_KEY, false);
		Assertions.assertTrue(first.isFailure());
		Assertions.assertNull(resultCache.get(CACHE_KEY));

		// Second call should re-execute action
		ResultHolder<String, String> second = provider.invokeSync("1", failingAction, resultCache, CACHE_KEY, false);
		Assertions.assertTrue(second.isFailure());
		Assertions.assertEquals(2, callCount.get());
	}

	@Test
	public void testInvokeSyncCachedFailureCachedWhenFlagTrue() throws ServiceException {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		AtomicInteger callCount = new AtomicInteger(0);

		ServiceAction<String, String> failingAction = criteria -> {
			callCount.incrementAndGet();
			throw new ServiceException("Boom");
		};

		ResultHolder<String, String> first = provider.invokeSync("1", failingAction, resultCache, CACHE_KEY, true);
		Assertions.assertTrue(first.isFailure());
		Assertions.assertNotNull(resultCache.get(CACHE_KEY));

		// Second call should return cached failure without re-running action
		ResultHolder<String, String> second = provider.invokeSync("1", failingAction, resultCache, CACHE_KEY, true);
		Assertions.assertTrue(second.isFailure());
		Assertions.assertEquals(1, callCount.get());
	}

	@Test
	public void testInvokeSyncCachedInvalidatesPreExistingFailureWhenCacheExceptionFalse() throws ServiceException {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		resultCache.put(CACHE_KEY, ResultHolderDefault.failure("1", new ServiceException("Old failure")));

		ResultHolder<String, String> result = provider.invokeSync("1", criteria -> "Recovered", resultCache, CACHE_KEY, false);
		Assertions.assertTrue(result.isSuccess());
		Assertions.assertEquals("Recovered", result.getResult());
		Assertions.assertEquals("Recovered", resultCache.get(CACHE_KEY).getResult());
	}

	// -------------------------------------------------------------------------
	// submitAsync (uncached)
	// -------------------------------------------------------------------------
	@Test
	public void testSubmitAsyncNullAction() {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		Assertions.assertThrows(IllegalArgumentException.class, () -> provider.submitAsync("abc", null, TEST_POOL));
	}

	@Test
	public void testSubmitAsyncSuccess() throws Exception {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		TaskFuture<ResultHolder<String, String>> future = provider.submitAsync("hello", criteria -> criteria + " world", TEST_POOL);

		ResultHolder<String, String> holder = future.get(5, TimeUnit.SECONDS);
		Assertions.assertTrue(holder.isSuccess());
		Assertions.assertEquals("hello world", holder.getResult());
	}

	@Test
	public void testSubmitAsyncRejectedPoolThrowsRejectedServiceException() {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		Assertions.assertThrows(RejectedServiceException.class,
				() -> provider.submitAsync("hello", criteria -> criteria, "non-existent-pool-name"));
	}

	// -------------------------------------------------------------------------
	// submitAsync (cached + in-progress deduplication)
	// -------------------------------------------------------------------------
	@Test
	public void testSubmitAsyncCachedNullAction() {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> provider.submitAsync("abc", null, TEST_POOL, resultCache, CACHE_KEY, true));
	}

	@Test
	public void testSubmitAsyncCachedReturnsImmediateFutureOnCacheHit() throws Exception {
		ServiceHelperProviderDefault provider = new ServiceHelperProviderDefault();
		resultCache.put(CACHE_KEY, ResultHolderDefault.success("abc", "cached-value"));

		AtomicInteger callCount = new AtomicInteger(0);
		TaskFuture<ResultHolder<String, String>> future = provider.submitAsync(
				"abc",
				criteria -> {
					callCount.incrementAndGet();
					return "fresh-value";
				},
				TEST_POOL,
				resultCache,
				CACHE_KEY,
				true);

		Assertions.assertInstanceOf(TaskFutureResult.class, future);
		Assertions.assertTrue(future.isDone());
		Assertions.assertEquals("cached-value", future.get().getResult());
		Assertions.assertEquals(0, callCount.get());
	}

	@Test
	public void testSubmitAsyncCachedPopulatesCacheAndClearsInProgressFlag() throws Exception {
		TestableProvider provider = new TestableProvider(true, inProgressCache);
		TaskFuture<ResultHolder<String, String>> future = provider.submitAsync(
				"abc",
				criteria -> "computed",
				TEST_POOL,
				resultCache,
				CACHE_KEY,
				false);
		ResultHolder<String, String> holder = future.get(5, TimeUnit.SECONDS);
		Assertions.assertTrue(holder.isSuccess());
		Assertions.assertEquals("computed", holder.getResult());
		Assertions.assertNotNull(resultCache.get(CACHE_KEY));
		Assertions.assertFalse(inProgressCache.containsKey(RESULT_CACHE_NAME + "-" + CACHE_KEY));
	}

	@Test
	public void testSubmitAsyncCachedReturnsSerializableTaskFutureInProgressWhenAlreadyRunning() throws Exception {
		TestableProvider provider = new TestableProvider(true, inProgressCache);
		CountDownLatch startedLatch = new CountDownLatch(1);
		CountDownLatch releaseLatch = new CountDownLatch(1);
		AtomicInteger executionCount = new AtomicInteger(0);
		ServiceAction<String, String> slowAction = criteria -> {
			executionCount.incrementAndGet();
			startedLatch.countDown();
			Assertions.assertTrue(releaseLatch.await(5, TimeUnit.SECONDS), "Timed out waiting for release");
			return "shared-result";
		};
		// 1. Submit first async task and wait until it marks itself in-progress
		TaskFuture<ResultHolder<String, String>> firstFuture = provider.submitAsync("abc", slowAction, TEST_POOL, resultCache, CACHE_KEY, true);
		Assertions.assertTrue(startedLatch.await(5, TimeUnit.SECONDS));
		// 2. Submit second async task with same cache + key while first is still running
		TaskFuture<ResultHolder<String, String>> secondFuture = provider.submitAsync("abc", slowAction, TEST_POOL, resultCache, CACHE_KEY, true);
		Assertions.assertInstanceOf(TaskFutureInProgress.class, secondFuture);
		// 3. Serialize and deserialize secondFuture to verify transient cache recovery across sessions
		TaskFuture<ResultHolder<String, String>> deserializedFuture = serializeAndDeserialize(secondFuture);
		// 4. Allow first task to finish
		releaseLatch.countDown();
		ResultHolder<String, String> firstResult = firstFuture.get(5, TimeUnit.SECONDS);
		ResultHolder<String, String> secondResult = deserializedFuture.get(5, TimeUnit.SECONDS);
		Assertions.assertEquals("shared-result", firstResult.getResult());
		Assertions.assertEquals("shared-result", secondResult.getResult());
		Assertions.assertEquals(1, executionCount.get(), "Action should only have executed once");
		Assertions.assertFalse(inProgressCache.containsKey(RESULT_CACHE_NAME + "-" + CACHE_KEY), "In-progress flag should be cleared after completion");
	}

	@Test
	public void testSubmitAsyncCachedFailureWithInProgressEnabledCachesFailureAndClearsFlag() throws Exception {
		TestableProvider provider = new TestableProvider(true, inProgressCache);
		TaskFuture<ResultHolder<String, String>> future = provider.submitAsync(
				"abc",
				criteria -> {
					throw new ServiceException("Async boom");
				},
				TEST_POOL,
				resultCache,
				CACHE_KEY,
				false);
		ResultHolder<String, String> holder = future.get(5, TimeUnit.SECONDS);
		Assertions.assertTrue(holder.isFailure());
		Assertions.assertEquals("Async boom", holder.getException().getMessage());
		// When inProgressEnabled is true, failure is cached so waiting TaskFutureInProgress callers receive it
		Assertions.assertNotNull(resultCache.get(CACHE_KEY));
		Assertions.assertFalse(inProgressCache.containsKey(RESULT_CACHE_NAME + "-" + CACHE_KEY));
	}

	@Test
	public void testSubmitAsyncCachedFailureWithInProgressDisabledAndCacheExceptionFalse() throws Exception {
		TestableProvider provider = new TestableProvider(false, null);
		TaskFuture<ResultHolder<String, String>> future = provider.submitAsync(
				"abc",
				criteria -> {
					throw new ServiceException("Async boom");
				},
				TEST_POOL,
				resultCache,
				CACHE_KEY,
				false);
		ResultHolder<String, String> holder = future.get(5, TimeUnit.SECONDS);
		Assertions.assertTrue(holder.isFailure());
		// Should NOT be put into cache when both inProgressEnabled and cacheException are false
		Assertions.assertNull(resultCache.get(CACHE_KEY));
	}

	private static <T> T serializeAndDeserialize(final T object) throws Exception {
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
			oos.writeObject(object);
		}
		try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
			return (T) ois.readObject();
		}
	}

	/**
	 * Test subclass allowing deterministic control over in-progress tracking flag and cache.
	 */
	private static class TestableProvider extends ServiceHelperProviderDefault {

		private final boolean inProgressEnabled;
		private final Cache<String, Boolean> customInProgressCache;

		TestableProvider(final boolean inProgressEnabled, final Cache<String, Boolean> customInProgressCache) {
			this.inProgressEnabled = inProgressEnabled;
			this.customInProgressCache = customInProgressCache;
		}

		@Override
		protected boolean isInProgressEnabled() {
			return inProgressEnabled;
		}

		@Override
		protected Cache<String, Boolean> getInProgressCache() {
			return customInProgressCache;
		}
	}
}
