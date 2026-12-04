package com.jslib.md.translate;

import java.io.IOException;

/**
 * Completion stopped by tokens limit. Besides a too long chunk, a local model may degenerate on some input and repeat
 * white spaces until the limit, so the remedy is to translate a smaller chunk.
 */
public class TruncatedResponseException extends IOException {
	private static final long serialVersionUID = 1L;

	public TruncatedResponseException() {
		super("Translation response is truncated by tokens limit. Please reduce chunk length.");
	}
}
