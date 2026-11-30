package com.showme.admin.report;

import com.showme.admin.report.dto.ProcessReportRequest;
import com.showme.admin.report.repository.AdminReportQueryRepository;
import com.showme.admin.report.service.AdminReportService;
import com.showme.core.entity.member.Member;
import com.showme.core.entity.member.MemberSanction;
import com.showme.core.entity.post.Post;
import com.showme.core.entity.report.Report;
import com.showme.core.entity.report.ReportAction;
import com.showme.core.entity.report.ReportStatus;
import com.showme.core.entity.report.ReportTargetType;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.member.MemberRepository;
import com.showme.core.repository.member.MemberSanctionRepository;
import com.showme.core.repository.post.PostCommentRepository;
import com.showme.core.repository.post.PostRepository;
import com.showme.core.repository.report.ReportRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.showme.admin.support.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AdminReportServiceTest {

    static final long REPORT = 1L, POST = 10L, AUTHOR = 5L, ADMIN = 9L;

    @Mock ReportRepository reportRepository;
    @Mock PostRepository postRepository;
    @Mock PostCommentRepository commentRepository;
    @Mock MemberRepository memberRepository;
    @Mock MemberSanctionRepository sanctionRepository;
    @Mock AdminReportQueryRepository queryRepository;
    @InjectMocks AdminReportService service;

    @Test
    void 블라인드_처리는_신고된_게시물을_실제로_블라인드한다() {
        Report r = report(REPORT, ReportTargetType.FEED, POST);
        Post p = post(POST, AUTHOR);
        given(reportRepository.findById(REPORT)).willReturn(Optional.of(r));
        given(postRepository.findById(POST)).willReturn(Optional.of(p));

        service.process(REPORT, new ProcessReportRequest(ReportAction.BLIND, "선정성", null), ADMIN);

        assertThat(p.isBlinded()).isTrue();
        assertThat(r.getStatus()).isEqualTo(ReportStatus.PROCESSED);
        assertThat(r.getProcessedBy()).isEqualTo(ADMIN);
    }

    @Test
    void 회원_신고에는_블라인드를_적용할_수_없다() {
        Report r = report(REPORT, ReportTargetType.MEMBER, AUTHOR);
        given(reportRepository.findById(REPORT)).willReturn(Optional.of(r));

        assertError(() -> service.process(REPORT, new ProcessReportRequest(ReportAction.BLIND, null, null), ADMIN),
                ErrorCode.INVALID_REPORT_ACTION);
        assertThat(r.isPending()).isTrue();
    }

    @Test
    void 게시물_신고로_정지하면_작성자가_정지되고_제재_이력에_신고_번호가_남는다() {
        Member author = member(AUTHOR);
        given(reportRepository.findById(REPORT)).willReturn(Optional.of(report(REPORT, ReportTargetType.FEED, POST)));
        given(postRepository.findById(POST)).willReturn(Optional.of(post(POST, AUTHOR)));
        given(memberRepository.findById(AUTHOR)).willReturn(Optional.of(author));

        service.process(REPORT, new ProcessReportRequest(ReportAction.SUSPEND, "욕설", 3), ADMIN);

        assertThat(author.isSuspended()).isTrue();
        ArgumentCaptor<MemberSanction> sanction = ArgumentCaptor.forClass(MemberSanction.class);
        verify(sanctionRepository).save(sanction.capture());
        assertThat(sanction.getValue().getReason()).isEqualTo("신고 #1 처리: 욕설");
    }

    @Test
    void 이미_정지된_회원이면_제재를_중복으로_걸지_않고_신고만_처리한다() {
        Member author = member(AUTHOR);
        author.suspend(null);
        Report r = report(REPORT, ReportTargetType.MEMBER, AUTHOR);
        given(reportRepository.findById(REPORT)).willReturn(Optional.of(r));
        given(memberRepository.findById(AUTHOR)).willReturn(Optional.of(author));

        service.process(REPORT, new ProcessReportRequest(ReportAction.SUSPEND, null, null), ADMIN);

        verify(sanctionRepository, never()).save(any());
        assertThat(r.getStatus()).isEqualTo(ReportStatus.PROCESSED);
    }

    @Test
    void 이미_처리된_신고는_다시_처리할_수_없다() {
        Report r = report(REPORT, ReportTargetType.FEED, POST);
        r.process(ReportAction.DISMISS, null, ADMIN);
        given(reportRepository.findById(REPORT)).willReturn(Optional.of(r));

        assertError(() -> service.process(REPORT, new ProcessReportRequest(ReportAction.BLIND, null, null), ADMIN),
                ErrorCode.REPORT_ALREADY_PROCESSED);
    }
}
