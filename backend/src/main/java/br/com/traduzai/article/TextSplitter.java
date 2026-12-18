package br.com.traduzai.article;

import java.util.Arrays;
import java.util.List;

/** Divide um texto colado pelo usuário em parágrafos. */
public final class TextSplitter {

    static final int MAX_PARAGRAPHS = 150;

    private TextSplitter() {
    }

    /**
     * Linhas em branco separam parágrafos. Se o texto não tiver nenhuma, cada quebra
     * de linha vira um parágrafo (comum ao copiar de páginas da web).
     */
    public static List<String> splitParagraphs(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n').replace('\u00a0', ' ').strip();
        String separator = normalized.contains("\n\n") ? "\\n\\s*\\n" : "\\n";

        return Arrays.stream(normalized.split(separator))
                .map(block -> block.replaceAll("\\s+", " ").strip())
                .filter(block -> !block.isEmpty())
                .limit(MAX_PARAGRAPHS)
                .toList();
    }
}
