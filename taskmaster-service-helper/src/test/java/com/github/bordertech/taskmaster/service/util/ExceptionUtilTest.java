package com.github.bordertech.taskmaster.service.util;

import com.github.bordertech.taskmaster.service.exception.ServiceException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ExceptionUtil}.
 */
public class ExceptionUtilTest {

	@Test
	public void testIsSerializableExceptionTrue() {
		Exception serializableEx = new IllegalStateException("Valid serializable exception");
		Assertions.assertTrue(ExceptionUtil.isSerializableException(serializableEx));
	}

	@Test
	public void testIsSerializableExceptionFalseForDirectField() {
		Exception nonSerializableEx = new Exception("Direct non-serializable field") {
			private final Object unserializableField = new Object();
		};
		Assertions.assertFalse(ExceptionUtil.isSerializableException(nonSerializableEx));
	}

	@Test
	public void testIsSerializableExceptionFalseForNestedCause() {
		Exception nonSerializableCause = new Exception("Inner cause") {
			private final Object unserializableField = new Object();
		};
		Exception outerEx = new ServiceException("Outer wrapper", nonSerializableCause);

		Assertions.assertFalse(ExceptionUtil.isSerializableException(outerEx));
	}

	@Test
	public void testIsSerializableExceptionNull() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> ExceptionUtil.isSerializableException(null));
	}

	@Test
	public void testGetSerializableExceptionWhenAlreadySerializable() {
		Exception original = new IllegalStateException("Serializable error");
		Exception result = ExceptionUtil.getSerializableException(original);

		Assertions.assertSame(original, result);
	}

	@Test
	public void testGetSerializableExceptionWhenNotSerializable() {
		Exception nonSerializable = new Exception("Original failure") {
			private final Object unserializableField = new Object();
		};

		Exception result = ExceptionUtil.getSerializableException(nonSerializable);

		Assertions.assertNotSame(nonSerializable, result);
		Assertions.assertInstanceOf(ServiceException.class, result);
		Assertions.assertNull(result.getCause());
		Assertions.assertTrue(result.getMessage().contains("Original failure"));
		Assertions.assertTrue(result.getMessage().contains(nonSerializable.getClass().getName()));
		Assertions.assertArrayEquals(nonSerializable.getStackTrace(), result.getStackTrace());
		Assertions.assertTrue(ExceptionUtil.isSerializableException(result));
	}

	@Test
	public void testGetSerializableExceptionNull() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> ExceptionUtil.getSerializableException(null));
	}

	@Test
	public void testPrivateConstructor() throws NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException {
		Constructor<ExceptionUtil> constructor = ExceptionUtil.class.getDeclaredConstructor();
		Assertions.assertTrue(Modifier.isPrivate(constructor.getModifiers()));
		constructor.setAccessible(true);
		ExceptionUtil instance = constructor.newInstance();
		Assertions.assertNotNull(instance);
	}

}
