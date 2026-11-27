package com.showme.core.entity.inquiry;

import com.showme.core.entity.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "inquiry")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Inquiry extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long memberId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private InquiryCategory category;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, length = 2000)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private InquiryStatus status = InquiryStatus.WAITING;

    @Column(length = 2000)
    private String answer;

    private Long answeredBy;

    private LocalDateTime answeredAt;

    @Builder
    public Inquiry(Long memberId, InquiryCategory category, String title, String content) {
        this.memberId = memberId;
        this.category = category;
        this.title = title;
        this.content = content;
    }

    public boolean isOwnedBy(Long memberId) { return this.memberId.equals(memberId); }
    public boolean isAnswered() { return status == InquiryStatus.ANSWERED; }

    /** 답변 수정도 같은 메서드로 처리한다 */
    public void answer(String answer, Long adminId) {
        this.answer = answer;
        this.answeredBy = adminId;
        this.answeredAt = LocalDateTime.now();
        this.status = InquiryStatus.ANSWERED;
    }
}
