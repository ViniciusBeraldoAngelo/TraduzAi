package br.com.traduzai.vocabulary;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VocabularyItemRepository extends JpaRepository<VocabularyItem, Long> {

    Optional<VocabularyItem> findFirstByTermIgnoreCase(String term);

    List<VocabularyItem> findAllByOrderByCreatedAtDesc();
}
