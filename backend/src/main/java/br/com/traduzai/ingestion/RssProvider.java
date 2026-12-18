package br.com.traduzai.ingestion;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.rometools.rome.feed.synd.SyndContent;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.feed.synd.SyndPerson;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;

import br.com.traduzai.source.NewsSource;
import br.com.traduzai.source.SourceType;

/**
 * Lê feeds RSS e Atom. Quando o item traz o corpo do artigo (content:encoded no RSS,
 * content no Atom, ou uma descrição longa), o artigo entra com texto completo;
 * senão, só com título e resumo.
 */
@Component
public class RssProvider implements NewsProvider {

    static final int MAX_ITEMS_PER_FETCH = 20;
    static final int SUMMARY_MAX_LENGTH = 600;
    /** Abaixo disso o texto é considerado só um resumo. */
    static final int MIN_FULL_TEXT_LENGTH = 800;

    private final FeedHttpClient httpClient;

    public RssProvider(FeedHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    @Override
    public boolean supports(SourceType type) {
        return type == SourceType.RSS;
    }

    @Override
    public List<FetchedArticle> fetchLatest(NewsSource source) {
        byte[] feed = httpClient.download(source.getEndpoint());
        return parse(new ByteArrayInputStream(feed));
    }

    static List<FetchedArticle> parse(InputStream feedXml) {
        SyndFeed feed;
        try {
            feed = new SyndFeedInput().build(new XmlReader(feedXml));
        } catch (Exception ex) {
            throw new FeedFetchException("O conteúdo não é um feed RSS/Atom válido", ex);
        }

        List<FetchedArticle> articles = new ArrayList<>();
        for (SyndEntry entry : feed.getEntries()) {
            FetchedArticle article = toArticle(entry);
            if (article != null) {
                articles.add(article);
            }
            if (articles.size() == MAX_ITEMS_PER_FETCH) {
                break;
            }
        }
        return articles;
    }

    private static FetchedArticle toArticle(SyndEntry entry) {
        String url = entry.getLink() != null ? entry.getLink().strip() : null;
        String title = entry.getTitle() != null ? HtmlParagraphExtractor.plainText(entry.getTitle(), 500) : null;
        if (url == null || url.isEmpty() || title == null) {
            return null;
        }

        String description = entry.getDescription() != null ? entry.getDescription().getValue() : null;
        String body = entry.getContents().stream()
                .map(SyndContent::getValue)
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.joining("\n"));
        if (body.isBlank()) {
            body = description; // alguns feeds colocam o artigo inteiro na descrição
        }

        List<String> paragraphs = HtmlParagraphExtractor.extract(body);
        int totalLength = paragraphs.stream().mapToInt(String::length).sum();
        if (totalLength < MIN_FULL_TEXT_LENGTH) {
            paragraphs = List.of();
        }

        String summary = HtmlParagraphExtractor.plainText(description, SUMMARY_MAX_LENGTH);
        if (summary == null && body != null) {
            summary = HtmlParagraphExtractor.plainText(body, SUMMARY_MAX_LENGTH);
        }

        return new FetchedArticle(url, title, author(entry), summary, paragraphs, publishedAt(entry));
    }

    private static String author(SyndEntry entry) {
        List<String> names = entry.getAuthors().stream()
                .map(SyndPerson::getName)
                .filter(name -> name != null && !name.isBlank())
                .map(String::strip)
                .toList();
        String author = names.isEmpty() ? entry.getAuthor() : String.join(", ", names);
        if (author == null || author.isBlank()) {
            return null;
        }
        author = author.strip();
        return author.length() <= 300 ? author : author.substring(0, 300);
    }

    private static Instant publishedAt(SyndEntry entry) {
        Date date = entry.getPublishedDate() != null ? entry.getPublishedDate() : entry.getUpdatedDate();
        return date == null ? null : date.toInstant();
    }
}
