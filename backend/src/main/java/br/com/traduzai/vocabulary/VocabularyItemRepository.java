package br.com.traduzai.vocabulary;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VocabularyItemRepository extends JpaRepository<VocabularyItem, Long> {

    boolean existsByTermIgnoreCase(String term);

    List<VocabularyItem> findAllByOrderByCreatedAtDesc();
}
