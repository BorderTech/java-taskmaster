package com.github.bordertech.taskmaster.service.impl;

import com.github.bordertech.taskmaster.service.ServiceAction;
import com.github.bordertech.taskmaster.service.exception.ServiceException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ServiceActionRunnable}.
 */
public class ServiceActionRunnableTest {

	@Test
	public void testGetters() {
		ServiceAction<String, String> action = criteria -> criteria + "-done";
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>("criteria");

		ServiceActionRunnable<String, String> runnable = new ServiceActionRunnable<>("criteria", action, holder);

		Assertions.assertEquals("criteria", runnable.getCriteria());
		Assertions.assertSame(action, runnable.getAction());
		Assertions.assertSame(holder, runnable.getResult());
	}

	@Test
	public void testRunSuccess() {
		ServiceAction<String, String> action = criteria -> criteria + "-processed";
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>("input");

		ServiceActionRunnable<String, String> runnable = new ServiceActionRunnable<>("input", action, holder);
		runnable.run();

		Assertions.assertEquals("input-processed", holder.getResult());
		Assertions.assertNull(holder.getException());
	}

	@Test
	public void testRunSuccessWithNullCriteriaAndNullResult() {
		ServiceAction<String, String> action = criteria -> null;
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>();

		ServiceActionRunnable<String, String> runnable = new ServiceActionRunnable<>(null, action, holder);
		runnable.run();

		Assertions.assertNull(holder.getResult());
		Assertions.assertNull(holder.getException());
	}

	@Test
	public void testRunServiceException() {
		ServiceException expectedEx = new ServiceException("Service call failed");
		ServiceAction<String, String> action = criteria -> {
			throw expectedEx;
		};
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>("input");

		ServiceActionRunnable<String, String> runnable = new ServiceActionRunnable<>("input", action, holder);
		runnable.run();

		Assertions.assertNull(holder.getResult());
		Assertions.assertSame(expectedEx, holder.getException());
	}

	@Test
	public void testRunRuntimeException() {
		RuntimeException expectedEx = new IllegalStateException("Unexpected error");
		ServiceAction<String, String> action = criteria -> {
			throw expectedEx;
		};
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>("input");

		ServiceActionRunnable<String, String> runnable = new ServiceActionRunnable<>("input", action, holder);
		runnable.run();

		Assertions.assertNull(holder.getResult());
		Assertions.assertSame(expectedEx, holder.getException());
	}

}
