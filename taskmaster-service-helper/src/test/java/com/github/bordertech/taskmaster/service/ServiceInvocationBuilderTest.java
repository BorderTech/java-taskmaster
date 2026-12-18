package com.github.bordertech.taskmaster.service;

import com.github.bordertech.taskmaster.TaskFuture;
import com.github.bordertech.taskmaster.service.exception.RejectedServiceException;
import com.github.bordertech.taskmaster.service.exception.ServiceException;
import javax.cache.Cache;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * Unit tests for {@link ServiceInvocationBuilder}.
 */
public class ServiceInvocationBuilderTest {

	private ServiceHelperProvider mockProvider;
	private ServiceAction<String, String> action;
	private Cache<String, ResultHolder> mockCache;

	@BeforeEach
	public void setUp() {
		mockProvider = Mockito.mock();
		action = criteria -> "result";
		mockCache = Mockito.mock();
	}

	@Test
	public void testConstructorNullProvider() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> new ServiceInvocationBuilder<>(null, "criteria", action));
	}

	@Test
	public void testConstructorNullAction() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> new ServiceInvocationBuilder<>(mockProvider, "criteria", null));
	}

	@Test
	public void testFluentBuilderReturnsSelf() {
		ServiceInvocationBuilder<String, String> builder = new ServiceInvocationBuilder<>(mockProvider, "criteria", action);

		Assertions.assertSame(builder, builder.pool("custom-pool"));
		Assertions.assertSame(builder, builder.cache(mockCache, "cache-key"));
		Assertions.assertSame(builder, builder.cacheException());
	}

	@Test
	public void testInvokeSyncDefault() throws ServiceException {
		ResultHolder<String, String> expectedResult = Mockito.mock();
		Mockito.when(mockProvider.invokeSync("criteria", action)).thenReturn(expectedResult);

		ResultHolder<String, String> actualResult = new ServiceInvocationBuilder<>(mockProvider, "criteria", action)
				.invokeSync();

		Assertions.assertSame(expectedResult, actualResult);
		Mockito.verify(mockProvider).invokeSync("criteria", action);
	}

	@Test
	public void testInvokeSyncWithNullCriteria() throws ServiceException {
		ResultHolder<String, String> expectedResult = Mockito.mock();
		Mockito.when(mockProvider.invokeSync(null, action)).thenReturn(expectedResult);

		ResultHolder<String, String> actualResult = new ServiceInvocationBuilder<>(mockProvider, null, action)
				.invokeSync();

		Assertions.assertSame(expectedResult, actualResult);
		Mockito.verify(mockProvider).invokeSync(null, action);
	}

	@Test
	public void testInvokeSyncWithCacheAndDefaultCacheException() throws ServiceException {
		ResultHolder<String, String> expectedResult = Mockito.mock();
		Mockito.when(mockProvider.invokeSync("criteria", action, mockCache, "my-key", false)).thenReturn(expectedResult);

		ResultHolder<String, String> actualResult = new ServiceInvocationBuilder<>(mockProvider, "criteria", action)
				.cache(mockCache, "my-key")
				.invokeSync();

		Assertions.assertSame(expectedResult, actualResult);
		Mockito.verify(mockProvider).invokeSync("criteria", action, mockCache, "my-key", false);
	}

	@Test
	public void testInvokeSyncWithCacheAndCacheExceptionEnabled() throws ServiceException {
		ResultHolder<String, String> expectedResult = Mockito.mock();
		Mockito.when(mockProvider.invokeSync("criteria", action, mockCache, "my-key", true)).thenReturn(expectedResult);

		ResultHolder<String, String> actualResult = new ServiceInvocationBuilder<>(mockProvider, "criteria", action)
				.cache(mockCache, "my-key")
				.cacheException()
				.invokeSync();

		Assertions.assertSame(expectedResult, actualResult);
		Mockito.verify(mockProvider).invokeSync("criteria", action, mockCache, "my-key", true);
	}

	@Test
	public void testInvokeSyncInvalidCacheKeyNull() {
		ServiceInvocationBuilder<String, String> builder = new ServiceInvocationBuilder<>(mockProvider, "criteria", action)
				.cache(mockCache, null);

		Assertions.assertThrows(IllegalArgumentException.class, builder::invokeSync);
		Mockito.verifyNoInteractions(mockProvider);
	}

	@Test
	public void testInvokeSyncInvalidCacheKeyEmpty() {
		ServiceInvocationBuilder<String, String> builder = new ServiceInvocationBuilder<>(mockProvider, "criteria", action)
				.cache(mockCache, "");

		Assertions.assertThrows(IllegalArgumentException.class, builder::invokeSync);
		Mockito.verifyNoInteractions(mockProvider);
	}

	@Test
	public void testSubmitAsyncDefault() throws ServiceException, RejectedServiceException {
		TaskFuture<ResultHolder<String, String>> expectedFuture = Mockito.mock();
		Mockito.when(mockProvider.submitAsync("criteria", action, null)).thenReturn(expectedFuture);

		TaskFuture<ResultHolder<String, String>> actualFuture = new ServiceInvocationBuilder<>(mockProvider, "criteria", action)
				.submitAsync();

		Assertions.assertSame(expectedFuture, actualFuture);
		Mockito.verify(mockProvider).submitAsync("criteria", action, null);
	}

	@Test
	public void testSubmitAsyncWithPool() throws ServiceException, RejectedServiceException {
		TaskFuture<ResultHolder<String, String>> expectedFuture = Mockito.mock();
		Mockito.when(mockProvider.submitAsync("criteria", action, "custom-pool")).thenReturn(expectedFuture);

		TaskFuture<ResultHolder<String, String>> actualFuture = new ServiceInvocationBuilder<>(mockProvider, "criteria", action)
				.pool("custom-pool")
				.submitAsync();

		Assertions.assertSame(expectedFuture, actualFuture);
		Mockito.verify(mockProvider).submitAsync("criteria", action, "custom-pool");
	}

	@Test
	public void testSubmitAsyncWithPoolAndCache() throws ServiceException, RejectedServiceException {
		TaskFuture<ResultHolder<String, String>> expectedFuture = Mockito.mock();
		Mockito.when(mockProvider.submitAsync("criteria", action, "custom-pool", mockCache, "my-key", true)).thenReturn(expectedFuture);

		TaskFuture<ResultHolder<String, String>> actualFuture = new ServiceInvocationBuilder<>(mockProvider, "criteria", action)
				.pool("custom-pool")
				.cache(mockCache, "my-key")
				.cacheException()
				.submitAsync();

		Assertions.assertSame(expectedFuture, actualFuture);
		Mockito.verify(mockProvider).submitAsync("criteria", action, "custom-pool", mockCache, "my-key", true);
	}

	@Test
	public void testSubmitAsyncInvalidCacheKeyNull() {
		ServiceInvocationBuilder<String, String> builder = new ServiceInvocationBuilder<>(mockProvider, "criteria", action)
				.cache(mockCache, null);

		Assertions.assertThrows(IllegalArgumentException.class, builder::submitAsync);
		Mockito.verifyNoInteractions(mockProvider);
	}

	@Test
	public void testSubmitAsyncInvalidCacheKeyEmpty() {
		ServiceInvocationBuilder<String, String> builder = new ServiceInvocationBuilder<>(mockProvider, "criteria", action)
				.cache(mockCache, "");

		Assertions.assertThrows(IllegalArgumentException.class, builder::submitAsync);
		Mockito.verifyNoInteractions(mockProvider);
	}

}
