package com.github.bordertech.taskmaster.impl;

import com.github.bordertech.config.Config;
import com.github.bordertech.taskmaster.TaskFuture;
import com.github.bordertech.taskmaster.exception.TaskMasterException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class TransientTaskFutureTest {

	@Test
	public void testProviderOptIn() throws Exception {
		try {
			Config.getInstance().setProperty("bordertech.taskmaster.future.cache.enabled", "false");
			TaskFuture<String> handle = new TaskMasterProviderExecutorService().submit(() -> { }, "done");
			Assertions.assertInstanceOf(TransientTaskFuture.class, handle);
			Assertions.assertEquals("done", handle.get(5, TimeUnit.SECONDS));
			Assertions.assertTrue(handle.isDone());
		} finally {
			Config.reset();
			TaskMasterPoolUtil.shutdownNow();
		}
	}

	@Test
	public void testTimeoutAndCancellation() {
		TaskFuture<String> handle = new TransientTaskFuture<>(new CompletableFuture<String>());
		Assertions.assertFalse(handle.isDone());
		Assertions.assertThrows(TimeoutException.class, () -> handle.get(0, TimeUnit.SECONDS));
		Assertions.assertTrue(handle.cancel(true));
		Assertions.assertTrue(handle.isCancelled());
		Assertions.assertThrows(CancellationException.class, handle::get);
	}

	@Test
	public void testSerializedHandleDoesNotKeepBackingFuture() throws Exception {
		CompletableFuture<String> backing = new CompletableFuture<>();
		TaskFuture<String> handle = new TransientTaskFuture<>(backing);
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
			output.writeObject(handle);
		}
		try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
			TaskFuture<?> restored = (TaskFuture<?>) input.readObject();
			Assertions.assertTrue(restored.isDone());
			Assertions.assertFalse(restored.cancel(true));
			Assertions.assertFalse(restored.isCancelled());
			ExecutionException failure = Assertions.assertThrows(ExecutionException.class, restored::get);
			Assertions.assertInstanceOf(TaskMasterException.class, failure.getCause());
			Assertions.assertThrows(ExecutionException.class, () -> restored.get(1, TimeUnit.SECONDS));
		}
		backing.complete("still available");
		Assertions.assertEquals("still available", handle.get());
	}
}
