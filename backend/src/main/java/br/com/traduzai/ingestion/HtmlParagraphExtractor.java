package br.com.traduzai.ingestion;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/** Transforma o HTML de um artigo em parágrafos de texto limpo, prontos para a prática. */
public final class HtmlParagraphExtractor {

    static final int MIN_PARAGRAPH_LENGTH = 25;
    static final int MAX_PARAGRAPH_LENGTH = 5_000;
    static final int MAX_PARAGRAPHS = 150;

    /** Linhas de rodapé e chamadas que não fazem parte do texto. */
    private static final Pattern BOILERPLATE = Pattern.compile(
            "^(read more|related:|this article (is|was) republished|this story (was )?originally|"
                    + "the post .+ appeared first on).*",
            Pattern.CASE_INSENSITIVE);

    private HtmlParagraphExtractor() {
    }

    public static List<String> extract(String html) {
        if (html == null || html.isBlank()) {
            return List.of();
        }

        Document doc = Jsoup.parseBodyFragment(html);
        doc.select("script, style, noscript, iframe, figure, figcaption, img, video, audio, table, form").remove();

        List<String> paragraphs = new ArrayList<>();
        for (Element element : doc.select("p, li")) {
            if (element.is("li") && !element.select("p").isEmpty()) {
                continue; // o <p> interno já será lido
            }
            addIfUseful(paragraphs, element.text());
            if (paragraphs.size() == MAX_PARAGRAPHS) {
                break;
            }
        }

        if (paragraphs.isEmpty()) {
            // HTML sem <p>: trata o texto inteiro como um bloco só
            addIfUseful(paragraphs, doc.text());
        }
        return paragraphs;
    }

    /** Texto puro do HTML, cortado no tamanho máximo (usado para o resumo). */
    public static String plainText(String html, int maxLength) {
        if (html == null || html.isBlank()) {
            return null;
        }
        String text = Jsoup.parseBodyFragment(html).text().strip();
        if (text.isEmpty()) {
            return null;
        }
        return text.length() <= maxLength ? text : text.substring(0, maxLength - 1).strip() + "…";
    }

    private static void addIfUseful(List<String> paragraphs, String rawText) {
        String text = rawText.replace('\u00a0', ' ').strip();
        if (text.length() < MIN_PARAGRAPH_LENGTH || !text.chars().anyMatch(Character::isLetter)) {
            return;
        }
        if (BOILERPLATE.matcher(text).matches()) {
            return;
        }
        paragraphs.add(text.length() <= MAX_PARAGRAPH_LENGTH ? text : text.substring(0, MAX_PARAGRAPH_LENGTH));
    }
}
