package br.com.traduzai.practice;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PracticeDraftRepository extends JpaRepository<PracticeDraft, Long> {

    Optional<PracticeDraft> findByParagraphIdAndDirection(Long paragraphId, TranslationDirection direction);

    @Query("select d from PracticeDraft d where d.paragraph.article.id = :articleId and d.direction = :direction")
    List<PracticeDraft> findByArticle(@Param("articleId") Long articleId, @Param("direction") TranslationDirection direction);
}
