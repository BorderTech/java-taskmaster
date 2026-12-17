package com.github.bordertech.taskmaster.service;

import com.github.bordertech.didums.Didums;
import com.github.bordertech.taskmaster.service.impl.ServiceHelperProviderDefault;
import java.io.Serializable;

/**
 * Service invocation helper.
 */
public final class ServiceHelper {

	private static final ServiceHelperProvider PROVIDER = Didums.getService(ServiceHelperProvider.class, ServiceHelperProviderDefault.class);

	/**
	 * Private constructor.
	 */
	private ServiceHelper() {
		// Do nothing
	}

	/**
	 * Return a service invocation builder to configure and invoke service actions.
	 *
	 * @param criteria the criteria
	 * @param action the service action
	 * @param <S> the criteria type
	 * @param <T> the service response
	 * @return the service invocation builder
	 */
	public static <S extends Serializable, T extends Serializable> ServiceInvocationBuilder<S, T> builder(final S criteria, final ServiceAction<S, T> action) {
		return new ServiceInvocationBuilder<>(PROVIDER, criteria, action);
	}

	/**
	 * @return the ServiceHelperProvider
	 */
	public static ServiceHelperProvider getProvider() {
		return PROVIDER;
	}

}
