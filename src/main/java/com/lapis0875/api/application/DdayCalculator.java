package com.lapis0875.api.application;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** Computes days left and Korean D-day labels in {@code Asia/Seoul}. */
public final class DdayCalculator {

	public static final ZoneId KST = ZoneId.of("Asia/Seoul");

	private static final String UNKNOWN_LABEL = "마감일 미정";

	private DdayCalculator() {
	}

	public static Integer daysLeft(LocalDate deadline, LocalDate today) {
		if (deadline == null) {
			return null;
		}
		return (int) ChronoUnit.DAYS.between(today, deadline);
	}

	public static String label(Integer daysLeft) {
		if (daysLeft == null) {
			return UNKNOWN_LABEL;
		}
		if (daysLeft == 0) {
			return "D-DAY";
		}
		if (daysLeft > 0) {
			return "D-" + daysLeft;
		}
		return "D+" + Math.abs((long) daysLeft);
	}
}
