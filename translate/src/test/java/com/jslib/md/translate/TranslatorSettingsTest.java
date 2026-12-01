package com.jslib.md.translate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import java.util.Properties;

import org.junit.After;
import org.junit.Test;

public class TranslatorSettingsTest {
	/** Setting name not used by environment, so that tests do not depend on developer environment. */
	private static final String NAME = "MDT_TEST_SETTING";

	@After
	public void afterTest() {
		System.clearProperty(NAME);
	}

	@Test
	public void GivenOnlyInstallationDefault_WhenSetting_ThenUseDefault() {
		assertThat(TranslatorSettings.setting(NAME, null, defaults("http://jarvis.local/v1")), equalTo("http://jarvis.local/v1"));
	}

	@Test
	public void GivenSystemPropertyAndDefault_WhenSetting_ThenSystemPropertyWins() {
		System.setProperty(NAME, "http://property/v1");
		assertThat(TranslatorSettings.setting(NAME, null, defaults("http://jarvis.local/v1")), equalTo("http://property/v1"));
	}

	@Test
	public void GivenEnvironmentPropertyAndDefault_WhenSetting_ThenEnvironmentWins() {
		System.setProperty(NAME, "http://property/v1");
		assertThat(TranslatorSettings.setting(NAME, "http://environment/v1", defaults("http://jarvis.local/v1")), equalTo("http://environment/v1"));
	}

	@Test
	public void GivenBlankValues_WhenSetting_ThenFallBack() {
		System.setProperty(NAME, " ");
		assertThat(TranslatorSettings.setting(NAME, "", defaults("http://jarvis.local/v1")), equalTo("http://jarvis.local/v1"));
		assertThat(TranslatorSettings.setting(NAME, "", new Properties()), nullValue());
	}

	@Test
	public void GivenNoInstallationDefaults_WhenBaseUrl_ThenLocalLlamaServer() {
		// test class path has no defaults.properties; skip if developer environment sets base URL
		if (System.getenv("OPENAI_BASE_URL") == null && System.getProperty("OPENAI_BASE_URL") == null) {
			assertThat(TranslatorSettings.baseUrl(), equalTo("http://localhost:8080/v1"));
		}
	}

	private static Properties defaults(String value) {
		Properties defaults = new Properties();
		defaults.setProperty(NAME, value);
		return defaults;
	}
}
