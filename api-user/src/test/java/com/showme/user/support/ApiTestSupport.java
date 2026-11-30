package com.showme.user.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.showme.user.auth.sms.SmsSender;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HTTP 통합 테스트 공통 — 가입(SMS 인증 포함)과 요청 헬퍼 */
@AutoConfigureMockMvc
@Import(ApiTestSupport.SmsConfig.class)
public abstract class ApiTestSupport extends IntegrationTestSupport {

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper objectMapper;
    @Autowired protected CapturingSmsSender sms;

    @TestConfiguration
    public static class SmsConfig {
        @Bean
        @Primary
        CapturingSmsSender capturingSmsSender() {
            return new CapturingSmsSender();
        }
    }

    /** 발송한 인증번호를 테스트가 읽을 수 있게 붙잡아 둔다 */
    public static class CapturingSmsSender implements SmsSender {
        private static final Pattern CODE = Pattern.compile("\\[(\\d{6})]");
        final Map<String, String> lastCode = new ConcurrentHashMap<>();

        @Override
        public void send(String phoneNo, String message) {
            Matcher m = CODE.matcher(message);
            if (m.find()) lastCode.put(phoneNo, m.group(1));
        }
    }

    public record User(long id, String token) {
    }

    protected User signup() throws Exception {
        return signup("n" + uid());
    }

    protected User signup(String nickname) throws Exception {
        String phone = "010" + String.format("%08d", Math.abs(UUID.randomUUID().hashCode()) % 100_000_000);
        httpPost("/auth/sms/send", null, Map.of("phoneNo", phone)).andExpect(status().isOk());
        httpPost("/auth/sms/verify", null, Map.of("phoneNo", phone, "code", sms.lastCode.get(phone))).andExpect(status().isOk());
        JsonNode body = data(httpPost("/auth/signup", null, Map.of(
                "loginId", uid() + "@test.com", "password", "Passw0rd!", "nickname", nickname, "phoneNo", phone)));
        return new User(body.get("memberId").asLong(), body.get("accessToken").asText());
    }

    protected ResultActions httpPost(String url, String token, Object body) throws Exception {
        return send(MockMvcRequestBuilders.post(url), token, body);
    }

    protected ResultActions httpPut(String url, String token, Object body) throws Exception {
        return send(MockMvcRequestBuilders.put(url), token, body);
    }

    protected ResultActions httpPatch(String url, String token) throws Exception {
        return send(MockMvcRequestBuilders.patch(url), token, null);
    }

    protected ResultActions httpDelete(String url, String token) throws Exception {
        return send(MockMvcRequestBuilders.delete(url), token, null);
    }

    protected ResultActions httpGet(String url, String token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(url).header("Authorization", "Bearer " + token));
    }

    private ResultActions send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req,
                               String token, Object body) throws Exception {
        req.contentType(MediaType.APPLICATION_JSON).content(body == null ? "" : objectMapper.writeValueAsString(body));
        if (token != null) req.header("Authorization", "Bearer " + token);
        return mvc.perform(req);
    }

    /** 성공 응답의 data. 실패면 응답 본문을 담아 실패시킨다 */
    protected JsonNode data(ResultActions result) throws Exception {
        String json = result.andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        assertThat(root.get("success").asBoolean()).as(json).isTrue();
        return root.get("data");
    }

    protected static String uid() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }
}
