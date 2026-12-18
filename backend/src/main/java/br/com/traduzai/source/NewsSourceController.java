package br.com.traduzai.source;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/sources")
@Tag(name = "Fontes", description = "Sites e APIs de onde as notícias são buscadas")
public class NewsSourceController {

    private final NewsSourceService sourceService;

    public NewsSourceController(NewsSourceService sourceService) {
        this.sourceService = sourceService;
    }

    @GetMapping
    @Operation(summary = "Lista as fontes cadastradas")
    public List<SourceResponse> list() {
        return sourceService.listAll();
    }

    @PostMapping
    @Operation(summary = "Cadastra uma nova fonte (RSS ou seção do Guardian)")
    public ResponseEntity<SourceResponse> create(@Valid @RequestBody CreateSourceRequest request) {
        SourceResponse created = sourceService.create(request);
        return ResponseEntity.created(URI.create("/api/sources/" + created.id())).body(created);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Atualiza parcialmente uma fonte (ex.: ativar ou desativar)")
    public SourceResponse update(@PathVariable Long id, @Valid @RequestBody UpdateSourceRequest request) {
        return sourceService.update(id, request);
    }
}
