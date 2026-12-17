package com.github.bordertech.taskmaster.impl;

import com.github.bordertech.taskmaster.TaskFuture;
import com.github.bordertech.taskmaster.cache.CachingHelper;
import com.github.bordertech.taskmaster.exception.TaskMasterException;
import java.io.Serializable;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.cache.Cache;
import javax.cache.configuration.MutableConfiguration;
import javax.cache.expiry.AccessedExpiryPolicy;
import javax.cache.expiry.Duration;

/**
 * Uses a cache to wrap the future allowing the cache key reference to be serializable.
 *
 * @param <T> the future get type
 * @author Jonathan Austin
 * @since 1.0.0
 */
public class TaskFutureWrapper<T extends Serializable> implements TaskFuture<T> {

	private static final Cache<String, Future> CACHE;

	private final String id = UUID.randomUUID().toString();

	private TaskFutureResult<T> futureResult;
	private boolean expired;

	static {

		String cacheName = TaskMasterProperties.FUTURE_TASK_CACHE_NAME;
		Duration duration = TaskMasterProperties.getFutureTaskCacheDuration();

		// Setup cache config
		MutableConfiguration<String, Future> config = new MutableConfiguration<>();
		config.setTypes(String.class, Future.class);
		config.setExpiryPolicyFactory(AccessedExpiryPolicy.factoryOf(duration));
		// No need to serialize the result (Future is not serializable)
		config.setStoreByValue(false);

		// Create Cache
		CACHE = CachingHelper.getOrCreateCache(cacheName, String.class, Future.class, config);
	}

	/**
	 * @param future the backing future
	 */
	public TaskFutureWrapper(final Future<T> future) {
		CACHE.put(id, future);
	}

	@Override
	public boolean cancel(final boolean mayInterruptIfRunning) {
		return getFuture().cancel(mayInterruptIfRunning);
	}

	@Override
	public boolean isCancelled() {
		return getFuture().isCancelled();
	}

	@Override
	public boolean isDone() {
		return getFuture().isDone();
	}

	@Override
	public T get() throws InterruptedException, ExecutionException {
		// Get backing future
		Future<T> future = getFuture();
		// Check expired
		if (expired) {
			throw new ExecutionException(new TaskMasterException("Error processing future as expired from the backing cache."));
		}
		// Check already have result
		if (futureResult != null) {
			return futureResult.get();
		}

		// Call backing future
		T result = future.get();
		// Save result
		futureResult = new TaskFutureResult<>(result);
		// No longer need future in cache
		CACHE.remove(id);

		return result;
	}

	@Override
	public T get(final long timeout, final TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
		// Get backing future
		Future<T> future = getFuture();
		// Check expired
		if (expired) {
			throw new ExecutionException(new TaskMasterException("Error processing future as expired from the backing cache."));
		}
		// Check already have result
		if (futureResult != null) {
			return futureResult.get();
		}

		// Call backing future
		T result = future.get(timeout, unit);
		// Save result
		futureResult = new TaskFutureResult<>(result);
		// No longer need future in cache
		CACHE.remove(id);

		return result;
	}

	/**
	 * @return the future object from the cache or already have the local result
	 */
	protected final Future<T> getFuture() {
		// Check already have result
		if (futureResult != null) {
			return futureResult;
		}
		// Retrieve from cache
		Future<T> future = CACHE.get(id);
		if (future == null) {
			// Future has expired or been removed from the cache
			futureResult = new TaskFutureResult<>(null);
			expired = true;
			return futureResult;
		}
		return future;
	}

}
