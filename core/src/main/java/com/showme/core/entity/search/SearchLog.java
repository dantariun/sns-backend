package com.showme.core.entity.search;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/** 검색 기록. 사용자가 이력에서 지워도 인기 검색어 집계에는 남도록 숨김(hiddenAt)만 표시한다 */
@Entity
@Table(name = "search_log")
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SearchLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long memberId;

    @Column(nullable = false, length = 100)
    private String keyword;

    private LocalDateTime hiddenAt;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public SearchLog(Long memberId, String keyword) {
        this.memberId = memberId;
        this.keyword = keyword;
    }

    public void hide() { this.hiddenAt = LocalDateTime.now(); }
}
