package com.jslib.md.translate;

import java.io.IOException;

/** Chat completion service; used concurrently, so implementations must be thread safe. */
@FunctionalInterface
public interface CompletionClient {
	/**
	 * Complete prompt and return model answer.
	 *
	 * @param prompt user prompt,
	 * @param temperature sampling temperature, from 0 for most deterministic answer; higher values give more varied
	 *            answers.
	 * @throws TruncatedResponseException if answer is stopped by tokens limit.
	 */
	String complete(String prompt, float temperature) throws IOException, InterruptedException;
}
