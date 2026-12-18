package br.com.traduzai.article;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ArticleRepository extends JpaRepository<Article, Long> {

    boolean existsByExternalUrl(String externalUrl);
}
