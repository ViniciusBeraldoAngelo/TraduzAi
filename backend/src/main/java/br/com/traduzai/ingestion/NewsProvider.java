package br.com.traduzai.ingestion;

import java.util.List;

import br.com.traduzai.source.NewsSource;
import br.com.traduzai.source.SourceType;

/**
 * Contrato de todo provedor de notícias. Cada tipo de fonte tem uma implementação
 * que converte o formato do site para {@link FetchedArticle}.
 */
public interface NewsProvider {

    boolean supports(SourceType type);

    /** Busca os artigos mais recentes da fonte. Lança {@link FeedFetchException} se falhar. */
    List<FetchedArticle> fetchLatest(NewsSource source);
}
