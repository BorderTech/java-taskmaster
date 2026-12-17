package com.github.bordertech.taskmaster.service.util;

import com.github.bordertech.taskmaster.service.exception.ServiceException;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.OutputStream;

/**
 * Exception Helper Util.
 */
public final class ExceptionUtil {

	private static final OutputStream NOOP_OUTPUT_STREAM = new OutputStream() {
		@Override
		public void write(final int b) {
			// Discard byte
		}

		@Override
		public void write(final byte[] b, final int off, final int len) {
			// Discard bytes
		}
	};

	/**
	 * Private constructor.
	 */
	private ExceptionUtil() {
		// Do nothing
	}

	/**
	 * Check the exception is Serializable (sometimes they arent).
	 *
	 * @param excp the original exception to check
	 * @return the original exception if Serializable or a ServiceException with the original exception message
	 */
	public static Exception getSerializableException(final Exception excp) {
		if (isSerializableException(excp)) {
			return excp;
		}
		// Wrap exception as a ServiceException without attaching the non-serializable cause
		ServiceException fallback = new ServiceException(excp.getMessage() + " Original exception [" + excp.getClass().getName() + "] not Serializable.");
		fallback.setStackTrace(excp.getStackTrace());
		return fallback;
	}

	/**
	 * Determine if the Exception is Serializable (as sometimes they arent).
	 *
	 * @param excp the Exception to check is serializable
	 * @return true if Exception is serializable
	 */
	public static boolean isSerializableException(final Exception excp) {
		if (excp == null) {
			throw new IllegalArgumentException("An exception must be provided.");
		}
		try (ObjectOutputStream os = new ObjectOutputStream(NOOP_OUTPUT_STREAM)) {
			os.writeObject(excp);
			return true;
		} catch (IOException ex) {
			return false;
		}
	}

}
