package br.com.traduzai.practice;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PracticeAttemptRepository extends JpaRepository<PracticeAttempt, Long> {

    /** Tentativas de um artigo num sentido, das mais antigas para as mais novas. */
    @Query("""
            select distinct a from PracticeAttempt a left join fetch a.errors
            where a.article.id = :articleId and a.direction = :direction
            order by a.createdAt asc
            """)
    List<PracticeAttempt> findSession(@Param("articleId") Long articleId,
                                      @Param("direction") TranslationDirection direction);

    @Query("""
            select distinct a from PracticeAttempt a
            left join fetch a.errors
            left join fetch a.article
            left join fetch a.paragraph
            where a.id in :ids
            """)
    List<PracticeAttempt> findWithErrorsByIdIn(@Param("ids") List<Long> ids);

    /**
     * Parágrafos corrigidos desde um instante (usado na meta do dia). Cada
     * parágrafo conta uma vez por sentido; um artigo inteiro conta todos os
     * parágrafos dele.
     */
    @Query(nativeQuery = true, value = """
            select coalesce(sum(weight), 0) from (
                select max(paragraph_count) as weight from practice_attempt
                where created_at >= :since and score is not null
                group by case when unit = 'ARTICLE' then 'a' || coalesce(article_id, -id) else 'p' || coalesce(paragraph_id, -id) end, direction
            ) practiced
            """)
    long countParagraphsPracticedSince(@Param("since") Instant since);
}
