package com.showme.admin.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.showme.admin.support.IntegrationTestSupport;
import com.showme.core.entity.admin.AdminMember;
import com.showme.core.entity.admin.AdminRole;
import com.showme.core.entity.inquiry.Inquiry;
import com.showme.core.entity.inquiry.InquiryCategory;
import com.showme.core.entity.member.Member;
import com.showme.core.entity.notification.NotificationType;
import com.showme.core.entity.post.Post;
import com.showme.core.entity.post.PostComment;
import com.showme.core.entity.report.Report;
import com.showme.core.entity.report.ReportTargetType;
import com.showme.core.repository.admin.AdminMemberRepository;
import com.showme.core.repository.inquiry.InquiryRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.core.repository.notification.NotificationRepository;
import com.showme.core.repository.post.PostCommentRepository;
import com.showme.core.repository.post.PostRepository;
import com.showme.core.repository.report.ReportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 관리자 콘텐츠·신고·공지·FAQ·문의 메뉴를 실제 DB 위에서 확인한다 */
@AutoConfigureMockMvc
class AdminContentIntegrationTest extends IntegrationTestSupport {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired AdminMemberRepository adminRepository;
    @Autowired MemberRepository memberRepository;
    @Autowired PostRepository postRepository;
    @Autowired PostCommentRepository commentRepository;
    @Autowired ReportRepository reportRepository;
    @Autowired InquiryRepository inquiryRepository;
    @Autowired NotificationRepository notificationRepository;
    @Autowired PlatformTransactionManager transactionManager;

    String token;
    Member author;

    @BeforeEach
    void setUp() throws Exception {
        String loginId = "admin" + UUID.randomUUID().toString().substring(0, 8);
        adminRepository.save(AdminMember.builder().loginId(loginId)
                .passwordHash(passwordEncoder.encode("Admin1234!")).name("관리자").role(AdminRole.ADMIN).build());
        token = objectMapper.readTree(mvc.perform(post("/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginId\":\"" + loginId + "\",\"password\":\"Admin1234!\"}"))
                .andReturn().getResponse().getContentAsString()).at("/data/accessToken").asText();
        author = memberRepository.save(Member.builder().loginId(UUID.randomUUID() + "@t.com")
                .nickname("작성" + UUID.randomUUID().toString().substring(0, 6)).passwordHash("x").build());
    }

    @Test
    void 피드_검색_블라인드_해제_댓글_삭제_게시물_삭제() throws Exception {
        String word = "피드" + UUID.randomUUID().toString().substring(0, 6);
        Post post = postRepository.save(Post.builder().memberId(author.getId()).content(word + " 내용").build());
        PostComment comment = commentRepository.save(PostComment.builder()
                .postId(post.getId()).memberId(author.getId()).content("댓글").build());
        // 운영에서는 댓글 작성 서비스가 트랜잭션 안에서 올리는 값 — 준비 단계라 직접 트랜잭션을 연다
        new TransactionTemplate(transactionManager).executeWithoutResult(s -> postRepository.addCommentCount(post.getId(), 1));

        assertThat(data(call(get("/admin/posts").param("keyword", word))).get("totalElements").asLong()).isEqualTo(1);
        call(patch("/admin/posts/" + post.getId() + "/blind")).andExpect(status().isOk());
        assertThat(data(call(get("/admin/posts").param("keyword", word).param("status", "BLINDED"))).get("totalElements").asLong()).isEqualTo(1);
        call(patch("/admin/posts/" + post.getId() + "/blind")).andExpect(status().isBadRequest());
        call(patch("/admin/posts/" + post.getId() + "/unblind")).andExpect(status().isOk());

        assertThat(data(call(get("/admin/posts/" + post.getId() + "/comments"))).get("content")).hasSize(1);
        assertThat(data(call(get("/admin/posts/" + post.getId() + "/likes"))).get("content")).isEmpty();
        call(delete("/admin/comments/" + comment.getId())).andExpect(status().isOk());
        assertThat(data(call(get("/admin/posts/" + post.getId()))).get("commentCount").asInt()).isZero();

        call(delete("/admin/posts/" + post.getId())).andExpect(status().isOk());
        assertThat(data(call(get("/admin/posts").param("keyword", word))).get("totalElements").asLong()).isZero();
    }

    @Test
    void 신고_목록_상세_이력_조회() throws Exception {
        Post post = postRepository.save(Post.builder().memberId(author.getId()).content("신고 대상").build());
        Report r = reportRepository.save(Report.builder().targetType(ReportTargetType.FEED)
                .targetId(post.getId()).reporterId(author.getId()).reason("스팸").build());

        assertThat(data(call(get("/admin/reports").param("status", "PENDING").param("targetType", "FEED")))
                .get("content")).anyMatch(x -> x.get("id").asLong() == r.getId());
        JsonNode detail = data(call(get("/admin/reports/" + r.getId())));
        assertThat(detail.at("/target/content").asText()).isEqualTo("신고 대상");
        assertThat(detail.at("/target/state").asText()).isEqualTo("PUBLIC");
        assertThat(data(call(get("/admin/reports/" + r.getId() + "/history")))).hasSize(1);
    }

    @Test
    void 공지와_FAQ를_작성_수정_삭제한다() throws Exception {
        long notice = data(call(post("/admin/notices"), Map.of("title", "점검", "content", "02시", "isPublished", false))).asLong();
        call(put("/admin/notices/" + notice), Map.of("title", "점검 변경", "content", "03시", "isPublished", true))
                .andExpect(status().isOk());
        assertThat(data(call(get("/admin/notices/" + notice))).get("isPublished").asBoolean()).isTrue();
        assertThat(data(call(get("/admin/notices").param("keyword", "점검 변경").param("published", "true")))
                .get("totalElements").asLong()).isGreaterThanOrEqualTo(1);
        call(delete("/admin/notices/" + notice)).andExpect(status().isOk());
        call(get("/admin/notices/" + notice)).andExpect(status().isNotFound());

        long faq = data(call(post("/admin/faqs"), Map.of("category", "ACCOUNT", "question", "비번?", "answer", "설정"))).asLong();
        call(put("/admin/faqs/" + faq), Map.of("category", "ETC", "question", "비밀번호?", "answer", "로그인 화면"))
                .andExpect(status().isOk());
        assertThat(data(call(get("/admin/faqs/" + faq))).get("category").asText()).isEqualTo("ETC");
        assertThat(data(call(get("/admin/faqs").param("category", "ETC").param("keyword", "로그인"))).get("content")).isNotEmpty();
        call(delete("/admin/faqs/" + faq)).andExpect(status().isOk());
    }

    @Test
    void 문의에_처음_답변하면_사용자에게_알림이_한_번만_간다() throws Exception {
        Inquiry inquiry = inquiryRepository.save(Inquiry.builder().memberId(author.getId())
                .category(InquiryCategory.BUG).title("오류").content("안 돼요").build());

        assertThat(data(call(get("/admin/inquiries").param("status", "WAITING"))).get("content"))
                .anyMatch(x -> x.get("id").asLong() == inquiry.getId());
        call(put("/admin/inquiries/" + inquiry.getId() + "/answer"), Map.of("answer", "수정했습니다")).andExpect(status().isOk());
        call(put("/admin/inquiries/" + inquiry.getId() + "/answer"), Map.of("answer", "다시 확인했습니다")).andExpect(status().isOk());

        assertThat(data(call(get("/admin/inquiries/" + inquiry.getId()))).get("status").asText()).isEqualTo("ANSWERED");
        assertThat(notificationRepository.findAll()).filteredOn(n -> n.getReceiverId().equals(author.getId())
                && n.getType() == NotificationType.INQUIRY_ANSWERED).hasSize(1);
    }

    private ResultActions call(MockHttpServletRequestBuilder req) throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token));
    }

    private ResultActions call(MockHttpServletRequestBuilder req, Object body) throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    private JsonNode data(ResultActions result) throws Exception {
        String json = result.andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        assertThat(root.get("success").asBoolean()).as(json).isTrue();
        return root.get("data");
    }
}
