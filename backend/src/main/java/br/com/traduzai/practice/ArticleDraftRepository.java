package br.com.traduzai.practice;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ArticleDraftRepository extends JpaRepository<ArticleDraft, Long> {

    Optional<ArticleDraft> findByArticleIdAndDirection(Long articleId, TranslationDirection direction);
}
