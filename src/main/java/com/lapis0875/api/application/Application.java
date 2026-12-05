package com.lapis0875.api.application;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.Length;

@Entity
@Table(name = "applications")
public class Application {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String ownerEmail;

	@Column(length = 200)
	private String companyName;

	@Column(length = 200)
	private String positionTitle;

	private LocalDate deadline;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private ApplicationStatus status;

	@Column(nullable = false)
	private int questionCount;

	@Column(nullable = false, length = Length.LONG32)
	private String postingText;

	@Column(nullable = false, length = Length.LONG32)
	private String memoText;

	@Column(nullable = false, length = Length.LONG32)
	private String analysisJson;

	@Column(length = Length.LONG32)
	private String draftsJson;

	@Column(nullable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	protected Application() {
	}

	public Application(
			String ownerEmail,
			String companyName,
			String positionTitle,
			LocalDate deadline,
			int questionCount,
			String postingText,
			String memoText,
			String analysisJson) {
		this.ownerEmail = ownerEmail;
		this.companyName = companyName;
		this.positionTitle = positionTitle;
		this.deadline = deadline;
		this.status = ApplicationStatus.ANALYZED;
		this.questionCount = questionCount;
		this.postingText = postingText;
		this.memoText = memoText;
		this.analysisJson = analysisJson;
		this.draftsJson = null;
		Instant now = nowSeconds();
		this.createdAt = now;
		this.updatedAt = now;
	}

	public Long getId() {
		return id;
	}

	public String getOwnerEmail() {
		return ownerEmail;
	}

	public String getCompanyName() {
		return companyName;
	}

	public String getPositionTitle() {
		return positionTitle;
	}

	public LocalDate getDeadline() {
		return deadline;
	}

	public ApplicationStatus getStatus() {
		return status;
	}

	public int getQuestionCount() {
		return questionCount;
	}

	public String getPostingText() {
		return postingText;
	}

	public String getMemoText() {
		return memoText;
	}

	public String getAnalysisJson() {
		return analysisJson;
	}

	public String getDraftsJson() {
		return draftsJson;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public boolean hasDrafts() {
		return draftsJson != null;
	}

	public void updateAnalysisJson(String analysisJson) {
		this.analysisJson = analysisJson;
		this.updatedAt = nowSeconds();
	}

	public void saveDrafts(String draftsJson) {
		this.draftsJson = draftsJson;
		if (this.status != ApplicationStatus.SUBMITTED) {
			this.status = ApplicationStatus.DRAFTED;
		}
		this.updatedAt = nowSeconds();
	}

	public void changeStatus(ApplicationStatus status) {
		this.status = status;
		this.updatedAt = nowSeconds();
	}

	private static Instant nowSeconds() {
		return Instant.now().truncatedTo(ChronoUnit.SECONDS);
	}
}
