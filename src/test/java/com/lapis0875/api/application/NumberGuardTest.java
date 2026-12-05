package com.lapis0875.api.application;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NumberGuardTest {

	@Test
	void comparesNumbersAsNormalizedSet() {
		assertThat(NumberGuard.unsupported("팀원 3명과 협업했습니다.", "팀원 30명과 협업"))
				.containsExactly("3");
		assertThat(NumberGuard.unsupported("가입자 1,200명을 모았습니다.", "가입자 1200명 달성"))
				.isEmpty();
		assertThat(NumberGuard.unsupported("가입자 1200명을 모았습니다.", "가입자 1,200명 달성"))
				.isEmpty();
	}

	@Test
	void supportsDecimalNumbersAndRejectsMismatch() {
		assertThat(NumberGuard.unsupported("응답 시간 1,200.5ms 달성", "1200.5ms로 단축"))
				.isEmpty();
		assertThat(NumberGuard.unsupported("학점 3.5점", "3점과 5점"))
				.containsExactly("3.5");
	}

	@Test
	void ignoresNumbersInsideBlankPlaceholders() {
		assertThat(NumberGuard.unsupported("서비스를 출시해 [빈칸: 3개월 성과 50%]를 기록했습니다.", "서비스를 출시함"))
				.isEmpty();
		assertThat(NumberGuard.unsupported("가입자 150명과 [빈칸: 3개월 성과]", "가입자 120명"))
				.containsExactly("150");
	}

	@Test
	void handlesNullAndNoNumberTexts() {
		assertThat(NumberGuard.unsupported(null, "120")).isEmpty();
		assertThat(NumberGuard.unsupported("숫자가 없는 문장입니다.", null)).isEmpty();
		assertThat(NumberGuard.unsupported("가입자 120명", null)).containsExactly("120");
	}
}
