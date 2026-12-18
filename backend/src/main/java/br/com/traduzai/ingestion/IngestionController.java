package br.com.traduzai.ingestion;

import java.util.List;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/sources")
@Tag(name = "Fontes", description = "Sites e APIs de onde as notícias são buscadas")
public class IngestionController {

    private final IngestionService ingestionService;

    public IngestionController(IngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping("/{id}/fetch")
    @Operation(summary = "Busca agora as notícias de uma fonte")
    public IngestionResult fetchOne(@PathVariable Long id) {
        return ingestionService.ingestNow(id);
    }

    @PostMapping("/fetch")
    @Operation(summary = "Busca agora as notícias de todas as fontes ativas")
    public List<IngestionResult> fetchAll() {
        return ingestionService.ingestAllActive();
    }
}
