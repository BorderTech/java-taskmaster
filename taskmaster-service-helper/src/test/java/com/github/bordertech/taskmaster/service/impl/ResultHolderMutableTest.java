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
 * Unit tests for {@link ResultHolderMutable}.
 */
public class ResultHolderMutableTest {

	// -------------------------------------------------------------------------
	// Constructors & mutators
	// -------------------------------------------------------------------------
	@Test
	public void testDefaultConstructorAndInitialState() throws Exception {
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>();

		Assertions.assertNull(holder.getMetaData());
		Assertions.assertNull(holder.getResult());
		Assertions.assertNull(holder.getException());
		Assertions.assertTrue(holder.isSuccess());
		Assertions.assertFalse(holder.isFailure());

		// Should not throw when no exception is set
		holder.ifFailureThrowException();
	}

	@Test
	public void testMetaDataConstructorAndSetter() {
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>("meta-1");
		Assertions.assertEquals("meta-1", holder.getMetaData());

		holder.setMetaData("meta-2");
		Assertions.assertEquals("meta-2", holder.getMetaData());
	}

	@Test
	public void testSetResultClearsPreviousException() {
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>("meta-1");
		holder.setException(new ServiceException("Initial failure"));
		Assertions.assertTrue(holder.isFailure());
		Assertions.assertNull(holder.getResult());

		holder.setResult("recovered-result");
		Assertions.assertTrue(holder.isSuccess());
		Assertions.assertFalse(holder.isFailure());
		Assertions.assertEquals("recovered-result", holder.getResult());
		Assertions.assertNull(holder.getException());
	}

	@Test
	public void testSetResultWithNullValue() {
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>("meta-1");
		holder.setResult("initial");
		holder.setResult(null);

		Assertions.assertTrue(holder.isSuccess());
		Assertions.assertNull(holder.getResult());
		Assertions.assertNull(holder.getException());
	}

	@Test
	public void testSetExceptionClearsPreviousResult() {
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>("meta-1");
		holder.setResult("initial-result");
		Assertions.assertTrue(holder.isSuccess());

		ServiceException ex = new ServiceException("Service failure");
		holder.setException(ex);

		Assertions.assertTrue(holder.isFailure());
		Assertions.assertFalse(holder.isSuccess());
		Assertions.assertNull(holder.getResult());
		Assertions.assertSame(ex, holder.getException());

		ServiceException thrown = Assertions.assertThrows(ServiceException.class, holder::ifFailureThrowException);
		Assertions.assertSame(ex, thrown);
	}

	@Test
	public void testSetNullExceptionThrowsIllegalArgumentException() {
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>("meta-1");
		Assertions.assertThrows(IllegalArgumentException.class, () -> holder.setException(null));
	}

	@Test
	public void testSetNonSerializableExceptionWrapsInServiceException() {
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>("meta-1");
		holder.setException(new NonSerializableException("Non-serializable failure"));

		Assertions.assertTrue(holder.isFailure());
		Assertions.assertNotNull(holder.getException());
		Assertions.assertInstanceOf(ServiceException.class, holder.getException());
		Assertions.assertTrue(holder.getException().getMessage().contains("Non-serializable failure"));
		Assertions.assertTrue(holder.getException().getMessage().contains(NonSerializableException.class.getName()));
	}

	// -------------------------------------------------------------------------
	// toImmutable()
	// -------------------------------------------------------------------------
	@Test
	public void testToImmutableWhenSuccess() {
		ResultHolderMutable<String, String> mutable = new ResultHolderMutable<>("meta-success");
		mutable.setResult("value-success");

		ResultHolder<String, String> immutable = mutable.toImmutable();

		Assertions.assertInstanceOf(ResultHolderDefault.class, immutable);
		Assertions.assertEquals(mutable, immutable);
		Assertions.assertEquals(mutable.hashCode(), immutable.hashCode());
		Assertions.assertEquals("meta-success", immutable.getMetaData());
		Assertions.assertEquals("value-success", immutable.getResult());
		Assertions.assertNull(immutable.getException());

		// Mutating original afterwards does not affect the immutable snapshot
		mutable.setResult("modified-value");
		Assertions.assertEquals("value-success", immutable.getResult());
		Assertions.assertNotEquals(mutable, immutable);
	}

	@Test
	public void testToImmutableWhenFailure() {
		ResultHolderMutable<String, String> mutable = new ResultHolderMutable<>("meta-fail");
		ServiceException ex = new ServiceException("Failure message");
		mutable.setException(ex);

		ResultHolder<String, String> immutable = mutable.toImmutable();

		Assertions.assertInstanceOf(ResultHolderDefault.class, immutable);
		Assertions.assertEquals(mutable, immutable);
		Assertions.assertEquals(mutable.hashCode(), immutable.hashCode());
		Assertions.assertTrue(immutable.isFailure());
		Assertions.assertEquals("meta-fail", immutable.getMetaData());
		Assertions.assertSame(ex, immutable.getException());

		// Mutating original afterwards does not affect the immutable snapshot
		mutable.setResult("recovered");
		Assertions.assertTrue(immutable.isFailure());
		Assertions.assertNotEquals(mutable, immutable);
	}

	// -------------------------------------------------------------------------
	// equals & hashCode
	// -------------------------------------------------------------------------
	@Test
	public void testEqualsSameReferenceNullAndDifferentType() {
		ResultHolderMutable<String, String> holder = new ResultHolderMutable<>("meta");
		holder.setResult("val");

		Assertions.assertEquals(holder, holder);
		Assertions.assertNotEquals(holder, null);
		Assertions.assertNotEquals(holder, "not-a-result-holder");
	}

	@Test
	public void testEqualsAndHashCodeSuccessAndFailure() {
		ResultHolderMutable<String, String> holder1 = new ResultHolderMutable<>("meta");
		holder1.setResult("val");

		ResultHolderMutable<String, String> holder2 = new ResultHolderMutable<>("meta");
		holder2.setResult("val");

		ResultHolderMutable<String, String> diffResult = new ResultHolderMutable<>("meta");
		diffResult.setResult("other");

		Assertions.assertEquals(holder1, holder2);
		Assertions.assertEquals(holder1.hashCode(), holder2.hashCode());
		Assertions.assertNotEquals(holder1, diffResult);

		ResultHolderMutable<String, String> fail1 = new ResultHolderMutable<>("meta");
		fail1.setException(new ServiceException("boom"));

		ResultHolderMutable<String, String> fail2 = new ResultHolderMutable<>("meta");
		fail2.setException(new ServiceException("boom"));

		ResultHolderMutable<String, String> diffFail = new ResultHolderMutable<>("meta");
		diffFail.setException(new ServiceException("other-boom"));

		Assertions.assertEquals(fail1, fail2);
		Assertions.assertEquals(fail1.hashCode(), fail2.hashCode());
		Assertions.assertNotEquals(fail1, diffFail);
		Assertions.assertNotEquals(holder1, fail1);
	}

	// -------------------------------------------------------------------------
	// Serialization
	// -------------------------------------------------------------------------
	@Test
	public void testSerializationRoundTripSuccess() throws Exception {
		ResultHolderMutable<String, String> original = new ResultHolderMutable<>("meta-ser");
		original.setResult("val-ser");

		ResultHolder<String, String> deserialized = serializeAndDeserialize(original);

		Assertions.assertEquals(original, deserialized);
		Assertions.assertEquals(original.hashCode(), deserialized.hashCode());
		Assertions.assertEquals("meta-ser", deserialized.getMetaData());
		Assertions.assertEquals("val-ser", deserialized.getResult());
	}

	@Test
	public void testSerializationRoundTripFailure() throws Exception {
		ResultHolderMutable<String, String> original = new ResultHolderMutable<>("meta-err");
		original.setException(new NonSerializableException("Stream closed"));

		ResultHolder<String, String> deserialized = serializeAndDeserialize(original);

		Assertions.assertEquals(original, deserialized);
		Assertions.assertEquals(original.hashCode(), deserialized.hashCode());
		Assertions.assertTrue(deserialized.isFailure());
		Assertions.assertInstanceOf(ServiceException.class, deserialized.getException());
	}

	private static <M extends Serializable, T extends Serializable> ResultHolder<M, T> serializeAndDeserialize(
			final ResultHolderMutable<M, T> object) throws Exception {
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
			oos.writeObject(object);
		}
		try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bos.toByteArray()))) {
			ResultHolder<M, T> deserialized = ResultHolderMutable.class.cast(ois.readObject());
			return deserialized;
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
