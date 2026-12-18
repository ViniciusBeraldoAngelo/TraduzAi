package br.com.traduzai.topic;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.traduzai.common.NotFoundException;

@Service
public class TopicService {

    private final TopicRepository topicRepository;

    public TopicService(TopicRepository topicRepository) {
        this.topicRepository = topicRepository;
    }

    @Transactional(readOnly = true)
    public List<TopicResponse> listAll() {
        return topicRepository.findAllByOrderByNameAsc().stream()
                .map(TopicResponse::from)
                .toList();
    }

    @Transactional
    public List<TopicResponse> updateSelection(Set<Long> selectedIds) {
        List<Topic> topics = topicRepository.findAllByOrderByNameAsc();

        Set<Long> unknownIds = new HashSet<>(selectedIds);
        topics.forEach(topic -> unknownIds.remove(topic.getId()));
        if (!unknownIds.isEmpty()) {
            throw new NotFoundException("Tema", unknownIds.iterator().next());
        }

        topics.forEach(topic -> topic.setSelected(selectedIds.contains(topic.getId())));
        return topics.stream().map(TopicResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public Topic getEntity(Long id) {
        return topicRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Tema", id));
    }
}
