package br.com.traduzai.article;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextSplitterTest {

    @Test
    void blankLinesSeparateParagraphs() {
        String text = "First paragraph\ncontinues here.\n\n  \nSecond paragraph.\r\n\r\nThird.";

        assertThat(TextSplitter.splitParagraphs(text))
                .containsExactly("First paragraph continues here.", "Second paragraph.", "Third.");
    }

    @Test
    void withoutBlankLinesEachLineIsAParagraph() {
        assertThat(TextSplitter.splitParagraphs("Line one.\nLine two.\n\u00a0Line three. "))
                .containsExactly("Line one.", "Line two.", "Line three.");
    }

    @Test
    void emptyTextGivesNothing() {
        assertThat(TextSplitter.splitParagraphs("  \n ")).isEmpty();
        assertThat(TextSplitter.splitParagraphs(null)).isEmpty();
    }

    @Test
    void limitsTheNumberOfParagraphs() {
        String text = "paragraph\n\n".repeat(TextSplitter.MAX_PARAGRAPHS + 20);

        assertThat(TextSplitter.splitParagraphs(text)).hasSize(TextSplitter.MAX_PARAGRAPHS);
    }
}
