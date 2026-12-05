package com.lapis0875.api.application;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extracts normalized number tokens and detects numbers in generated text not supported by a source. */
public final class NumberGuard {

	private static final Pattern NUMBER_TOKEN = Pattern.compile("\\d+(?:[.,]\\d+)*");
	private static final Pattern BLANK_PATTERN = Pattern.compile("\\[빈칸:[^\\]]*\\]");

	private NumberGuard() {
	}

	/**
	 * Returns number tokens occurring in {@code text} (outside {@code [빈칸: …]}) that do not occur
	 * in {@code source}. Commas inside numbers are removed before set comparison.
	 */
	public static Set<String> unsupported(String text, String source) {
		if (text == null || text.isEmpty()) {
			return Set.of();
		}
		String stripped = BLANK_PATTERN.matcher(text).replaceAll("");
		Set<String> textTokens = extractTokens(stripped);
		if (textTokens.isEmpty()) {
			return Set.of();
		}
		Set<String> sourceTokens = extractTokens(source);
		Set<String> missing = new LinkedHashSet<>();
		for (String token : textTokens) {
			if (!sourceTokens.contains(token)) {
				missing.add(token);
			}
		}
		return Collections.unmodifiableSet(missing);
	}

	static Set<String> extractTokens(String text) {
		if (text == null || text.isEmpty()) {
			return Set.of();
		}
		Set<String> tokens = new LinkedHashSet<>();
		Matcher matcher = NUMBER_TOKEN.matcher(text);
		while (matcher.find()) {
			tokens.add(matcher.group().replace(",", ""));
		}
		return Collections.unmodifiableSet(tokens);
	}
}
