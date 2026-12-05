package com.lapis0875.api.application;

import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DdayCalculatorTest {

	@Test
	void kstZoneIdIsAsiaSeoul() {
		assertThat(DdayCalculator.KST).isEqualTo(ZoneId.of("Asia/Seoul"));
	}

	@Test
	void nullDeadlineReturnsNullDaysLeftAndUnknownLabel() {
		Integer daysLeft = DdayCalculator.daysLeft(null, LocalDate.of(2026, 12, 5));
		assertThat(daysLeft).isNull();
		assertThat(DdayCalculator.label(daysLeft)).isEqualTo("마감일 미정");
	}

	@Test
	void futureDeadlineReturnsPositiveDaysLeftAndDMinusLabel() {
		LocalDate today = LocalDate.of(2026, 12, 5);
		Integer daysLeft = DdayCalculator.daysLeft(LocalDate.of(2026, 12, 19), today);
		assertThat(daysLeft).isEqualTo(14);
		assertThat(DdayCalculator.label(daysLeft)).isEqualTo("D-14");
	}

	@Test
	void sameDayReturnsZeroAndDDayLabel() {
		LocalDate today = LocalDate.of(2026, 12, 19);
		Integer daysLeft = DdayCalculator.daysLeft(today, today);
		assertThat(daysLeft).isZero();
		assertThat(DdayCalculator.label(daysLeft)).isEqualTo("D-DAY");
	}

	@Test
	void pastDeadlineReturnsNegativeDaysLeftAndDPlusLabel() {
		LocalDate today = LocalDate.of(2026, 12, 21);
		Integer daysLeft = DdayCalculator.daysLeft(LocalDate.of(2026, 12, 19), today);
		assertThat(daysLeft).isEqualTo(-2);
		assertThat(DdayCalculator.label(daysLeft)).isEqualTo("D+2");
	}
}
