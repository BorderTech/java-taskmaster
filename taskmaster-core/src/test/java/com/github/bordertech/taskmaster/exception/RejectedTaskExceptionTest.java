package com.github.bordertech.taskmaster.exception;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link RejectedTaskExceptionTest}.
 */
public class RejectedTaskExceptionTest {

	@Test
	public void testMessageConstructor() {
		RejectedTaskException ex = new RejectedTaskException("Task rejected");

		Assertions.assertEquals("Task rejected", ex.getMessage());
		Assertions.assertNull(ex.getCause());
	}

	@Test
	public void testMessageAndCauseConstructor() {
		Throwable cause = new IllegalStateException("Pool full");
		RejectedTaskException ex = new RejectedTaskException("Task rejected", cause);

		Assertions.assertEquals("Task rejected", ex.getMessage());
		Assertions.assertSame(cause, ex.getCause());
	}

	@Test
	public void testCauseConstructor() {
		Throwable cause = new IllegalStateException("Pool full");
		RejectedTaskException ex = new RejectedTaskException(cause);

		Assertions.assertEquals(cause.toString(), ex.getMessage());
		Assertions.assertSame(cause, ex.getCause());
	}

	@Test
	public void testSerializationRoundTrip() throws Exception {
		Throwable cause = new IllegalStateException("Pool full");
		RejectedTaskException original = new RejectedTaskException("Task rejected", cause);

		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
			oos.writeObject(original);
		}

		RejectedTaskException deserialized;
		try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
			deserialized = RejectedTaskException.class.cast(ois.readObject());
		}

		Assertions.assertEquals(original.getMessage(), deserialized.getMessage());
		Assertions.assertNotNull(deserialized.getCause());
		Assertions.assertEquals(cause.getMessage(), deserialized.getCause().getMessage());
	}

}
