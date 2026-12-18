package br.com.traduzai.ingestion;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class HtmlParagraphExtractorTest {

    @Test
    void keepsParagraphsAndDropsNoise() {
        String html = """
                <p>First paragraph with enough words to be useful for practice.</p>
                <figure><img src="a.jpg"><figcaption>A caption that is not part of the article.</figcaption></figure>
                <script>alert('x')</script>
                <p>Second paragraph, with a <a href="#">link</a> and <strong>bold</strong> text inside.</p>
                <p>Short.</p>
                <p>Read more: another article you might like on the same site</p>
                """;

        assertThat(HtmlParagraphExtractor.extract(html)).containsExactly(
                "First paragraph with enough words to be useful for practice.",
                "Second paragraph, with a link and bold text inside.");
    }

    @Test
    void listItemsWithNestedParagraphsAreNotDuplicated() {
        String html = "<ul><li><p>Item text that is long enough to count as a paragraph.</p></li></ul>";

        assertThat(HtmlParagraphExtractor.extract(html)).hasSize(1);
    }

    @Test
    void htmlWithoutParagraphTagsBecomesOneBlock() {
        List<String> paragraphs = HtmlParagraphExtractor.extract("Plain text body without any markup around it.");

        assertThat(paragraphs).containsExactly("Plain text body without any markup around it.");
    }

    @Test
    void emptyInputGivesNoParagraphs() {
        assertThat(HtmlParagraphExtractor.extract(null)).isEmpty();
        assertThat(HtmlParagraphExtractor.extract("   ")).isEmpty();
    }

    @Test
    void plainTextIsTruncatedWithEllipsis() {
        String text = HtmlParagraphExtractor.plainText("<p>" + "a".repeat(50) + "</p>", 10);

        assertThat(text).hasSize(10).endsWith("…");
    }
}
