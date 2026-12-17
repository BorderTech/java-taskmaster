package com.github.bordertech.taskmaster.service.impl;

import com.github.bordertech.taskmaster.TaskFuture;
import com.github.bordertech.taskmaster.cache.CachingHelper;
import com.github.bordertech.taskmaster.service.ResultHolder;
import java.io.Serializable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.cache.Cache;

/**
 * Task Future that waits for the result to be in the cache as another task is already processing the service request.
 *
 * @param <S> the meta type
 * @param <T> the result type
 */
public class TaskFutureInProgress<S extends Serializable, T extends Serializable> implements TaskFuture<ResultHolder<S, T>> {

	private static final long MIN_POLLING_INTERVAL_MS = 100L;

	// Cache instances are transient as TaskFuture needs to be Serializable
	private transient Cache<String, ResultHolder> cache;
	private final String cacheName;
	private final String cacheKey;

	private transient Cache<String, Boolean> inProgressCache;
	private final String inProgressCacheName;
	private final String inProgressKey;

	private ResultHolder<S, T> result;
	private boolean completedWithoutResult;

	/**
	 * A Task future for in progress service calls that checks the in-progress and result cache.
	 *
	 * @param cache the result holder cache
	 * @param cacheKey the cache key
	 * @param inProgressCache the in-progress tracking cache
	 * @param inProgressKey the in-progress cache key
	 */
	public TaskFutureInProgress(final Cache<String, ResultHolder> cache, final String cacheKey, final Cache<String, Boolean> inProgressCache, final String inProgressKey) {
		if (cache == null) {
			throw new IllegalArgumentException("A cache must be provided.");
		}
		if (cacheKey == null) {
			throw new IllegalArgumentException("A cache key must be provided.");
		}
		if (inProgressCache == null) {
			throw new IllegalArgumentException("A inprogress cache must be provided.");
		}
		if (inProgressKey == null) {
			throw new IllegalArgumentException("A inprogress cache key must be provided.");
		}
		this.cache = cache;
		this.cacheName = cache.getName();
		this.cacheKey = cacheKey;
		this.inProgressCache = inProgressCache;
		this.inProgressCacheName = inProgressCache.getName();
		this.inProgressKey = inProgressKey;
	}

	@Override
	public boolean cancel(final boolean mayInterruptIfRunning) {
		return false;
	}

	@Override
	public boolean isCancelled() {
		return false;
	}

	@Override
	public boolean isDone() {
		return completedWithoutResult || checkResult() != null;
	}

	@Override
	public ResultHolder<S, T> get() throws InterruptedException, ExecutionException {

		// Check expired
		if (completedWithoutResult) {
			throw new ExecutionException(new IllegalStateException("Task finished without populating cache for key [" + cacheKey + "]."));
		}

		// Check have result
		if (result != null) {
			return result;
		}

		long interval = Math.max(MIN_POLLING_INTERVAL_MS, ServiceHelperProperties.getInProgressPollingInterval());

		// Process until have result or inProgress has expired
		while (true) {

			// Check the result cache first to avoid race with in-progress cleanup
			if (checkResult() != null) {
				return result;
			}

			// If in-progress tracking flag is gone, re-check cache once before failing
			if (!isStillInProgress()) {
				if (checkResult() != null) {
					return result;
				}
				completedWithoutResult = true;
				throw new ExecutionException(new IllegalStateException("Task finished without populating cache for key [" + cacheKey + "]."));
			}

			// Sleep
			Thread.sleep(interval);
		}
	}

	@Override
	public ResultHolder<S, T> get(final long timeout, final TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
		// Ignore timeout and process same as get
		return get();
	}

	/**
	 * @return the result holder cache
	 */
	protected Cache<String, ResultHolder> getCache() {
		if (cache == null) {
			// Need to reinstate the cache instance as must have been serialized
			// Assumes the cache is already setup and configured so no duration specified
			cache = CachingHelper.getOrCreateCache(cacheName, String.class, ResultHolder.class);
		}
		return cache;
	}

	/**
	 * @return the in-progress cache
	 */
	protected Cache<String, Boolean> getInProgressCache() {
		if (inProgressCache == null) {
			inProgressCache = CachingHelper.getOrCreateCache(inProgressCacheName, String.class, Boolean.class, ServiceHelperProperties.getInProgressCacheDuration());
		}
		return inProgressCache;
	}

	/**
	 * @return true if service call still in progress, otherwise false
	 */
	protected boolean isStillInProgress() {
		return getInProgressCache().containsKey(inProgressKey);
	}

	/**
	 * @return the service call result or null
	 */
	protected ResultHolder<S, T> checkResult() {
		// Check already have result
		if (result != null) {
			return result;
		}
		// Check cache
		ResultHolder<S, T> cached = (ResultHolder<S, T>) getCache().get(cacheKey);
		if (cached != null) {
			result = cached;
		}
		return cached;
	}

}
