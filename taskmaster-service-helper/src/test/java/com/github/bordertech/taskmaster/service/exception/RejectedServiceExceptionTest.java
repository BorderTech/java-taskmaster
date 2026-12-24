package com.github.bordertech.taskmaster.service.exception;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link RejectedServiceException}.
 */
public class RejectedServiceExceptionTest {

	@Test
	public void testMessageConstructor() {
		String message = "Task was rejected";
		RejectedServiceException ex = new RejectedServiceException(message);

		Assertions.assertEquals(message, ex.getMessage());
		Assertions.assertNull(ex.getCause());
	}

	@Test
	public void testMessageAndCauseConstructor() {
		String message = "Task was rejected";
		Throwable cause = new IllegalStateException("Pool full");
		RejectedServiceException ex = new RejectedServiceException(message, cause);

		Assertions.assertEquals(message, ex.getMessage());
		Assertions.assertSame(cause, ex.getCause());
	}

	@Test
	public void testCauseConstructor() {
		Throwable cause = new IllegalStateException("Pool full");
		RejectedServiceException ex = new RejectedServiceException(cause);

		Assertions.assertSame(cause, ex.getCause());
		Assertions.assertEquals(cause.toString(), ex.getMessage());
	}

}
