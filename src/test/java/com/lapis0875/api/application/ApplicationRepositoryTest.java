package com.lapis0875.api.application;

import java.time.LocalDate;
import java.util.List;

import com.lapis0875.api.application.QuestionResponse.Origin;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class ApplicationRepositoryTest {

	@Autowired
	ApplicationRepository repository;

	@Autowired
	ApplicationMapper mapper;

	@Test
	void persistsLongTextsAndIsolatesRowsByOwnerEmail() {
		String longPosting = "채용 공고 본문 ".repeat(1200);
		String longMemo = "경험 메모 본문 ".repeat(1200);
		AnalysisData analysis = new AnalysisData(
				null,
				List.of(new QuestionResponse("q1", 1, "지원 동기", 500, true, Origin.POSTING)),
				List.of(),
				List.of(),
				List.of());

		Application savedA = repository.saveAndFlush(new Application(
				"guest-a@guest.local",
				"하늘핀테크",
				"백엔드 개발",
				LocalDate.of(2026, 12, 19),
				1,
				longPosting,
				longMemo,
				mapper.writeAnalysis(analysis)));

		Application savedB = repository.saveAndFlush(new Application(
				"guest-b@guest.local",
				"바다로지스",
				"백엔드 개발",
				null,
				1,
				"공고 B",
				"메모 B",
				mapper.writeAnalysis(analysis)));

		assertThat(savedA.getId()).isNotNull();
		assertThat(repository.findByIdAndOwnerEmail(savedA.getId(), "guest-a@guest.local")).isPresent();
		assertThat(repository.findByIdAndOwnerEmail(savedA.getId(), "guest-b@guest.local")).isEmpty();
		assertThat(repository.findAllByOwnerEmail("guest-a@guest.local"))
				.extracting(Application::getId)
				.containsExactly(savedA.getId());
		assertThat(repository.findAllByOwnerEmail("guest-b@guest.local"))
				.extracting(Application::getId)
				.containsExactly(savedB.getId());

		Application reloaded = repository.findByIdAndOwnerEmail(savedA.getId(), "guest-a@guest.local").orElseThrow();
		assertThat(reloaded.getPostingText()).isEqualTo(longPosting);
		assertThat(reloaded.getMemoText()).isEqualTo(longMemo);
		assertThat(reloaded.getCreatedAt()).isEqualTo(savedA.getCreatedAt());
		assertThat(reloaded.getCreatedAt().getNano()).isZero();
		assertThat(mapper.toResponse(reloaded).questions()).hasSize(1);
	}

	@Test
	void saveDraftsPreservesSubmittedStatusAndUpdatesDraftsJson() {
		AnalysisData analysis = new AnalysisData(
				null,
				List.of(new QuestionResponse("q1", 1, "지원 동기", null, true, Origin.DEFAULT)),
				List.of(),
				List.of(),
				List.of());
		Application app = repository.saveAndFlush(new Application(
				"guest-c@guest.local", "하늘핀테크", "백엔드", null, 1, "공고", "메모", mapper.writeAnalysis(analysis)));

		assertThat(app.getStatus()).isEqualTo(ApplicationStatus.ANALYZED);
		assertThat(app.hasDrafts()).isFalse();

		app.saveDrafts(mapper.writeDrafts(List.of()));
		assertThat(app.getStatus()).isEqualTo(ApplicationStatus.DRAFTED);
		assertThat(app.hasDrafts()).isTrue();

		app.changeStatus(ApplicationStatus.SUBMITTED);
		assertThat(app.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);

		app.saveDrafts(mapper.writeDrafts(List.of()));
		assertThat(app.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
	}
}
