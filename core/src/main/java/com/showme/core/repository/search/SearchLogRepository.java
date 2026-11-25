package com.showme.core.repository.search;

import com.showme.core.entity.search.SearchLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SearchLogRepository extends JpaRepository<SearchLog, Long> {

    Optional<SearchLog> findByIdAndMemberIdAndHiddenAtIsNull(Long id, Long memberId);
}
