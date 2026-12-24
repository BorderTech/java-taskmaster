package com.github.bordertech.taskmaster.exception;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link TaskMasterException}.
 */
public class TaskMasterExceptionTest {

	@Test
	public void testMessageConstructor() {
		TaskMasterException ex = new TaskMasterException("Task master error");

		Assertions.assertEquals("Task master error", ex.getMessage());
		Assertions.assertNull(ex.getCause());
	}

	@Test
	public void testMessageAndCauseConstructor() {
		Throwable cause = new IllegalStateException("Underlying failure");
		TaskMasterException ex = new TaskMasterException("Task master error", cause);

		Assertions.assertEquals("Task master error", ex.getMessage());
		Assertions.assertSame(cause, ex.getCause());
	}

	@Test
	public void testCauseConstructor() {
		Throwable cause = new IllegalStateException("Underlying failure");
		TaskMasterException ex = new TaskMasterException(cause);

		Assertions.assertEquals(cause.toString(), ex.getMessage());
		Assertions.assertSame(cause, ex.getCause());
	}

	@Test
	public void testIsRuntimeException() {
		TaskMasterException ex = new TaskMasterException("Unchecked error");
		Assertions.assertInstanceOf(RuntimeException.class, ex);
	}

	@Test
	public void testSerializationRoundTrip() throws Exception {
		Throwable cause = new IllegalStateException("Underlying failure");
		TaskMasterException original = new TaskMasterException("Task master error", cause);

		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
			oos.writeObject(original);
		}

		TaskMasterException deserialized;
		try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
			deserialized = TaskMasterException.class.cast(ois.readObject());
		}

		Assertions.assertEquals(original.getMessage(), deserialized.getMessage());
		Assertions.assertNotNull(deserialized.getCause());
		Assertions.assertEquals(cause.getMessage(), deserialized.getCause().getMessage());
	}

}
