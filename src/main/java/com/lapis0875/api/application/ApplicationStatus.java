package com.lapis0875.api.application;

/** {@code Application.status}; transitions in {@code docs/team/specs/state.md}. */
public enum ApplicationStatus {

	ANALYZED("분석 완료"),
	DRAFTED("초안 완료"),
	SUBMITTED("제출 완료");

	private final String label;

	ApplicationStatus(String label) {
		this.label = label;
	}

	/** Korean label sent as {@code statusLabel}. */
	public String label() {
		return label;
	}
}
