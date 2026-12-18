package br.com.traduzai.practice;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PracticeAttemptRepository extends JpaRepository<PracticeAttempt, Long> {

    Page<PracticeAttempt> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
