package com.github.bordertech.taskmaster.servlet;

import com.github.bordertech.taskmaster.impl.TaskMasterPoolUtil;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link TaskContextListener}.
 */
public class TaskContextListenerTest {

	@AfterEach
	public void tearDown() {
		TaskMasterPoolUtil.shutdownNow();
	}

	@Test
	public void testContextInitializedIsNoOp() {
		TaskContextListener listener = new TaskContextListener();
		ExecutorService pool = TaskMasterPoolUtil.getPool(null);
		Assertions.assertFalse(pool.isShutdown());

		ServletContextEvent event = new ServletContextEvent(createDummyServletContext());
		listener.contextInitialized(event);

		Assertions.assertFalse(pool.isShutdown(), "contextInitialized should not shut down thread pools");
	}

	@Test
	public void testContextDestroyedShutsDownTaskMaster() throws Exception {
		TaskContextListener listener = new TaskContextListener();
		ExecutorService pool = TaskMasterPoolUtil.getPool(null);
		Assertions.assertFalse(pool.isShutdown());

		ServletContextEvent event = new ServletContextEvent(createDummyServletContext());
		listener.contextDestroyed(event);

		Assertions.assertTrue(pool.isShutdown(), "contextDestroyed should shut down TaskMaster thread pools");
		Assertions.assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
	}

	@Test
	public void testContextDestroyedWithNullEvent() throws Exception {
		TaskContextListener listener = new TaskContextListener();
		ExecutorService pool = TaskMasterPoolUtil.getPool(null);
		Assertions.assertFalse(pool.isShutdown());

		listener.contextDestroyed(null);

		Assertions.assertTrue(pool.isShutdown());
		Assertions.assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
	}

	private static ServletContext createDummyServletContext() {
		return ServletContext.class.cast(Proxy.newProxyInstance(
				ServletContext.class.getClassLoader(),
				new Class<?>[]{ServletContext.class},
				new InvocationHandler() {
			@Override
			public Object invoke(final Object proxy, final Method method, final Object[] args) {
				Class<?> returnType = method.getReturnType();
				if (returnType == boolean.class) {
					return false;
				}
				if (returnType == int.class) {
					return 0;
				}
				if (returnType == long.class) {
					return 0L;
				}
				return null;
			}
		}));
	}

}
