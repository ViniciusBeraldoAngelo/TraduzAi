package br.com.traduzai.source;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NewsSourceRepository extends JpaRepository<NewsSource, Long> {

    @EntityGraph(attributePaths = "topic")
    List<NewsSource> findAllByOrderByNameAsc();

    List<NewsSource> findByActiveTrue();

    Optional<NewsSource> findFirstByType(SourceType type);
}
