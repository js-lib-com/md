package com.jslib.md;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.Properties;

/**
 * Installation defaults, loaded from optional <code>defaults.properties</code> class path resource, that is, from
 * <code>conf</code> directory of command line distribution. Defaults are site specific values, e.g. translation
 * languages or translation server URL, that apply when not set by document properties or environment variables. Keys
 * are project property names, e.g. <code>languages</code>, and translation settings environment variable names, e.g.
 * <code>OPENAI_BASE_URL</code>.
 */
public final class InstallationDefaults {
	public static final String RESOURCE = "/defaults.properties";

	private static volatile Properties instance;

	private InstallationDefaults() {
	}

	/** Installation defaults, loaded once; empty if resource is missing. Returned properties must not be changed. */
	public static Properties get() {
		Properties properties = instance;
		if (properties == null) {
			synchronized (InstallationDefaults.class) {
				properties = instance;
				if (properties == null) {
					properties = load(InstallationDefaults.class.getResourceAsStream(RESOURCE));
					instance = properties;
				}
			}
		}
		return properties;
	}

	/** Load UTF-8 properties from stream, closing it; empty properties if stream is null. */
	static Properties load(InputStream stream) {
		Properties properties = new Properties();
		if (stream == null) {
			return properties;
		}
		try (Reader reader = new InputStreamReader(stream, UTF_8)) {
			properties.load(reader);
		} catch (IOException e) {
			throw new UncheckedIOException("Fail to load installation defaults " + RESOURCE, e);
		}
		return properties;
	}
}
