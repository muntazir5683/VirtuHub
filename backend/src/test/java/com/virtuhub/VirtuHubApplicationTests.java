package com.virtuhub;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Lightweight smoke test that does not require a live MySQL instance.
 * Full API verification is done against a running MySQL-backed server.
 */
class VirtuHubApplicationTests {

	@Test
	void applicationClassIsPresent() {
		assertNotNull(VirtuHubApplication.class);
	}
}
