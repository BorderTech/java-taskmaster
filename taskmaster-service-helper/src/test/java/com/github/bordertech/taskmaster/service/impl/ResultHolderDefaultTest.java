package com.github.bordertech.taskmaster.service.impl;

import com.github.bordertech.taskmaster.service.ResultHolder;
import com.github.bordertech.taskmaster.service.exception.ServiceException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.Serializable;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ResultHolderDefault}.
 */
public class ResultHolderDefaultTest {

	// -------------------------------------------------------------------------
	// Factory methods & getters
	// -------------------------------------------------------------------------
	@Test
	public void testSuccessWithValues() throws Exception {
		ResultHolder<String, String> holder = ResultHolderDefault.success("meta-1", "result-1");

		Assertions.assertEquals("meta-1", holder.getMetaData());
		Assertions.assertEquals("result-1", holder.getResult());
		Assertions.assertNull(holder.getException());
		Assertions.assertTrue(holder.isSuccess());
		Assertions.assertFalse(holder.isFailure());

		// Should not throw when successful
		holder.ifFailureThrowException();
	}

	@Test
	public void testSuccessWithNullValues() {
		ResultHolder<String, String> holder = ResultHolderDefault.success(null, null);

		Assertions.assertNull(holder.getMetaData());
		Assertions.assertNull(holder.getResult());
		Assertions.assertNull(holder.getException());
		Assertions.assertTrue(holder.isSuccess());
		Assertions.assertFalse(holder.isFailure());
	}

	@Test
	public void testFailureWithSerializableException() {
		ServiceException original = new ServiceException("Service error");
		ResultHolder<String, String> holder = ResultHolderDefault.failure("meta-2", original);

		Assertions.assertEquals("meta-2", holder.getMetaData());
		Assertions.assertNull(holder.getResult());
		Assertions.assertSame(original, holder.getException());
		Assertions.assertFalse(holder.isSuccess());
		Assertions.assertTrue(holder.isFailure());

		ServiceException thrown = Assertions.assertThrows(ServiceException.class, holder::ifFailureThrowException);
		Assertions.assertSame(original, thrown);
	}

	@Test
	public void testFailureWithNullExceptionThrowsIllegalArgumentException() {
		Assertions.assertThrows(IllegalArgumentException.class,
				() -> ResultHolderDefault.failure("meta-1", null));
	}

	@Test
	public void testFailureWrapsNonSerializableException() {
		Exception nonSerializable = new NonSerializableException("Non-serializable failure");
		ResultHolder<String, String> holder = ResultHolderDefault.failure("meta-3", nonSerializable);

		Assertions.assertTrue(holder.isFailure());
		Assertions.assertNotNull(holder.getException());
		Assertions.assertInstanceOf(ServiceException.class, holder.getException());
		Assertions.assertTrue(holder.getException().getMessage().contains("Non-serializable failure"));
		Assertions.assertTrue(holder.getException().getMessage().contains(NonSerializableException.class.getName()));
	}

	@Test
	public void testFailureWithNullMeta() {
		ServiceException original = new ServiceException("Service error");
		ResultHolder<String, String> holder = ResultHolderDefault.failure(null, original);
		Assertions.assertNull(holder.getMetaData());
		Assertions.assertNull(holder.getResult());
		Assertions.assertSame(original, holder.getException());
		Assertions.assertFalse(holder.isSuccess());
		Assertions.assertTrue(holder.isFailure());
	}

	@Test
	public void testFailureWithNoMeta() {
		ServiceException original = new ServiceException("Service error");
		ResultHolder<String, String> holder = ResultHolderDefault.failure(original);
		Assertions.assertNull(holder.getMetaData());
		Assertions.assertNull(holder.getResult());
		Assertions.assertSame(original, holder.getException());
		Assertions.assertFalse(holder.isSuccess());
		Assertions.assertTrue(holder.isFailure());
	}

	// -------------------------------------------------------------------------
	// equals & hashCode
	// -------------------------------------------------------------------------
	@Test
	public void testEqualsSameReferenceNullAndDifferentType() {
		ResultHolder<String, String> holder = ResultHolderDefault.success("meta", "val");

		Assertions.assertEquals(holder, holder);
		Assertions.assertNotEquals(holder, null);
		Assertions.assertNotEquals(holder, "not-a-result-holder");
	}

	@Test
	public void testEqualsAndHashCodeSuccessHolders() {
		ResultHolder<String, String> holder1 = ResultHolderDefault.success("meta", "val");
		ResultHolder<String, String> holder2 = ResultHolderDefault.success("meta", "val");
		ResultHolder<String, String> diffMeta = ResultHolderDefault.success("other-meta", "val");
		ResultHolder<String, String> diffResult = ResultHolderDefault.success("meta", "other-val");
		ResultHolder<String, String> nullValues1 = ResultHolderDefault.success(null, null);
		ResultHolder<String, String> nullValues2 = ResultHolderDefault.success(null, null);

		Assertions.assertEquals(holder1, holder2);
		Assertions.assertEquals(holder1.hashCode(), holder2.hashCode());

		Assertions.assertNotEquals(holder1, diffMeta);
		Assertions.assertNotEquals(holder1, diffResult);
		Assertions.assertNotEquals(holder1, nullValues1);

		Assertions.assertEquals(nullValues1, nullValues2);
		Assertions.assertEquals(nullValues1.hashCode(), nullValues2.hashCode());
	}

	@Test
	public void testEqualsAndHashCodeFailureHolders() {
		ResultHolder<String, String> fail1 = ResultHolderDefault.failure("meta", new ServiceException("boom"));
		ResultHolder<String, String> fail2 = ResultHolderDefault.failure("meta", new ServiceException("boom"));
		ResultHolder<String, String> diffMsg = ResultHolderDefault.failure("meta", new ServiceException("other"));
		ResultHolder<String, String> diffType = ResultHolderDefault.failure("meta", new IllegalStateException("boom"));
		ResultHolder<String, String> diffMeta = ResultHolderDefault.failure("other-meta", new ServiceException("boom"));
		ResultHolder<String, String> successSameMeta = ResultHolderDefault.success("meta", null);

		Assertions.assertEquals(fail1, fail2);
		Assertions.assertEquals(fail1.hashCode(), fail2.hashCode());

		Assertions.assertNotEquals(fail1, diffMsg);
		Assertions.assertNotEquals(fail1, diffType);
		Assertions.assertNotEquals(fail1, diffMeta);
		Assertions.assertNotEquals(fail1, successSameMeta);
	}

	@Test
	public void testEqualsAcrossResultHolderImplementations() {
		ResultHolder<String, String> immutable = ResultHolderDefault.success("meta", "val");
		ResultHolderMutable<String, String> mutable = new ResultHolderMutable<>("meta");
		mutable.setResult("val");

		Assertions.assertEquals(immutable, mutable);
		Assertions.assertEquals(mutable, immutable);
		Assertions.assertEquals(immutable.hashCode(), mutable.hashCode());
	}

	// -------------------------------------------------------------------------
	// Serialization
	// -------------------------------------------------------------------------
	@Test
	public void testSerializationRoundTripSuccess() throws Exception {
		ResultHolder<String, String> original = ResultHolderDefault.success("meta-ser", "val-ser");
		ResultHolder<String, String> deserialized = serializeAndDeserialize(original, ResultHolderDefault.class);

		Assertions.assertEquals(original, deserialized);
		Assertions.assertEquals(original.hashCode(), deserialized.hashCode());
		Assertions.assertEquals("meta-ser", deserialized.getMetaData());
		Assertions.assertEquals("val-ser", deserialized.getResult());
	}

	@Test
	public void testSerializationRoundTripFailure() throws Exception {
		ResultHolder<String, String> original = ResultHolderDefault.failure("meta-err", new ServiceException("Serialized error"));
		ResultHolder<String, String> deserialized = serializeAndDeserialize(original, ResultHolderDefault.class);

		Assertions.assertEquals(original, deserialized);
		Assertions.assertEquals(original.hashCode(), deserialized.hashCode());
		Assertions.assertTrue(deserialized.isFailure());
		Assertions.assertEquals("Serialized error", deserialized.getException().getMessage());
	}

	@Test
	public void testSerializationRoundTripWithNonSerializableException() throws Exception {
		ResultHolder<String, String> original = ResultHolderDefault.failure("meta-nonser", new NonSerializableException("Stream closed"));
		ResultHolder<String, String> deserialized = serializeAndDeserialize(original, ResultHolderDefault.class);

		Assertions.assertEquals(original, deserialized);
		Assertions.assertTrue(deserialized.isFailure());
		Assertions.assertInstanceOf(ServiceException.class, deserialized.getException());
	}

	@SuppressWarnings("unchecked")
	private static <M extends Serializable, T extends Serializable> ResultHolder<M, T> serializeAndDeserialize(
			final ResultHolder<M, T> object, final Class<?> type) throws Exception {
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
			oos.writeObject(object);
		}
		try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
			return (ResultHolder<M, T>) type.cast(ois.readObject());
		}
	}

	/**
	 * Test exception holding a non-serializable field.
	 */
	private static class NonSerializableException extends Exception {

		private final OutputStream nonSerializableField = new OutputStream() {
			@Override
			public void write(final int b) throws IOException {
				// No-op
			}
		};

		NonSerializableException(final String message) {
			super(message);
		}
	}

}
