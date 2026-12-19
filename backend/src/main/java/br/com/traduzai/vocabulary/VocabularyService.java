package br.com.traduzai.vocabulary;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.traduzai.common.NotFoundException;
import br.com.traduzai.practice.PracticeAttempt;
import br.com.traduzai.practice.PracticeAttemptRepository;

@Service
public class VocabularyService {

    private final VocabularyItemRepository vocabularyRepository;
    private final PracticeAttemptRepository attemptRepository;

    public VocabularyService(VocabularyItemRepository vocabularyRepository, PracticeAttemptRepository attemptRepository) {
        this.vocabularyRepository = vocabularyRepository;
        this.attemptRepository = attemptRepository;
    }

    /** Resultado de salvar: o item e se ele acabou de ser criado. */
    public record SaveResult(VocabularyResponse item, boolean created) {
    }

    /** Salvar um termo que já existe não duplica: devolve o que já estava salvo. */
    @Transactional
    public SaveResult save(VocabularyRequest request) {
        String term = request.term().strip();
        var existing = vocabularyRepository.findFirstByTermIgnoreCase(term);
        if (existing.isPresent()) {
            return new SaveResult(VocabularyResponse.from(existing.get()), false);
        }
        PracticeAttempt attempt = request.attemptId() == null ? null
                : attemptRepository.findById(request.attemptId()).orElse(null);
        String example = request.exampleSentence() == null || request.exampleSentence().isBlank()
                ? null : request.exampleSentence().strip();
        VocabularyItem item = vocabularyRepository.save(
                new VocabularyItem(term, request.translation().strip(), example, attempt));
        return new SaveResult(VocabularyResponse.from(item), true);
    }

    @Transactional(readOnly = true)
    public List<VocabularyResponse> list() {
        return vocabularyRepository.findAllByOrderByCreatedAtDesc().stream().map(VocabularyResponse::from).toList();
    }

    @Transactional
    public void delete(Long id) {
        VocabularyItem item = vocabularyRepository.findById(id).orElseThrow(() -> new NotFoundException("Palavra", id));
        vocabularyRepository.delete(item);
    }
}
