package com.lapis0875.api.application;

import java.text.Normalizer;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CharCounterTest {

	@Test
	void nullAndEmptyCountZero() {
		assertThat(CharCounter.withSpaces(null)).isZero();
		assertThat(CharCounter.withoutSpaces(null)).isZero();
		assertThat(CharCounter.withSpaces("")).isZero();
		assertThat(CharCounter.withoutSpaces("")).isZero();
	}

	@Test
	void normalizesNfdToNfcBeforeCounting() {
		String nfc = "한글";
		String nfd = Normalizer.normalize(nfc, Normalizer.Form.NFD);
		assertThat(nfd.length()).isGreaterThan(nfc.length());

		assertThat(CharCounter.withSpaces(nfd)).isEqualTo(2);
		assertThat(CharCounter.withoutSpaces(nfd)).isEqualTo(2);
	}

	@Test
	void normalizesCrlfToSingleLfAndCountsSpacesAndNewlines() {
		String text = "가 나\r\n다\t라";
		// After CRLF -> LF: '가', ' ', '나', '\n', '다', '\t', '라' = 7 code points; 4 non-whitespace
		assertThat(CharCounter.withSpaces(text)).isEqualTo(7);
		assertThat(CharCounter.withoutSpaces(text)).isEqualTo(4);
	}

	@Test
	void excludesNbspAndIdeographicSpaceFromWithoutSpaces() {
		String text = "가\u00A0나\u3000다";
		assertThat(CharCounter.withSpaces(text)).isEqualTo(5);
		assertThat(CharCounter.withoutSpaces(text)).isEqualTo(3);
	}

	@Test
	void countsSurrogatePairEmojiAsOneCodePoint() {
		String text = "안녕 😀";
		assertThat(CharCounter.withSpaces(text)).isEqualTo(4);
		assertThat(CharCounter.withoutSpaces(text)).isEqualTo(3);
	}

	@Test
	void countsBlankPlaceholdersAsWritten() {
		String text = "[빈칸: 결과 수치]";
		assertThat(CharCounter.withSpaces(text)).isEqualTo(11);
		assertThat(CharCounter.withoutSpaces(text)).isEqualTo(9);
	}
}
