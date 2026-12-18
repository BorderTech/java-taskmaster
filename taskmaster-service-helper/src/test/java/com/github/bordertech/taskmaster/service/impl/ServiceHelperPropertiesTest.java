package com.github.bordertech.taskmaster.service.impl;

import com.github.bordertech.config.Config;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.util.concurrent.TimeUnit;
import javax.cache.expiry.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ServiceHelperProperties}.
 */
public class ServiceHelperPropertiesTest {

	private static final String DEFAULT_UNIT_KEY = "bordertech.taskmaster.cache.taskmaster-resultholder.duration.unit";
	private static final String DEFAULT_AMOUNT_KEY = "bordertech.taskmaster.cache.taskmaster-resultholder.duration.amount";
	private static final String INPROGRESS_UNIT_KEY = "bordertech.taskmaster.cache.taskmaster-inprogress.duration.unit";
	private static final String INPROGRESS_AMOUNT_KEY = "bordertech.taskmaster.cache.taskmaster-inprogress.duration.amount";

	private static final Duration EXPECTED_DEFAULT_DURATION = new Duration(TimeUnit.SECONDS, 1800);
	private static final Duration EXPECTED_INPROGRESS_DURATION = new Duration(TimeUnit.SECONDS, 300);

	@AfterEach
	public void tearDown() {
		Config.reset();
	}

	@Test
	public void testConstants() {
		Assertions.assertEquals("taskmaster-resultholder", ServiceHelperProperties.RESULT_HOLDER_CACHE_NAME);
		Assertions.assertEquals("taskmaster-inprogress", ServiceHelperProperties.INPROGRESS_CACHE_NAME);
	}

	@Test
	public void testResultHolderCacheDuration() {
		Duration duration = ServiceHelperProperties.getResultHolderCacheDuration();
		Assertions.assertEquals(EXPECTED_DEFAULT_DURATION, duration);
	}

	@Test
	public void testResultHolderDurationOverride() {
		Config.getInstance().addProperty(DEFAULT_UNIT_KEY, "m");
		Config.getInstance().addProperty(DEFAULT_AMOUNT_KEY, 1000);
		Duration expected = new Duration(TimeUnit.MINUTES, 1000);
		Duration duration = ServiceHelperProperties.getResultHolderCacheDuration();
		Assertions.assertEquals(expected, duration);
	}

	@Test
	public void testInProgressCacheDuration() {
		Duration duration = ServiceHelperProperties.getInProgressCacheDuration();
		Assertions.assertEquals(EXPECTED_INPROGRESS_DURATION, duration);
	}

	@Test
	public void testInProgressDurationOverride() {
		Config.getInstance().addProperty(INPROGRESS_UNIT_KEY, "d");
		Config.getInstance().addProperty(INPROGRESS_AMOUNT_KEY, 1);
		Duration expected = new Duration(TimeUnit.DAYS, 1);
		Duration duration = ServiceHelperProperties.getInProgressCacheDuration();
		Assertions.assertEquals(expected, duration);
	}

	@Test
	public void testInProgressCacheEnabledDefault() {
		Assertions.assertFalse(ServiceHelperProperties.isInProgressEnabled());
	}

	@Test
	public void testInProgressCacheEnabledOverride() {
		Config.getInstance().addProperty("bordertech.taskmaster.service.inprogress.enabled", "true");
		Assertions.assertTrue(ServiceHelperProperties.isInProgressEnabled());
	}

	@Test
	public void testGetInProgressPollingIntervalDefault() {
		Assertions.assertEquals(300L, ServiceHelperProperties.getInProgressPollingInterval());
	}

	@Test
	public void testGetInProgressPollingIntervalOverride() {
		Config.getInstance().addProperty("bordertech.taskmaster.service.inprogress.polling.interval", 750L);
		Assertions.assertEquals(750L, ServiceHelperProperties.getInProgressPollingInterval());
	}

	@Test
	public void testPrivateConstructor() throws NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException {
		Constructor<ServiceHelperProperties> constructor = ServiceHelperProperties.class.getDeclaredConstructor();
		Assertions.assertTrue(Modifier.isPrivate(constructor.getModifiers()));
		constructor.setAccessible(true);
		ServiceHelperProperties instance = constructor.newInstance();
		Assertions.assertNotNull(instance);
	}

}
