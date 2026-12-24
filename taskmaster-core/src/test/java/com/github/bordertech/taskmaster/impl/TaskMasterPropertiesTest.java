package com.github.bordertech.taskmaster.impl;

import com.github.bordertech.config.Config;
import java.util.concurrent.TimeUnit;
import javax.cache.expiry.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link TaskMasterProperties}.
 */
public class TaskMasterPropertiesTest {

	@BeforeEach
	public void setUp() {
		Config.reset();
	}

	@AfterEach
	public void tearDown() {
		Config.reset();
	}

	// -------------------------------------------------------------------------
	// Future task cache duration
	// -------------------------------------------------------------------------
	@Test
	public void testGetFutureTaskCacheDurationDefault() {
		Duration duration = TaskMasterProperties.getFutureTaskCacheDuration();
		Assertions.assertEquals(new Duration(TimeUnit.SECONDS, 300), duration);
	}

	@Test
	public void testGetFutureTaskCacheDurationOverride() {
		Config.getInstance().setProperty("bordertech.taskmaster.cache." + TaskMasterProperties.FUTURE_TASK_CACHE_NAME + ".duration.amount", "60");
		Config.getInstance().setProperty("bordertech.taskmaster.cache." + TaskMasterProperties.FUTURE_TASK_CACHE_NAME + ".duration.unit", "m");

		Duration duration = TaskMasterProperties.getFutureTaskCacheDuration();
		Assertions.assertEquals(new Duration(TimeUnit.MINUTES, 60), duration);
	}

	// -------------------------------------------------------------------------
	// Thread pool names & defaults
	// -------------------------------------------------------------------------
	@Test
	public void testGetDefaultThreadPoolName() {
		Assertions.assertEquals("default", TaskMasterProperties.getDefaultThreadPoolName());

		Config.getInstance().setProperty("bordertech.taskmaster.pool.default", "custom-default");
		Assertions.assertEquals("custom-default", TaskMasterProperties.getDefaultThreadPoolName());
	}

	@Test
	public void testGetThreadPools() {
		Assertions.assertEquals(0, TaskMasterProperties.getThreadPools().length);

		Config.getInstance().setProperty("bordertech.taskmaster.pool.names", "poolA, poolB");
		Assertions.assertArrayEquals(new String[]{"poolA", "poolB"}, TaskMasterProperties.getThreadPools());
	}

	// -------------------------------------------------------------------------
	// Pool-specific settings (type, max threads, queue length)
	// -------------------------------------------------------------------------
	@Test
	public void testGetThreadPoolType() {
		Assertions.assertEquals("cached", TaskMasterProperties.getThreadPoolType("myPool"));

		Config.getInstance().setProperty("bordertech.taskmaster.pool.myPool.type", "fixed");
		Assertions.assertEquals("fixed", TaskMasterProperties.getThreadPoolType("myPool"));
	}

	@Test
	public void testGetPoolMaxThreads() {
		// Default is 20
		Assertions.assertEquals(20, TaskMasterProperties.getPoolMaxThreads("myPool"));

		// Valid positive override
		Config.getInstance().setProperty("bordertech.taskmaster.pool.myPool.max", 50);
		Assertions.assertEquals(50, TaskMasterProperties.getPoolMaxThreads("myPool"));

		// Zero or negative falls back to default (20)
		Config.getInstance().setProperty("bordertech.taskmaster.pool.myPool.max", 0);
		Assertions.assertEquals(20, TaskMasterProperties.getPoolMaxThreads("myPool"));

		Config.getInstance().setProperty("bordertech.taskmaster.pool.myPool.max", -5);
		Assertions.assertEquals(20, TaskMasterProperties.getPoolMaxThreads("myPool"));
	}

	@Test
	public void testGetPoolPendingQueueLength() {
		// Default is 0
		Assertions.assertEquals(0, TaskMasterProperties.getPoolPendingQueueLength("myPool"));

		// Positive queue length
		Config.getInstance().setProperty("bordertech.taskmaster.pool.myPool.queue", 100);
		Assertions.assertEquals(100, TaskMasterProperties.getPoolPendingQueueLength("myPool"));

		// Negative queue length (unlimited)
		Config.getInstance().setProperty("bordertech.taskmaster.pool.myPool.queue", -1);
		Assertions.assertEquals(-1, TaskMasterProperties.getPoolPendingQueueLength("myPool"));
	}

	// -------------------------------------------------------------------------
	// Logical thread pool settings
	// -------------------------------------------------------------------------
	@Test
	public void testGetLogicalWaitInterval() {
		Assertions.assertEquals(300, TaskMasterProperties.getLogicalWaitInterval());

		Config.getInstance().setProperty("bordertech.taskmaster.logicalthreadpool.wait.interval", 500);
		Assertions.assertEquals(500, TaskMasterProperties.getLogicalWaitInterval());
	}

	@Test
	public void testGetLogicalMaxWaitIntervals() {
		Assertions.assertEquals(200, TaskMasterProperties.getLogicalMaxWaitIntervals());

		Config.getInstance().setProperty("bordertech.taskmaster.logicalthreadpool.wait.max.intervals", 50);
		Assertions.assertEquals(50, TaskMasterProperties.getLogicalMaxWaitIntervals());
	}

}
