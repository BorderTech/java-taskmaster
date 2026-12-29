package com.github.bordertech.taskmaster.impl;

import com.github.bordertech.taskmaster.TaskFuture;
import com.github.bordertech.taskmaster.exception.TaskMasterException;
import java.io.Serializable;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * A local task handle that does not keep its backing future across serialization.
 *
 * @param <T> the future result type
 */
final class TransientTaskFuture<T extends Serializable> implements TaskFuture<T> {

	private static final long serialVersionUID = 1L;

	private final transient Future<T> future;

	TransientTaskFuture(final Future<T> future) {
		this.future = Objects.requireNonNull(future);
	}

	@Override
	public boolean cancel(final boolean mayInterruptIfRunning) {
		return future != null && future.cancel(mayInterruptIfRunning);
	}

	@Override
	public boolean isCancelled() {
		return future != null && future.isCancelled();
	}

	@Override
	public boolean isDone() {
		return future == null || future.isDone();
	}

	@Override
	public T get() throws InterruptedException, ExecutionException {
		return backingFuture().get();
	}

	@Override
	public T get(final long timeout, final TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
		return backingFuture().get(timeout, unit);
	}

	private Future<T> backingFuture() throws ExecutionException {
		if (future == null) {
			throw new ExecutionException(new TaskMasterException("The transient future is unavailable after deserialization."));
		}
		return future;
	}
}
