package com.github.bordertech.taskmaster.service;

import java.io.Serializable;
import java.util.Objects;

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
public interface ResultHolder<M extends Serializable, T extends Serializable> extends Serializable {

	/**
	 * @return the meta data for the service call
	 */
	M getMetaData();

	/**
	 * @return the successful result, can be null
	 */
	T getResult();

	/**
	 * @return the exception that occurred or null if result was successful
	 */
	Exception getException();

	/**
	 * @return true if the result is an exception
	 */
	default boolean isFailure() {
		return getException() != null;
	}

	/**
	 * @return true if holding a successful result
	 */
	default boolean isSuccess() {
		return getException() == null;
	}

	/**
	 * Helper method that can throw the exception the service call failed with.
	 *
	 * @throws Exception the exception the service call failed with
	 */
	default void ifFailureThrowException() throws Exception {
		Exception excp = getException();
		if (excp != null) {
			throw excp;
		}
	}

	/**
	 * Helper method to test if two ResultHolders are equal.
	 *
	 * @param holder the holder
	 * @param obj the object to test
	 * @return true if two objects are equal
	 */
	static boolean checkEquals(final ResultHolder<?, ?> holder, final Object obj) {
		if (holder == obj) {
			return true;
		}
		if (holder == null || !(obj instanceof ResultHolder)) {
			return false;
		}
		ResultHolder<?, ?> other = (ResultHolder<?, ?>) obj;
		return Objects.equals(holder.getMetaData(), other.getMetaData())
				&& Objects.equals(holder.getResult(), other.getResult())
				&& checkExceptionsEqual(holder.getException(), other.getException());
	}

	/**
	 * Helper method to generate hash code for ResultHolder.
	 *
	 * @param holder the result holder
	 * @return the ResultHolder hash code
	 */
	static int calcHashCode(final ResultHolder<?, ?> holder) {
		if (holder == null) {
			return 0;
		}
		Exception ex = holder.getException();
		return Objects.hash(
				holder.getMetaData(),
				holder.getResult(),
				ex == null ? null : ex.getClass(),
				ex == null ? null : ex.getMessage());
	}

	/**
	 * Helper method to check if two exceptions are equal.
	 *
	 * @param excp1 the first exception
	 * @param excp2 the second exception
	 * @return true if exceptions are equal
	 */
	static boolean checkExceptionsEqual(final Exception excp1, final Exception excp2) {
		if (excp1 == excp2) {
			return true;
		}
		if (excp1 == null || excp2 == null) {
			return false;
		}
		return Objects.equals(excp1.getClass(), excp2.getClass())
				&& Objects.equals(excp1.getMessage(), excp2.getMessage());
	}

}
