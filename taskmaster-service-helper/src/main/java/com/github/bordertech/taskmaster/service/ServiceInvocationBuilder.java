package com.github.bordertech.taskmaster.service;

import com.github.bordertech.taskmaster.TaskFuture;
import com.github.bordertech.taskmaster.service.exception.RejectedServiceException;
import com.github.bordertech.taskmaster.service.exception.ServiceException;
import java.io.Serializable;
import javax.cache.Cache;

/**
 * Builder to help configure and invoke service calls.
 *
 * @param <S> the criteria type
 * @param <T> the service response
 */
public final class ServiceInvocationBuilder<S extends Serializable, T extends Serializable> {

	private final ServiceHelperProvider provider;
	private final ServiceAction<S, T> action;
	private final S criteria;
	private String pool;
	private Cache<String, ResultHolder> cache;
	private String cacheKey;
	private boolean cacheException;

	/**
	 * @param provider the ServiceHelperProvider instance
	 * @param criteria the criteria or null if no criteria
	 * @param action the service action
	 */
	ServiceInvocationBuilder(final ServiceHelperProvider provider, final S criteria, final ServiceAction<S, T> action) {
		if (provider == null) {
			throw new IllegalArgumentException("Provider must be provided.");
		}
		if (action == null) {
			throw new IllegalArgumentException("Action must be provided.");
		}
		this.provider = provider;
		this.criteria = criteria;
		this.action = action;
	}

	/**
	 * Override default thread pool for async service calls.
	 *
	 * @param pool the thread pool or null for default pool
	 * @return the builder instance
	 */
	public ServiceInvocationBuilder<S, T> pool(final String pool) {
		this.pool = pool;
		return this;
	}

	/**
	 * Provide a cache for the service result to be held in.
	 *
	 * @param cache the result holder cache
	 * @param cacheKey the key for the result holder
	 * @return the builder instance
	 */
	public ServiceInvocationBuilder<S, T> cache(final Cache<String, ResultHolder> cache, final String cacheKey) {
		this.cache = cache;
		this.cacheKey = cacheKey;
		return this;
	}

	/**
	 * When a cache is provided this will also cache service exceptions.
	 * <p>
	 * Defaults to not caching exceptions.
	 * </p>
	 *
	 * @return the builder instance
	 */
	public ServiceInvocationBuilder<S, T> cacheException() {
		this.cacheException = true;
		return this;
	}

	/**
	 * Submit an async service call.
	 * <p>
	 * Defaults to no cache unless provided.
	 * </p>
	 *
	 * @return the task future to check the async process status
	 * @throws ServiceException exception processing the service call
	 * @throws RejectedServiceException if the task cannot be scheduled for execution
	 */
	public TaskFuture<ResultHolder<S, T>> submitAsync() throws ServiceException, RejectedServiceException {
		validateCacheConfig();
		if (cache != null) {
			return provider.submitAsync(criteria, action, pool, cache, cacheKey, cacheException);
		}
		return provider.submitAsync(criteria, action, pool);
	}

	/**
	 * Invoke a sync service call.
	 * <p>
	 * Defaults to no cache unless provided.
	 * </p>
	 *
	 * @return the service call result
	 * @throws ServiceException exception processing the service call
	 */
	public ResultHolder<S, T> invokeSync() throws ServiceException {
		validateCacheConfig();
		if (cache != null) {
			return provider.invokeSync(criteria, action, cache, cacheKey, cacheException);
		}
		return provider.invokeSync(criteria, action);
	}

	private void validateCacheConfig() {
		if (cache != null && (cacheKey == null || cacheKey.isEmpty())) {
			throw new IllegalArgumentException("cacheKey must be provided when cache is set");
		}
	}
}
