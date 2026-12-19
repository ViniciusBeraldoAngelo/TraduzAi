package br.com.traduzai.practice;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PracticeAttemptRepository extends JpaRepository<PracticeAttempt, Long> {

    Page<PracticeAttempt> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /** Tentativas de um artigo num sentido, das mais antigas para as mais novas. */
    @Query("""
            select distinct a from PracticeAttempt a left join fetch a.errors
            where a.article.id = :articleId and a.direction = :direction
            order by a.createdAt asc
            """)
    List<PracticeAttempt> findSession(@Param("articleId") Long articleId,
                                      @Param("direction") TranslationDirection direction);

    /** Parágrafos diferentes corrigidos desde um instante (usado na meta do dia). */
    @Query(nativeQuery = true, value = """
            select count(*) from (
                select distinct paragraph_id, direction from practice_attempt
                where created_at >= :since and paragraph_id is not null
            ) practiced
            """)
    long countParagraphsPracticedSince(@Param("since") Instant since);
}
