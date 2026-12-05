package com.lapis0875.api.application;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import com.lapis0875.api.ai.AiAnalysis;
import com.lapis0875.api.ai.AiDraftRequest;
import com.lapis0875.api.ai.AiDraftSet;
import com.lapis0875.api.ai.ApplicationAi;
import com.lapis0875.api.common.AiUnavailableException;
import com.lapis0875.api.common.ApplicationNotFoundException;
import com.lapis0875.api.common.InvalidRequestException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ApplicationService {

	private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);
	private static final long SHORTEN_RETRY_BUDGET_MS = 10_000L;

	private static final Comparator<Application> LIST_ORDER = Comparator
			.comparing(Application::getDeadline, Comparator.nullsLast(Comparator.naturalOrder()))
			.thenComparing(Application::getId, Comparator.reverseOrder());

	private final ApplicationRepository repository;
	private final ApplicationMapper mapper;
	private final ApplicationAi applicationAi;
	private final TransactionTemplate transactionTemplate;

	public ApplicationService(
			ApplicationRepository repository,
			ApplicationMapper mapper,
			ApplicationAi applicationAi,
			TransactionTemplate transactionTemplate) {
		this.repository = repository;
		this.mapper = mapper;
		this.applicationAi = applicationAi;
		this.transactionTemplate = transactionTemplate;
	}

	/** Runs the AI analysis outside any DB transaction; nothing is saved if the AI call fails. */
	public ApplicationResponse create(String ownerEmail, ApplicationCreateRequest request) {
		LocalDate today = LocalDate.now(DdayCalculator.KST);
		AiAnalysis ai = applicationAi.analyze(request.postingText(), request.memoText(), today);
		AnalysisResult assembled = AnalysisAssembler.assemble(
				ai, request.postingText(), request.memoText(), request.deadline());
		String analysisJson = mapper.writeAnalysis(assembled.analysis());

		Application saved = transactionTemplate.execute(tx -> repository.save(new Application(
				ownerEmail,
				assembled.companyName(),
				assembled.positionTitle(),
				assembled.deadline(),
				assembled.analysis().questions().size(),
				request.postingText(),
				request.memoText(),
				analysisJson)));
		return mapper.toResponse(saved);
	}

	@Transactional(readOnly = true)
	public ApplicationResponse get(String ownerEmail, Long id) {
		return mapper.toResponse(findOwned(ownerEmail, id));
	}

	@Transactional(readOnly = true)
	public List<ApplicationSummaryResponse> list(String ownerEmail) {
		return repository.findAllByOwnerEmail(ownerEmail).stream()
				.sorted(LIST_ORDER)
				.map(mapper::toSummary)
				.toList();
	}

	/**
	 * Validates and saves submitted answers in a short transaction before calling the AI outside
	 * any transaction, runs at most one shorten retry when eligible, then persists the drafts.
	 */
	public ApplicationResponse createDrafts(String ownerEmail, Long id, DraftCreateRequest request) {
		DraftPrep prep = transactionTemplate.execute(tx -> {
			Application app = findOwned(ownerEmail, id);
			AnalysisData existing = mapper.readAnalysis(app.getAnalysisJson());
			AnalysisData updated = applyAnswers(existing, request.answers());
			if (!request.answers().isEmpty()) {
				app.updateAnalysisJson(mapper.writeAnalysis(updated));
				repository.save(app);
			}
			return new DraftPrep(app.getCompanyName(), app.getPositionTitle(), updated);
		});

		AiDraftRequest initialRequest = DraftAssembler.toAiRequest(
				prep.companyName(), prep.positionTitle(), prep.analysis(), null);
		long startNanos = System.nanoTime();
		AiDraftSet initialSet = applicationAi.draft(initialRequest);
		long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);

		List<DraftResponse> drafts = DraftAssembler.assemble(initialSet, prep.analysis());
		List<DraftResponse> overLimit = drafts.stream().filter(DraftResponse::overLimit).toList();
		if (!overLimit.isEmpty() && elapsedMs <= SHORTEN_RETRY_BUDGET_MS) {
			AiDraftRequest shortenRequest = DraftAssembler.toAiRequest(
					prep.companyName(), prep.positionTitle(), prep.analysis(), overLimit);
			try {
				AiDraftSet shortenedSet = applicationAi.draft(shortenRequest);
				drafts = DraftAssembler.mergeShortened(drafts, shortenedSet, prep.analysis());
			} catch (AiUnavailableException ex) {
				log.warn("Shorten retry failed (reason={}); keeping original drafts for application {}",
						ex.reason(), id);
			}
		}

		String draftsJson = mapper.writeDrafts(drafts);
		Application saved = transactionTemplate.execute(tx -> {
			Application app = findOwned(ownerEmail, id);
			app.saveDrafts(draftsJson);
			return repository.save(app);
		});
		return mapper.toResponse(saved);
	}

	@Transactional
	public ApplicationResponse updateStatus(String ownerEmail, Long id, StatusUpdateRequest request) {
		Application app = findOwned(ownerEmail, id);
		ApplicationStatus target = request.status();
		if (target == ApplicationStatus.DRAFTED && !app.hasDrafts()) {
			throw new InvalidRequestException("status", "Cannot change status to DRAFTED without drafts");
		}
		if (target == ApplicationStatus.ANALYZED && app.hasDrafts()) {
			throw new InvalidRequestException("status", "Cannot change status to ANALYZED when drafts exist");
		}
		app.changeStatus(target);
		return mapper.toResponse(repository.save(app));
	}

	private Application findOwned(String ownerEmail, Long id) {
		return repository.findByIdAndOwnerEmail(id, ownerEmail)
				.orElseThrow(() -> new ApplicationNotFoundException(id));
	}

	private static AnalysisData applyAnswers(AnalysisData existing, List<AnswerRequest> answers) {
		List<CoachingQuestionResponse> currentQuestions = existing.coachingQuestions() != null
				? existing.coachingQuestions()
				: List.of();
		Set<String> validIds = new HashSet<>();
		for (CoachingQuestionResponse cq : currentQuestions) {
			validIds.add(cq.id());
		}

		Map<String, String> incomingById = new HashMap<>();
		for (int i = 0; i < answers.size(); i++) {
			AnswerRequest item = answers.get(i);
			String cqId = item.coachingQuestionId();
			if (!validIds.contains(cqId)) {
				throw new InvalidRequestException(
						"answers[" + i + "].coachingQuestionId",
						"Unknown coaching question id: " + cqId);
			}
			if (incomingById.containsKey(cqId)) {
				throw new InvalidRequestException(
						"answers[" + i + "].coachingQuestionId",
						"Duplicate coaching question id: " + cqId);
			}
			incomingById.put(cqId, item.answer());
		}
		if (incomingById.isEmpty()) {
			return existing;
		}

		List<CoachingQuestionResponse> updatedQuestions = currentQuestions.stream()
				.map(cq -> incomingById.containsKey(cq.id())
						? new CoachingQuestionResponse(
								cq.id(), cq.cardId(), cq.field(), cq.fieldLabel(), cq.question(),
								incomingById.get(cq.id()))
						: cq)
				.toList();
		return new AnalysisData(
				existing.deadlineSourceText(),
				existing.questions(),
				existing.requirements(),
				existing.cards(),
				updatedQuestions);
	}

	private record DraftPrep(String companyName, String positionTitle, AnalysisData analysis) {
	}
}
