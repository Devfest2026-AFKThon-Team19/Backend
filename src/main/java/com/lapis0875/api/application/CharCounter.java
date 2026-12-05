package com.lapis0875.api.application;

import java.text.Normalizer;

/** Counts characters using NFC normalization, CRLF-to-LF normalization, and Unicode code points. */
public final class CharCounter {

	private CharCounter() {
	}

	public static int withSpaces(String text) {
		String normalized = normalize(text);
		return normalized.codePointCount(0, normalized.length());
	}

	public static int withoutSpaces(String text) {
		String normalized = normalize(text);
		return (int) normalized.codePoints()
				.filter(cp -> !Character.isWhitespace(cp) && !Character.isSpaceChar(cp))
				.count();
	}

	private static String normalize(String text) {
		if (text == null || text.isEmpty()) {
			return "";
		}
		return Normalizer.normalize(text, Normalizer.Form.NFC).replace("\r\n", "\n");
	}
}
