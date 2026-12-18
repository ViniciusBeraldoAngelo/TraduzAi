package br.com.traduzai.article;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.traduzai.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/articles")
@Tag(name = "Artigos", description = "Feed de notícias e artigos para praticar")
public class ArticleController {

    private final ArticleService articleService;

    public ArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    @GetMapping
    @Operation(summary = "Feed de artigos; sem topicId, usa os temas selecionados")
    public PageResponse<ArticleSummaryResponse> feed(
            @RequestParam(required = false) Long topicId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return articleService.feed(topicId, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Artigo com os parágrafos")
    public ArticleDetailResponse detail(@PathVariable Long id) {
        return articleService.detail(id);
    }

    @PostMapping("/manual")
    @Operation(summary = "Cria um artigo a partir de um texto colado")
    public ResponseEntity<ArticleDetailResponse> createManual(@Valid @RequestBody ManualArticleRequest request) {
        ArticleDetailResponse created = articleService.createManual(request);
        return ResponseEntity.created(URI.create("/api/articles/" + created.id())).body(created);
    }

    @PutMapping("/{id}/content")
    @Operation(summary = "Cola o texto completo de um artigo que só tinha o resumo")
    public ArticleDetailResponse replaceContent(@PathVariable Long id, @Valid @RequestBody ArticleContentRequest request) {
        return articleService.replaceContent(id, request);
    }
}
