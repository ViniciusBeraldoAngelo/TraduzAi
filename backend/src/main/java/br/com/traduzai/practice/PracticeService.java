package br.com.traduzai.practice;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.traduzai.ai.Evaluation;
import br.com.traduzai.ai.EvaluationRequest;
import br.com.traduzai.ai.GlossaryTerm;
import br.com.traduzai.ai.TranslationEvaluator;
import br.com.traduzai.article.Article;
import br.com.traduzai.article.ArticleRepository;
import br.com.traduzai.article.ContentLevel;
import br.com.traduzai.article.Glossary;
import br.com.traduzai.article.GlossaryLanguage;
import br.com.traduzai.article.GlossaryRepository;
import br.com.traduzai.article.Paragraph;
import br.com.traduzai.article.ParagraphRepository;
import br.com.traduzai.common.BusinessRuleException;
import br.com.traduzai.common.NotFoundException;
import br.com.traduzai.common.PracticeCalendar;
import br.com.traduzai.practice.PracticeDtos.AttemptResponse;
import br.com.traduzai.practice.PracticeDtos.DailyGoal;
import br.com.traduzai.practice.PracticeDtos.DraftResponse;
import br.com.traduzai.practice.PracticeDtos.ParagraphGlossary;
import br.com.traduzai.practice.PracticeDtos.PracticeSessionResponse;
import br.com.traduzai.practice.PracticeDtos.SaveArticleDraftRequest;
import br.com.traduzai.practice.PracticeDtos.SaveDraftRequest;
import br.com.traduzai.practice.PracticeDtos.SessionParagraph;
import br.com.traduzai.practice.PracticeDtos.SubmitArticleAttemptRequest;
import br.com.traduzai.practice.PracticeDtos.SubmitAttemptRequest;
import br.com.traduzai.practice.PracticeDtos.SubmitAttemptResponse;
import br.com.traduzai.practice.PracticeDtos.WholeArticle;
import br.com.traduzai.settings.SettingsService;
import tools.jackson.databind.json.JsonMapper;

/**
 * Regras da prática. As chamadas à IA acontecem sempre fora de transação (podem levar
 * segundos); leituras e gravações no banco ficam em transações curtas antes e depois.
 * Tudo o que vem da IA (tradução para o português e glossários) fica guardado e só é
 * gerado uma vez por parágrafo.
 */
@Service
public class PracticeService {

    /** Parágrafos por chamada à IA ao traduzir ou montar glossários em lote. */
    static final int AI_BATCH_SIZE = 15;

    private final ArticleRepository articleRepository;
    private final ParagraphRepository paragraphRepository;
    private final GlossaryRepository glossaryRepository;
    private final PracticeAttemptRepository attemptRepository;
    private final PracticeDraftRepository draftRepository;
    private final ArticleDraftRepository articleDraftRepository;
    private final TranslationEvaluator evaluator;
    private final TransactionTemplate transaction;
    private final JsonMapper json;
    private final PracticeCalendar calendar;
    private final AttemptMapper attemptMapper;
    private final SettingsService settingsService;

    public PracticeService(ArticleRepository articleRepository, ParagraphRepository paragraphRepository,
                           GlossaryRepository glossaryRepository, PracticeAttemptRepository attemptRepository,
                           PracticeDraftRepository draftRepository, ArticleDraftRepository articleDraftRepository,
                           TranslationEvaluator evaluator,
                           TransactionTemplate transaction, JsonMapper json, PracticeCalendar calendar,
                           SettingsService settingsService, AttemptMapper attemptMapper) {
        this.articleRepository = articleRepository;
        this.paragraphRepository = paragraphRepository;
        this.glossaryRepository = glossaryRepository;
        this.attemptRepository = attemptRepository;
        this.draftRepository = draftRepository;
        this.articleDraftRepository = articleDraftRepository;
        this.evaluator = evaluator;
        this.transaction = transaction;
        this.json = json;
        this.calendar = calendar;
        this.settingsService = settingsService;
        this.attemptMapper = attemptMapper;
    }

    /** Tudo o que a tela de prática precisa para um artigo num sentido. */
    public PracticeSessionResponse session(Long articleId, TranslationDirection direction) {
        if (direction == TranslationDirection.PT_EN) {
            ensurePortuguese(articleId);
        }
        return transaction.execute(status -> {
            Article article = practicableArticle(articleId);
            Map<Long, PracticeDraft> drafts = draftRepository.findByArticle(articleId, direction).stream()
                    .collect(Collectors.toMap(d -> d.getParagraph().getId(), Function.identity()));
            Map<Long, List<AttemptResponse>> attempts = new HashMap<>();
            List<AttemptResponse> articleAttempts = new ArrayList<>();
            for (PracticeAttempt attempt : attemptRepository.findSession(articleId, direction)) {
                if (attempt.getUnit() == PracticeUnit.ARTICLE) {
                    articleAttempts.add(attemptMapper.toResponse(attempt));
                } else if (attempt.getParagraph() != null) {
                    attempts.computeIfAbsent(attempt.getParagraph().getId(), k -> new ArrayList<>()).add(attemptMapper.toResponse(attempt));
                }
            }

            List<SessionParagraph> paragraphs = article.getParagraphs().stream().map(p -> {
                PracticeDraft draft = drafts.get(p.getId());
                return new SessionParagraph(p.getId(), p.getPosition(), sourceText(p, direction),
                        draft == null ? null : draft.getText(),
                        draft == null ? null : draft.getUpdatedAt(),
                        attempts.getOrDefault(p.getId(), List.of()));
            }).toList();

            ArticleDraft articleDraft = articleDraftRepository.findByArticleIdAndDirection(articleId, direction).orElse(null);
            WholeArticle wholeArticle = new WholeArticle(
                    articleDraft == null ? null : articleDraft.getText(),
                    articleDraft == null ? null : articleDraft.getUpdatedAt(),
                    articleAttempts);

            return new PracticeSessionResponse(article.getId(), article.getTitle(), article.getAuthor(),
                    article.getSource().getName(), article.getExternalUrl(), direction, paragraphs, wholeArticle,
                    dailyGoalNow());
        });
    }

    /** Salva (ou apaga, se vier vazio) o rascunho de um parágrafo. */
    public DraftResponse saveDraft(SaveDraftRequest request) {
        return transaction.execute(status -> {
            Paragraph paragraph = paragraphRepository.findById(request.paragraphId())
                    .orElseThrow(() -> new NotFoundException("Parágrafo", request.paragraphId()));
            var existing = draftRepository.findByParagraphIdAndDirection(paragraph.getId(), request.direction());
            if (request.text().isBlank()) {
                existing.ifPresent(draftRepository::delete);
                return new DraftResponse(null);
            }
            Instant now = calendar.now();
            PracticeDraft draft = existing.orElseGet(() -> new PracticeDraft(paragraph, request.direction(), request.text(), now));
            draft.update(request.text(), now);
            draftRepository.save(draft);
            return new DraftResponse(now);
        });
    }

    /** Salva (ou apaga, se vier vazio) o rascunho do artigo inteiro. */
    public DraftResponse saveArticleDraft(SaveArticleDraftRequest request) {
        return transaction.execute(status -> {
            Article article = articleRepository.findById(request.articleId())
                    .orElseThrow(() -> new NotFoundException("Artigo", request.articleId()));
            var existing = articleDraftRepository.findByArticleIdAndDirection(article.getId(), request.direction());
            if (request.text().isBlank()) {
                existing.ifPresent(articleDraftRepository::delete);
                return new DraftResponse(null);
            }
            Instant now = calendar.now();
            ArticleDraft draft = existing.orElseGet(() -> new ArticleDraft(article, request.direction(), request.text(), now));
            draft.update(request.text(), now);
            articleDraftRepository.save(draft);
            return new DraftResponse(now);
        });
    }

    /**
     * Corrige a tradução do artigo inteiro numa chamada só. O texto de origem é
     * o artigo com os parágrafos separados por uma linha em branco.
     */
    public SubmitAttemptResponse submitArticle(SubmitArticleAttemptRequest request) {
        if (request.direction() == TranslationDirection.PT_EN) {
            ensurePortuguese(request.articleId());
        }
        ArticleTexts texts = transaction.execute(status -> {
            Article article = practicableArticle(request.articleId());
            List<Paragraph> paragraphs = article.getParagraphs();
            return new ArticleTexts(
                    joinParagraphs(paragraphs, TranslationDirection.EN_PT),
                    request.direction() == TranslationDirection.PT_EN
                            ? joinParagraphs(paragraphs, TranslationDirection.PT_EN) : null,
                    paragraphs.size());
        });

        String text = request.text().strip();
        EvaluationRequest evaluationRequest = request.direction() == TranslationDirection.EN_PT
                ? new EvaluationRequest(TranslationDirection.EN_PT, texts.english(), null, text, true)
                : new EvaluationRequest(TranslationDirection.PT_EN, texts.portuguese(), texts.english(), text, true);
        Evaluation evaluation = evaluator.evaluate(evaluationRequest);

        return transaction.execute(status -> {
            Article article = articleRepository.findById(request.articleId())
                    .orElseThrow(() -> new NotFoundException("Artigo", request.articleId()));
            PracticeAttempt attempt = PracticeAttempt.wholeArticle(article, request.direction(),
                    evaluationRequest.sourceText(), text,
                    request.helpUsedCount() == null ? 0 : request.helpUsedCount(), texts.paragraphCount());
            attempt.applyCorrection(evaluation.score(), evaluation.suggestedTranslation(),
                    json.writeValueAsString(evaluation.vocabulary()),
                    evaluation.errors().stream()
                            .map(e -> new AttemptError(e.type(), e.excerpt(), e.correction(), e.explanation()))
                            .toList());
            attemptRepository.saveAndFlush(attempt);
            articleDraftRepository.findByArticleIdAndDirection(article.getId(), request.direction())
                    .ifPresent(articleDraftRepository::delete);
            return new SubmitAttemptResponse(attemptMapper.toResponse(attempt), dailyGoalNow());
        });
    }

    /** Envia a tradução para a IA, grava a tentativa e descarta o rascunho. */
    public SubmitAttemptResponse submit(SubmitAttemptRequest request) {
        ParagraphTexts texts = transaction.execute(status -> {
            Paragraph paragraph = paragraphRepository.findById(request.paragraphId())
                    .orElseThrow(() -> new NotFoundException("Parágrafo", request.paragraphId()));
            Article article = paragraph.getArticle();
            if (article.getContentLevel() != ContentLevel.FULL) {
                throw new BusinessRuleException("Esse artigo ainda não tem o texto completo");
            }
            return new ParagraphTexts(article.getId(), paragraph.getTextEn(), paragraph.getTextPtAi());
        });

        String portuguese = texts.portuguese();
        if (request.direction() == TranslationDirection.PT_EN && portuguese == null) {
            ensurePortuguese(texts.articleId());
            portuguese = transaction.execute(status ->
                    paragraphRepository.findById(request.paragraphId()).orElseThrow().getTextPtAi());
        }

        String text = request.text().strip();
        EvaluationRequest evaluationRequest = request.direction() == TranslationDirection.EN_PT
                ? new EvaluationRequest(TranslationDirection.EN_PT, texts.english(), null, text)
                : new EvaluationRequest(TranslationDirection.PT_EN, portuguese, texts.english(), text);
        Evaluation evaluation = evaluator.evaluate(evaluationRequest);

        String sourceText = evaluationRequest.sourceText();
        return transaction.execute(status -> {
            Paragraph paragraph = paragraphRepository.findById(request.paragraphId()).orElseThrow();
            PracticeAttempt attempt = new PracticeAttempt(paragraph.getArticle(), paragraph, request.direction(),
                    PracticeUnit.PARAGRAPH, sourceText, text,
                    request.helpUsedCount() == null ? 0 : request.helpUsedCount());
            attempt.applyCorrection(evaluation.score(), evaluation.suggestedTranslation(),
                    json.writeValueAsString(evaluation.vocabulary()),
                    evaluation.errors().stream()
                            .map(e -> new AttemptError(e.type(), e.excerpt(), e.correction(), e.explanation()))
                            .toList());
            attemptRepository.saveAndFlush(attempt);
            draftRepository.findByParagraphIdAndDirection(paragraph.getId(), request.direction())
                    .ifPresent(draftRepository::delete);
            return new SubmitAttemptResponse(attemptMapper.toResponse(attempt), dailyGoalNow());
        });
    }

    /** Glossário do modo ajuda para todos os parágrafos do artigo, gerando só o que falta. */
    public List<ParagraphGlossary> glossary(Long articleId, GlossaryLanguage language) {
        if (language == GlossaryLanguage.PT) {
            ensurePortuguese(articleId);
        }
        List<ParagraphText> missing = transaction.execute(status -> {
            Article article = practicableArticle(articleId);
            List<ParagraphText> result = new ArrayList<>();
            for (Paragraph p : article.getParagraphs()) {
                if (glossaryRepository.findByParagraphIdAndLang(p.getId(), language).isEmpty()) {
                    result.add(new ParagraphText(p.getId(), language == GlossaryLanguage.EN ? p.getTextEn() : p.getTextPtAi()));
                }
            }
            return result;
        });

        for (List<ParagraphText> batch : batches(missing)) {
            List<List<GlossaryTerm>> generated = evaluator.glossaries(batch.stream().map(ParagraphText::text).toList(), language);
            transaction.executeWithoutResult(status -> {
                for (int i = 0; i < batch.size(); i++) {
                    Long paragraphId = batch.get(i).paragraphId();
                    if (glossaryRepository.findByParagraphIdAndLang(paragraphId, language).isEmpty()) {
                        glossaryRepository.save(new Glossary(paragraphRepository.getReferenceById(paragraphId), language,
                                json.writeValueAsString(generated.get(i))));
                    }
                }
            });
        }

        return transaction.execute(status -> practicableArticle(articleId).getParagraphs().stream()
                .map(p -> new ParagraphGlossary(p.getId(), glossaryRepository.findByParagraphIdAndLang(p.getId(), language)
                        .map(g -> attemptMapper.readTerms(g.getEntries()))
                        .orElse(List.of())))
                .toList());
    }

    /** Gera e guarda a tradução para o português dos parágrafos que ainda não têm. */
    void ensurePortuguese(Long articleId) {
        List<ParagraphText> missing = transaction.execute(status -> practicableArticle(articleId).getParagraphs().stream()
                .filter(p -> p.getTextPtAi() == null)
                .map(p -> new ParagraphText(p.getId(), p.getTextEn()))
                .toList());

        for (List<ParagraphText> batch : batches(missing)) {
            List<String> translated = evaluator.translateToPortuguese(batch.stream().map(ParagraphText::text).toList());
            transaction.executeWithoutResult(status -> {
                for (int i = 0; i < batch.size(); i++) {
                    paragraphRepository.findById(batch.get(i).paragraphId()).orElseThrow().setTextPtAi(translated.get(i));
                }
            });
        }
    }

    private Article practicableArticle(Long articleId) {
        Article article = articleRepository.findWithSourceAndTopic(articleId)
                .orElseThrow(() -> new NotFoundException("Artigo", articleId));
        if (article.getContentLevel() != ContentLevel.FULL || article.getParagraphs().isEmpty()) {
            throw new BusinessRuleException("Esse artigo só tem o resumo. Cole o texto completo para praticar.");
        }
        return article;
    }

    private DailyGoal dailyGoalNow() {
        Instant startOfToday = calendar.startOf(calendar.today());
        return new DailyGoal(attemptRepository.countParagraphsPracticedSince(startOfToday), settingsService.dailyGoal());
    }

    private static String joinParagraphs(List<Paragraph> paragraphs, TranslationDirection direction) {
        return paragraphs.stream()
                .sorted(Comparator.comparingInt(Paragraph::getPosition))
                .map(p -> sourceText(p, direction))
                .collect(Collectors.joining("\n\n"));
    }

    private static String sourceText(Paragraph paragraph, TranslationDirection direction) {
        return direction == TranslationDirection.EN_PT ? paragraph.getTextEn() : paragraph.getTextPtAi();
    }

    private static <T> List<List<T>> batches(List<T> items) {
        List<List<T>> result = new ArrayList<>();
        for (int i = 0; i < items.size(); i += AI_BATCH_SIZE) {
            result.add(items.subList(i, Math.min(items.size(), i + AI_BATCH_SIZE)));
        }
        return result;
    }

    private record ArticleTexts(String english, String portuguese, int paragraphCount) {
    }

    private record ParagraphTexts(Long articleId, String english, String portuguese) {
    }

    private record ParagraphText(Long paragraphId, String text) {
    }
}
