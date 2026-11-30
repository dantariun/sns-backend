package com.showme.user.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.showme.user.support.ApiTestSupport;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HTTP → 보안 필터 → 서비스 → QueryDSL → MySQL 까지 실제 경로로 확인한다 */
class UserApiIntegrationTest extends ApiTestSupport {

    @Test
    void 토큰_없이_보호된_API를_부르면_401() throws Exception {
        mvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("인증이 필요합니다."));
    }

    @Test
    void 잘못된_enum_값은_내부_정보_없이_400() throws Exception {
        String token = signup().token();
        mvc.perform(get("/search").param("q", "a").param("type", "NOPE").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("'type' 값이 올바르지 않습니다."));
    }

    @Test
    void 휴대폰_인증_없이는_가입할_수_없다() throws Exception {
        httpPost("/auth/signup", null, Map.of("loginId", "x" + uid() + "@test.com", "password", "Passw0rd!",
                "nickname", "n" + uid(), "phoneNo", "01099990000"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 가입한_두_회원_사이의_팔로우_피드와_비공개_글_노출() throws Exception {
        User amy = signup(), ben = signup();

        long publicPost = data(httpPost("/posts", amy.token(), Map.of("content", "공개 글 #여행"))).asLong();
        httpPost("/posts", amy.token(), Map.of("content", "비공개 메모", "visibility", "PRIVATE"));
        httpPost("/users/" + amy.id() + "/follow", ben.token(), null).andExpect(status().isOk());

        JsonNode feed = data(httpGet("/posts/feed/following", ben.token()));
        assertThat(feed.get("content")).extracting(n -> n.get("id").asLong()).containsExactly(publicPost);

        JsonNode own = data(httpGet("/users/" + amy.id() + "/posts", amy.token()));
        assertThat(own.get("content")).hasSize(2);

        httpGet("/posts/" + (publicPost + 1), ben.token()).andExpect(status().isNotFound());
    }

    @Test
    void 닉네임이_정확히_일치하는_회원이_검색_결과_맨_앞에_온다() throws Exception {
        String base = "검" + uid();
        signup(base + "abc");
        User exact = signup(base);
        User viewer = signup();

        JsonNode res = data(httpGet("/search?type=USER&q=" + base, viewer.token()));

        assertThat(res.get("users").get(0).get("id").asLong()).isEqualTo(exact.id());
        assertThat(res.get("users")).hasSize(2);
    }
}
