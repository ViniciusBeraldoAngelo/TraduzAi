package br.com.traduzai.source;

import java.net.URI;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.traduzai.common.BusinessRuleException;
import br.com.traduzai.common.NotFoundException;
import br.com.traduzai.topic.Topic;
import br.com.traduzai.topic.TopicService;

@Service
public class NewsSourceService {

    static final int DEFAULT_FETCH_INTERVAL_MIN = 180;

    private final NewsSourceRepository sourceRepository;
    private final TopicService topicService;

    public NewsSourceService(NewsSourceRepository sourceRepository, TopicService topicService) {
        this.sourceRepository = sourceRepository;
        this.topicService = topicService;
    }

    @Transactional(readOnly = true)
    public List<SourceResponse> listAll() {
        return sourceRepository.findAllByOrderByNameAsc().stream()
                .map(SourceResponse::from)
                .toList();
    }

    @Transactional
    public SourceResponse create(CreateSourceRequest request) {
        if (request.type() == SourceType.MANUAL) {
            throw new BusinessRuleException("A fonte de texto colado já existe e não pode ser duplicada");
        }

        Topic topic = request.topicId() == null ? null : topicService.getEntity(request.topicId());
        int interval = request.fetchIntervalMin() == null
                ? DEFAULT_FETCH_INTERVAL_MIN
                : request.fetchIntervalMin();

        NewsSource source = new NewsSource(
                request.name().trim(),
                request.type(),
                blankToNull(request.endpoint()),
                blankToNull(request.externalSection()),
                topic,
                interval);

        validateRules(source);
        return SourceResponse.from(sourceRepository.save(source));
    }

    @Transactional
    public SourceResponse update(Long id, UpdateSourceRequest request) {
        NewsSource source = getEntity(id);

        if (request.name() != null) {
            source.setName(request.name().trim());
        }
        if (request.endpoint() != null) {
            source.setEndpoint(blankToNull(request.endpoint()));
        }
        if (request.externalSection() != null) {
            source.setExternalSection(blankToNull(request.externalSection()));
        }
        if (request.topicId() != null) {
            source.setTopic(topicService.getEntity(request.topicId()));
        }
        if (request.active() != null) {
            source.setActive(request.active());
        }
        if (request.fetchIntervalMin() != null) {
            source.setFetchIntervalMin(request.fetchIntervalMin());
        }

        validateRules(source);
        return SourceResponse.from(source);
    }

    @Transactional(readOnly = true)
    public NewsSource getEntity(Long id) {
        return sourceRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Fonte", id));
    }

    /** Mesmas regras das constraints do banco, com mensagens claras para a API. */
    static void validateRules(NewsSource source) {
        switch (source.getType()) {
            case RSS -> {
                if (source.getEndpoint() == null || !isHttpUrl(source.getEndpoint())) {
                    throw new BusinessRuleException("Fontes RSS precisam de um endpoint http(s) válido");
                }
            }
            case GUARDIAN -> {
                if (source.getExternalSection() == null) {
                    throw new BusinessRuleException("Fontes do Guardian precisam da seção (externalSection)");
                }
            }
            case MANUAL -> {
                return;
            }
        }
        if (source.getTopic() == null) {
            throw new BusinessRuleException("Informe o tema (topicId) da fonte");
        }
    }

    private static boolean isHttpUrl(String value) {
        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme();
            return uri.getHost() != null && ("http".equals(scheme) || "https".equals(scheme));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
