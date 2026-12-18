package br.com.traduzai.topic;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/topics")
@Tag(name = "Temas", description = "Assuntos de interesse que filtram o feed")
public class TopicController {

    private final TopicService topicService;

    public TopicController(TopicService topicService) {
        this.topicService = topicService;
    }

    @GetMapping
    @Operation(summary = "Lista todos os temas, indicando quais estão selecionados")
    public List<TopicResponse> list() {
        return topicService.listAll();
    }

    @PutMapping("/selection")
    @Operation(summary = "Define quais temas ficam selecionados")
    public List<TopicResponse> updateSelection(@Valid @RequestBody TopicSelectionRequest request) {
        return topicService.updateSelection(request.topicIds());
    }
}
