package br.com.traduzai.practice;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.traduzai.article.GlossaryLanguage;
import br.com.traduzai.common.PageResponse;
import br.com.traduzai.practice.PracticeDtos.DraftResponse;
import br.com.traduzai.practice.PracticeDtos.HistoryItem;
import br.com.traduzai.practice.PracticeDtos.ParagraphGlossary;
import br.com.traduzai.practice.PracticeDtos.PracticeSessionResponse;
import br.com.traduzai.practice.PracticeDtos.SaveArticleDraftRequest;
import br.com.traduzai.practice.PracticeDtos.SaveDraftRequest;
import br.com.traduzai.practice.PracticeDtos.SubmitArticleAttemptRequest;
import br.com.traduzai.practice.PracticeDtos.SubmitAttemptRequest;
import br.com.traduzai.practice.PracticeDtos.SubmitAttemptResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@Tag(name = "Prática", description = "Tradução com correção pela IA")
public class PracticeController {

    private final PracticeService practiceService;
    private final HistoryService historyService;

    public PracticeController(PracticeService practiceService, HistoryService historyService) {
        this.practiceService = practiceService;
        this.historyService = historyService;
    }

    @GetMapping("/api/articles/{id}/practice")
    @Operation(summary = "Parágrafos, rascunhos, tentativas e meta do dia de um artigo num sentido")
    public PracticeSessionResponse session(@PathVariable Long id,
                                           @RequestParam(defaultValue = "EN_PT") TranslationDirection direction) {
        return practiceService.session(id, direction);
    }

    @GetMapping("/api/articles/{id}/glossary")
    @Operation(summary = "Glossário do modo ajuda (gerado uma vez e guardado)")
    public List<ParagraphGlossary> glossary(@PathVariable Long id,
                                            @RequestParam(defaultValue = "EN") GlossaryLanguage lang) {
        return practiceService.glossary(id, lang);
    }

    @PutMapping("/api/practice/drafts")
    @Operation(summary = "Salva o rascunho de um parágrafo (texto vazio apaga o rascunho)")
    public DraftResponse saveDraft(@Valid @RequestBody SaveDraftRequest request) {
        return practiceService.saveDraft(request);
    }

    @PutMapping("/api/practice/article-drafts")
    @Operation(summary = "Salva o rascunho do artigo inteiro (texto vazio apaga o rascunho)")
    public DraftResponse saveArticleDraft(@Valid @RequestBody SaveArticleDraftRequest request) {
        return practiceService.saveArticleDraft(request);
    }

    @PostMapping("/api/practice/article-attempts")
    @Operation(summary = "Envia a tradução do artigo inteiro para correção (uma nota só)")
    public SubmitAttemptResponse submitArticle(@Valid @RequestBody SubmitArticleAttemptRequest request) {
        return practiceService.submitArticle(request);
    }

    @GetMapping("/api/practice/attempts")
    @Operation(summary = "Histórico de tentativas corrigidas, das mais novas para as mais antigas")
    public PageResponse<HistoryItem> history(@RequestParam(required = false) TranslationDirection direction,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return historyService.list(direction, page, size);
    }

    @PostMapping("/api/practice/attempts")
    @Operation(summary = "Envia uma tradução para correção")
    public SubmitAttemptResponse submit(@Valid @RequestBody SubmitAttemptRequest request) {
        return practiceService.submit(request);
    }
}
