package br.com.traduzai.ingestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

class RssProviderTest {

    @Test
    void readsFullTextFromRssContentEncoded() {
        List<FetchedArticle> articles = parse("global-voices.xml");

        // o item sem link é ignorado
        assertThat(articles).hasSize(2);

        FetchedArticle full = articles.get(0);
        assertThat(full.url()).isEqualTo("https://globalvoices.org/2026/12/18/community-radio-peru/");
        assertThat(full.title()).isEqualTo("How community radio keeps rural Peru connected");
        assertThat(full.author()).isEqualTo("Ana Torres");
        assertThat(full.publishedAt()).isEqualTo(Instant.parse("2026-12-18T06:00:54Z"));
        assertThat(full.summary()).startsWith("Community radio stations have become a lifeline");
        assertThat(full.hasFullText()).isTrue();
        // 5 parágrafos + 1 item de lista; legenda, linha vazia e rodapé ficam de fora
        assertThat(full.paragraphs()).hasSize(6);
        assertThat(full.paragraphs()).noneMatch(p -> p.contains("caption") || p.contains("originally appeared"));
    }

    @Test
    void shortItemBecomesSummaryOnly() {
        FetchedArticle summaryOnly = parse("global-voices.xml").get(1);

        assertThat(summaryOnly.title()).isEqualTo("Short update with only a summary");
        assertThat(summaryOnly.hasFullText()).isFalse();
        assertThat(summaryOnly.summary()).isEqualTo("A quick note about a new digital rights report.");
    }

    @Test
    void readsAtomWithMultipleAuthors() {
        List<FetchedArticle> articles = parse("the-conversation.atom");

        assertThat(articles).hasSize(1);
        FetchedArticle article = articles.get(0);
        assertThat(article.url()).isEqualTo("https://theconversation.com/thousands-of-new-potential-planets-299042");
        assertThat(article.author()).isEqualTo("Asaf Kaya, Tansu Daylan");
        assertThat(article.publishedAt()).isEqualTo(Instant.parse("2026-12-17T21:56:26Z"));
        assertThat(article.summary()).isEqualTo("The Gaia telescope released a huge data set.");
        assertThat(article.paragraphs()).hasSize(5);
        assertThat(article.paragraphs()).noneMatch(p -> p.startsWith("Read more"));
    }

    @Test
    void headlineFeedKeepsOnlySummary() {
        FetchedArticle article = parse("hltv.xml").get(0);

        assertThat(article.title()).isEqualTo("Perfecto enters free agency");
        assertThat(article.hasFullText()).isFalse();
        assertThat(article.summary()).isEqualTo("The Russian anchor has been released after a year on the bench.");
    }

    @Test
    void rejectsContentThatIsNotAFeed() {
        assertThatThrownBy(() -> parse("not-a-feed.html"))
                .isInstanceOf(FeedFetchException.class);
    }

    @Test
    void doesNotResolveExternalEntities() {
        // um feed com DOCTYPE/entidade externa não pode vazar arquivos do servidor
        try {
            List<FetchedArticle> articles = parse("xxe.xml");
            assertThat(articles).allSatisfy(a -> assertThat(a.title()).doesNotContain("root:"));
        } catch (FeedFetchException rejected) {
            // recusar o feed também é um resultado seguro
        }
    }

    private static List<FetchedArticle> parse(String fixture) {
        InputStream input = RssProviderTest.class.getResourceAsStream("/feeds/" + fixture);
        assertThat(input).as("fixture %s", fixture).isNotNull();
        return RssProvider.parse(input);
    }
}
