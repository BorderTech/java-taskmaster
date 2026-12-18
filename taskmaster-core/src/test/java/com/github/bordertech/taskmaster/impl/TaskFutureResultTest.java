package com.github.bordertech.taskmaster.impl;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link TaskFutureResult}.
 */
public class TaskFutureResultTest {

	@Test
	public void testGetWithResult() throws Exception {
		TaskFutureResult<String> future = new TaskFutureResult<>("test-result");

		Assertions.assertEquals("test-result", future.get());
		Assertions.assertEquals("test-result", future.get(10, TimeUnit.SECONDS));
	}

	@Test
	public void testGetWithNullResult() throws Exception {
		TaskFutureResult<String> future = new TaskFutureResult<>(null);

		Assertions.assertNull(future.get());
		Assertions.assertNull(future.get(10, TimeUnit.SECONDS));
	}

	@Test
	public void testFutureStateFlags() {
		TaskFutureResult<String> future = new TaskFutureResult<>("test-result");

		Assertions.assertTrue(future.isDone());
		Assertions.assertFalse(future.isCancelled());
		Assertions.assertFalse(future.cancel(true));
		Assertions.assertFalse(future.cancel(false));
		Assertions.assertFalse(future.isCancelled());
		Assertions.assertTrue(future.isDone());
	}

	@Test
	public void testSerializationRoundTrip() throws Exception {
		TaskFutureResult<String> original = new TaskFutureResult<>("serialized-result");

		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
			oos.writeObject(original);
		}

		TaskFutureResult<?> deserialized;
		try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
			deserialized = TaskFutureResult.class.cast(ois.readObject());
		}

		Assertions.assertTrue(deserialized.isDone());
		Assertions.assertFalse(deserialized.isCancelled());
		Assertions.assertEquals("serialized-result", deserialized.get());
	}

}
