package com.github.bordertech.taskmaster.service.exception;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ServiceException}.
 */
public class ServiceExceptionTest {

	@Test
	public void testMessageConstructor() {
		String message = "Service processing failed";
		ServiceException ex = new ServiceException(message);

		Assertions.assertEquals(message, ex.getMessage());
		Assertions.assertNull(ex.getCause());
	}

	@Test
	public void testMessageAndCauseConstructor() {
		String message = "Service processing failed";
		Throwable cause = new IllegalStateException("Underlying failure");
		ServiceException ex = new ServiceException(message, cause);

		Assertions.assertEquals(message, ex.getMessage());
		Assertions.assertSame(cause, ex.getCause());
	}

}
