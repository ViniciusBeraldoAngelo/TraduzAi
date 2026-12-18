package br.com.traduzai.article;

import java.net.URI;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.traduzai.common.BusinessRuleException;
import br.com.traduzai.common.NotFoundException;
import br.com.traduzai.common.PageResponse;
import br.com.traduzai.source.NewsSource;
import br.com.traduzai.source.NewsSourceRepository;
import br.com.traduzai.source.SourceType;
import br.com.traduzai.topic.Topic;
import br.com.traduzai.topic.TopicRepository;
import br.com.traduzai.topic.TopicService;

@Service
public class ArticleService {

    static final int MAX_PAGE_SIZE = 50;
    private static final Sort FEED_ORDER = Sort.by(
            Sort.Order.desc("publishedAt").nullsLast(),
            Sort.Order.desc("id"));

    private final ArticleRepository articleRepository;
    private final TopicRepository topicRepository;
    private final TopicService topicService;
    private final NewsSourceRepository sourceRepository;

    public ArticleService(ArticleRepository articleRepository, TopicRepository topicRepository,
                          TopicService topicService, NewsSourceRepository sourceRepository) {
        this.articleRepository = articleRepository;
        this.topicRepository = topicRepository;
        this.topicService = topicService;
        this.sourceRepository = sourceRepository;
    }

    /**
     * Feed de artigos, do mais recente para o mais antigo. Sem tema informado, usa os
     * temas selecionados; sem nenhum selecionado, mostra todos.
     */
    @Transactional(readOnly = true)
    public PageResponse<ArticleSummaryResponse> feed(Long topicId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE), FEED_ORDER);

        if (topicId != null) {
            topicService.getEntity(topicId);
            return PageResponse.of(articleRepository.findFeedByTopics(List.of(topicId), pageable),
                    ArticleSummaryResponse::from);
        }

        List<Long> selected = topicRepository.findBySelectedTrue().stream().map(Topic::getId).toList();
        var result = selected.isEmpty()
                ? articleRepository.findFeed(pageable)
                : articleRepository.findFeedByTopics(selected, pageable);
        return PageResponse.of(result, ArticleSummaryResponse::from);
    }

    @Transactional(readOnly = true)
    public ArticleDetailResponse detail(Long id) {
        Article article = getWithSource(id);
        article.getParagraphs().size(); // carrega os parágrafos dentro da transação
        return ArticleDetailResponse.from(article);
    }

    @Transactional
    public ArticleDetailResponse createManual(ManualArticleRequest request) {
        String url = blankToNull(request.url());
        if (url != null) {
            if (!isHttpUrl(url)) {
                throw new BusinessRuleException("O link do artigo precisa começar com http:// ou https://");
            }
            articleRepository.findByExternalUrl(url).ifPresent(existing -> {
                throw new BusinessRuleException("Esse artigo já está no app (id " + existing.getId() + ")");
            });
        }

        List<String> paragraphs = TextSplitter.splitParagraphs(request.text());
        if (paragraphs.isEmpty()) {
            throw new BusinessRuleException("O texto colado está vazio");
        }

        NewsSource manual = sourceRepository.findFirstByType(SourceType.MANUAL)
                .orElseThrow(() -> new IllegalStateException("Fonte de texto colado não cadastrada"));
        Topic topic = topicService.getEntity(request.topicId());

        String summary = paragraphs.getFirst().length() <= 600
                ? paragraphs.getFirst()
                : paragraphs.getFirst().substring(0, 599) + "…";
        Article article = new Article(manual, topic, url, request.title().strip(),
                blankToNull(request.author()), summary, null);
        article.replaceContent(paragraphs);
        articleRepository.saveAndFlush(article);
        return ArticleDetailResponse.from(article);
    }

    @Transactional
    public ArticleDetailResponse replaceContent(Long id, ArticleContentRequest request) {
        Article article = getWithSource(id);
        if (article.getContentLevel() == ContentLevel.FULL) {
            throw new BusinessRuleException("Esse artigo já tem o texto completo");
        }
        List<String> paragraphs = TextSplitter.splitParagraphs(request.text());
        if (paragraphs.isEmpty()) {
            throw new BusinessRuleException("O texto colado está vazio");
        }
        article.replaceContent(paragraphs);
        articleRepository.flush(); // gera os ids dos parágrafos novos para a resposta
        return ArticleDetailResponse.from(article);
    }

    private Article getWithSource(Long id) {
        return articleRepository.findWithSourceAndTopic(id)
                .orElseThrow(() -> new NotFoundException("Artigo", id));
    }

    private static boolean isHttpUrl(String value) {
        try {
            URI uri = URI.create(value);
            return uri.getHost() != null && ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
