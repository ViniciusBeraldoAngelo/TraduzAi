package br.com.traduzai.vocabulary;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/vocabulary")
@Tag(name = "Vocabulário", description = "Palavras e expressões salvas durante a prática")
public class VocabularyController {

    private final VocabularyService vocabularyService;

    public VocabularyController(VocabularyService vocabularyService) {
        this.vocabularyService = vocabularyService;
    }

    @GetMapping
    @Operation(summary = "Lista o vocabulário salvo, do mais recente para o mais antigo")
    public List<VocabularyResponse> list() {
        return vocabularyService.list();
    }

    @PostMapping
    @Operation(summary = "Salva uma palavra ou expressão (sem duplicar)")
    public ResponseEntity<VocabularyResponse> save(@Valid @RequestBody VocabularyRequest request) {
        VocabularyService.SaveResult result = vocabularyService.save(request);
        return result.created()
                ? ResponseEntity.created(URI.create("/api/vocabulary/" + result.item().id())).body(result.item())
                : ResponseEntity.ok(result.item());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove uma palavra do vocabulário")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        vocabularyService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
