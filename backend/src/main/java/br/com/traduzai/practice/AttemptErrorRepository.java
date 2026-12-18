package br.com.traduzai.practice;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttemptErrorRepository extends JpaRepository<AttemptError, Long> {

    /** Quantidade de erros por tipo desde uma data, do mais frequente para o menos. */
    @Query("""
            select e.errorType as errorType, count(e) as total
            from AttemptError e
            where e.attempt.createdAt >= :since
            group by e.errorType
            order by count(e) desc
            """)
    List<ErrorTypeCount> countByTypeSince(@Param("since") Instant since);

    interface ErrorTypeCount {
        ErrorType getErrorType();

        long getTotal();
    }
}
