package com.github.bordertech.taskmaster.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ServiceHelper}.
 */
public class ServiceHelperTest {

	@Test
	public void checkGetProvider() {
		Assertions.assertNotNull(ServiceHelper.getProvider(), "Provider cannot be null");
	}

	@Test
	public void checkBuilder() {
		String criteria = "Test";
		ServiceAction<String, String> action = (String criteria1) -> "test";
		Assertions.assertNotNull(ServiceHelper.builder(criteria, action), "Builder cannot be null");
	}

}
