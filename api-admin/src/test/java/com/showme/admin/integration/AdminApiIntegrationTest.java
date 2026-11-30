package com.showme.admin.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.showme.admin.support.IntegrationTestSupport;
import com.showme.core.entity.admin.AdminMember;
import com.showme.core.entity.admin.AdminRole;
import com.showme.core.entity.member.Member;
import com.showme.core.entity.post.Post;
import com.showme.core.repository.admin.AdminMemberRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.core.repository.post.PostRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class AdminApiIntegrationTest extends IntegrationTestSupport {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired AdminMemberRepository adminRepository;
    @Autowired MemberRepository memberRepository;
    @Autowired PostRepository postRepository;
    @Autowired PasswordEncoder passwordEncoder;

    String token;

    @BeforeEach
    void login() throws Exception {
        String loginId = "admin" + UUID.randomUUID().toString().substring(0, 8);
        adminRepository.save(AdminMember.builder().loginId(loginId)
                .passwordHash(passwordEncoder.encode("Admin1234!")).name("관리자").role(AdminRole.SUPER).build());
        String body = mvc.perform(post("/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginId\":\"" + loginId + "\",\"password\":\"Admin1234!\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        token = objectMapper.readTree(body).at("/data/accessToken").asText();
    }

    @Test
    void 토큰_없이_관리자_API를_부르면_401() throws Exception {
        mvc.perform(get("/admin/members")).andExpect(status().isUnauthorized());
    }

    @Test
    void 일별_추이는_MySQL_날짜_변환으로_집계되고_빈_날은_0으로_채운다() throws Exception {
        Member m = memberRepository.save(Member.builder().loginId(UUID.randomUUID() + "@t.com")
                .nickname("t" + UUID.randomUUID().toString().substring(0, 8)).passwordHash("x").build());
        postRepository.save(Post.builder().memberId(m.getId()).content("오늘 글").build());
        postRepository.save(Post.builder().memberId(m.getId()).content("오늘 글 2").build());

        LocalDate today = LocalDate.now();
        JsonNode trend = data(get("/admin/stats/posts/trend")
                .param("startDate", today.minusDays(2).toString()).param("endDate", today.toString()));

        assertThat(trend).hasSize(3);
        assertThat(trend.get(0).get("count").asLong()).isZero();
        assertThat(trend.get(2).get("date").asText()).isEqualTo(today.toString());
        assertThat(trend.get(2).get("count").asLong()).isGreaterThanOrEqualTo(2);
    }

    @Test
    void 회원_목록은_팔로워_피드_수를_서브쿼리로_함께_집계한다() throws Exception {
        String nick = "집계" + UUID.randomUUID().toString().substring(0, 6);
        Member m = memberRepository.save(Member.builder().loginId(UUID.randomUUID() + "@t.com")
                .nickname(nick).passwordHash("x").build());
        postRepository.save(Post.builder().memberId(m.getId()).content("1").build());

        JsonNode page = data(get("/admin/members").param("keyword", nick));

        assertThat(page.get("totalElements").asLong()).isEqualTo(1);
        assertThat(page.at("/content/0/feedCount").asLong()).isEqualTo(1);
        assertThat(page.at("/content/0/followersCount").asLong()).isZero();
    }

    private JsonNode data(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req) throws Exception {
        String body = mvc.perform(req.header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("data");
    }
}
