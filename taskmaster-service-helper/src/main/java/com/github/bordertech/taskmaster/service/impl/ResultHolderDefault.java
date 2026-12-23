package com.github.bordertech.taskmaster.service.impl;

import com.github.bordertech.taskmaster.service.ResultHolder;
import com.github.bordertech.taskmaster.service.util.ExceptionUtil;
import java.io.Serializable;

/**
 * Result holder for service calls.
 * <p>
 * The result can be an exception or the service response.
 * </p>
 *
 * @param <M> the meta type
 * @param <T> the result type
 * @author Jonathan Austin
 * @since 1.0.0
 */
public final class ResultHolderDefault<M extends Serializable, T extends Serializable> implements ResultHolder<M, T> {

	private final M metaData;
	private final T result;
	private final Exception exception;

	/**
	 * @param metaData the meta data
	 * @param result the result, which can be null
	 * @param exception the service call exception
	 */
	private ResultHolderDefault(final M metaData, final T result, final Exception exception) {
		this.metaData = metaData;
		this.result = result;
		this.exception = exception;
	}

	/**
	 * Create a successful result with the service response.
	 *
	 * @param <M> the meta type
	 * @param <T> the result type
	 * @param metaData the meta data
	 * @param result the result, which can be null
	 * @return the result holding a success
	 */
	public static <M extends Serializable, T extends Serializable> ResultHolder<M, T> success(final M metaData, final T result) {
		return new ResultHolderDefault<>(metaData, result, null);
	}

	/**
	 * Create a failed result with the meta data and service exception.
	 *
	 * @param <M> the meta type
	 * @param <T> the result type
	 * @param metaData the meta data
	 * @param exception the service call exception
	 * @return the result holding a failure
	 */
	public static <M extends Serializable, T extends Serializable> ResultHolder<M, T> failure(final M metaData, final Exception exception) {
		if (exception == null) {
			throw new IllegalArgumentException("Exception for creating failure is required");
		}
		// Check exception is serializable (sometimes they arent)
		Exception checked = ExceptionUtil.getSerializableException(exception);
		return new ResultHolderDefault<>(metaData, null, checked);
	}

	/**
	 * Create a failed result with the service exception.
	 *
	 * @param <M> the meta type
	 * @param <T> the result type
	 * @param exception the service call exception
	 * @return the result holding a failure
	 */
	public static <M extends Serializable, T extends Serializable> ResultHolder<M, T> failure(final Exception exception) {
		return failure(null, exception);
	}

	/**
	 * @return the meta data for the service call
	 */
	@Override
	public M getMetaData() {
		return metaData;
	}

	/**
	 * @return the successful result, can be null
	 */
	@Override
	public T getResult() {
		return result;
	}

	/**
	 * @return the exception that occurred or null if result was successful
	 */
	@Override
	public Exception getException() {
		return exception;
	}

	@Override
	public boolean equals(final Object obj) {
		return ResultHolder.checkEquals(this, obj);
	}

	@Override
	public int hashCode() {
		return ResultHolder.calcHashCode(this);
	}
}
