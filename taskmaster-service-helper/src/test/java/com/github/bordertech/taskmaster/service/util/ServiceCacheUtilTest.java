package com.github.bordertech.taskmaster.service.util;

import com.github.bordertech.taskmaster.service.ResultHolder;
import com.github.bordertech.taskmaster.service.impl.ResultHolderDefault;
import com.github.bordertech.taskmaster.service.impl.ServiceHelperProperties;
import java.util.concurrent.TimeUnit;
import javax.cache.Cache;
import javax.cache.expiry.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ServiceCacheUtil}.
 */
public class ServiceCacheUtilTest {

	private static final String NAMED_CACHE = "test-service-cache-util-named";
	private static final String CUSTOM_DURATION_CACHE = "test-service-cache-util-duration";

	@AfterEach
	public void tearDown() {
		clearCacheIfPresent(ServiceHelperProperties.RESULT_HOLDER_CACHE_NAME);
		clearCacheIfPresent(NAMED_CACHE);
		clearCacheIfPresent(CUSTOM_DURATION_CACHE);
	}

	private static void clearCacheIfPresent(final String cacheName) {
		Cache<String, ResultHolder> cache = ServiceCacheUtil.getResultHolderCache(cacheName);
		if (cache != null) {
			cache.clear();
		}
	}

	@Test
	public void testGetDefaultResultHolderCache() {
		Cache<String, ResultHolder> cache = ServiceCacheUtil.getDefaultResultHolderCache();
		Assertions.assertNotNull(cache);
		Assertions.assertEquals(ServiceHelperProperties.RESULT_HOLDER_CACHE_NAME, cache.getName());

		// Calling again returns the same cache instance
		Cache<String, ResultHolder> sameCache = ServiceCacheUtil.getDefaultResultHolderCache();
		Assertions.assertSame(cache, sameCache);

		// Verify basic put/get operations with ResultHolder
		ResultHolder<String, String> holder = ResultHolderDefault.success("criteria-1", "value-1");
		cache.put("key-1", holder);
		Assertions.assertEquals(holder, cache.get("key-1"));
	}

	@Test
	public void testGetResultHolderCacheByName() {
		Cache<String, ResultHolder> cache = ServiceCacheUtil.getResultHolderCache(NAMED_CACHE);
		Assertions.assertNotNull(cache);
		Assertions.assertEquals(NAMED_CACHE, cache.getName());

		// Calling again with same name returns the same cache instance
		Cache<String, ResultHolder> sameCache = ServiceCacheUtil.getResultHolderCache(NAMED_CACHE);
		Assertions.assertSame(cache, sameCache);

		ResultHolder<String, String> holder = ResultHolderDefault.success("criteria-2", "value-2");
		cache.put("key-2", holder);
		Assertions.assertEquals(holder, cache.get("key-2"));
	}

	@Test
	public void testGetResultHolderCacheByNameAndDuration() {
		Duration customDuration = new Duration(TimeUnit.MINUTES, 5);
		Cache<String, ResultHolder> cache = ServiceCacheUtil.getResultHolderCache(CUSTOM_DURATION_CACHE, customDuration);
		Assertions.assertNotNull(cache);
		Assertions.assertEquals(CUSTOM_DURATION_CACHE, cache.getName());

		ResultHolder<String, String> holder = ResultHolderDefault.success("criteria-3", "value-3");
		cache.put("key-3", holder);
		Assertions.assertEquals(holder, cache.get("key-3"));
	}

	@Test
	public void testGetResultHolderCacheNullName() {
		Assertions.assertThrows(Exception.class, () -> ServiceCacheUtil.getResultHolderCache(null));
	}

	@Test
	public void testGetResultHolderCacheEmptyName() {
		Assertions.assertThrows(Exception.class, () -> ServiceCacheUtil.getResultHolderCache(""));
	}

}
