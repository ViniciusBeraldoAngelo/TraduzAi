package br.com.traduzai.article;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import br.com.traduzai.source.SourceType;

public interface ArticleRepository extends JpaRepository<Article, Long> {

    boolean existsByExternalUrl(String externalUrl);

    Optional<Article> findByExternalUrl(String externalUrl);

    @Query(value = "select a from Article a join fetch a.source join fetch a.topic where a.topic.id in :topicIds",
           countQuery = "select count(a) from Article a where a.topic.id in :topicIds")
    Page<Article> findFeedByTopics(@Param("topicIds") Collection<Long> topicIds, Pageable pageable);

    @Query(value = "select a from Article a join fetch a.source join fetch a.topic",
           countQuery = "select count(a) from Article a")
    Page<Article> findFeed(Pageable pageable);

    @Query("select a from Article a join fetch a.source join fetch a.topic where a.id = :id")
    Optional<Article> findWithSourceAndTopic(@Param("id") Long id);

    /**
     * Apaga artigos buscados antes da data, exceto os da fonte informada (texto colado).
     * Parágrafos e glossários caem junto (ON DELETE CASCADE); o histórico de prática
     * continua, porque guarda uma cópia do texto.
     */
    @Transactional
    @Modifying
    @Query("""
            delete from Article a
            where a.fetchedAt < :cutoff
              and a.source.id not in (select s.id from NewsSource s where s.type = :keepType)
            """)
    int deleteFetchedBefore(@Param("cutoff") Instant cutoff, @Param("keepType") SourceType keepType);
}
