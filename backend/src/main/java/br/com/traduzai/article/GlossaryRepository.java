package br.com.traduzai.article;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GlossaryRepository extends JpaRepository<Glossary, Long> {

    Optional<Glossary> findByParagraphIdAndLang(Long paragraphId, GlossaryLanguage lang);
}
