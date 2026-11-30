package com.showme.user.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.showme.core.entity.faq.Faq;
import com.showme.core.entity.faq.FaqCategory;
import com.showme.core.entity.notice.Notice;
import com.showme.core.repository.faq.FaqRepository;
import com.showme.core.repository.notice.NoticeRepository;
import com.showme.user.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 회원 관계·댓글·알림·채팅·고객센터 흐름을 실제 DB 위에서 이어서 확인한다 */
class UserFlowIntegrationTest extends ApiTestSupport {

    @Autowired NoticeRepository noticeRepository;
    @Autowired FaqRepository faqRepository;

    @Test
    void 댓글과_팔로우가_커밋되면_알림이_쌓이고_읽음_처리된다() throws Exception {
        User amy = signup(), ben = signup();
        long post = data(httpPost("/posts", amy.token(), Map.of("content", "알림 글"))).asLong();

        httpPost("/users/" + amy.id() + "/follow", ben.token(), null).andExpect(status().isOk());
        long comment = data(httpPost("/posts/" + post + "/comments", ben.token(), Map.of("content", "멋져요"))).asLong();
        httpPost("/posts/" + post + "/comments", amy.token(), Map.of("content", "고마워요", "parentId", comment));
        httpPost("/posts/comments/" + comment + "/like", amy.token(), null).andExpect(status().isOk());

        JsonNode amyNotis = data(httpGet("/notifications", amy.token())).get("content");
        assertThat(amyNotis).extracting(n -> n.get("type").asText()).containsExactly("COMMENT", "FOLLOW");
        JsonNode benNotis = data(httpGet("/notifications", ben.token())).get("content");
        assertThat(benNotis).extracting(n -> n.get("type").asText()).containsExactly("COMMENT_LIKE", "REPLY");

        assertThat(data(httpGet("/notifications/unread-count", amy.token())).get("count").asLong()).isEqualTo(2);
        httpPatch("/notifications/" + amyNotis.get(0).get("id").asLong() + "/read", amy.token()).andExpect(status().isOk());
        assertThat(data(httpPatch("/notifications/read-all", amy.token())).asInt()).isEqualTo(1);

        data(httpPut("/notifications/settings", amy.token(),
                Map.of("followPush", false, "likePush", true, "commentPush", true, "chatPush", true, "noticePush", true)));
        assertThat(data(httpGet("/notifications/settings", amy.token())).get("followPush").asBoolean()).isFalse();
    }

    @Test
    void 댓글_목록은_답글_수를_세고_답글이_남은_삭제_댓글은_자리만_남긴다() throws Exception {
        User amy = signup(), ben = signup();
        long post = data(httpPost("/posts", amy.token(), Map.of("content", "댓글 글"))).asLong();
        long parent = data(httpPost("/posts/" + post + "/comments", ben.token(), Map.of("content", "원댓글"))).asLong();
        httpPost("/posts/" + post + "/comments", amy.token(), Map.of("content", "답글", "parentId", parent));
        httpPut("/posts/comments/" + parent, ben.token(), Map.of("content", "수정됨")).andExpect(status().isOk());
        httpPost("/posts/comments/" + parent + "/report", amy.token(), Map.of("reason", "도배")).andExpect(status().isOk());

        httpDelete("/posts/comments/" + parent, ben.token()).andExpect(status().isOk());

        JsonNode top = data(httpGet("/posts/" + post + "/comments", amy.token())).get("content");
        assertThat(top).hasSize(1);
        assertThat(top.get(0).get("deleted").asBoolean()).isTrue();
        assertThat(top.get(0).get("content").isNull()).isTrue();
        assertThat(top.get(0).get("replyCount").asLong()).isEqualTo(1);
        assertThat(data(httpGet("/posts/comments/" + parent + "/replies", amy.token())).get("content")).hasSize(1);
        assertThat(data(httpGet("/posts/" + post, amy.token())).get("commentCount").asInt()).isEqualTo(1);
    }

    @Test
    void 차단하면_양방향_팔로우가_끊기고_서로_볼_수_없다() throws Exception {
        User amy = signup(), ben = signup();
        httpPost("/users/" + amy.id() + "/follow", ben.token(), null);
        httpPost("/users/" + ben.id() + "/follow", amy.token(), null);
        assertThat(data(httpGet("/users/" + amy.id() + "/followers", ben.token())).get("content")).hasSize(1);

        httpPost("/users/" + ben.id() + "/block", amy.token(), null).andExpect(status().isOk());

        JsonNode me = data(httpGet("/users/me", amy.token()));
        assertThat(me.get("followersCount").asLong()).isZero();
        assertThat(me.get("followingsCount").asLong()).isZero();
        httpGet("/users/" + amy.id(), ben.token()).andExpect(status().isNotFound());
        httpPost("/users/" + ben.id() + "/follow", amy.token(), null).andExpect(status().isForbidden());

        httpDelete("/users/" + ben.id() + "/block", amy.token()).andExpect(status().isOk());
        assertThat(data(httpGet("/users/" + amy.id(), ben.token())).get("blocked").asBoolean()).isFalse();
    }

    @Test
    void 프로필_수정_비밀번호_변경_탈퇴_신청과_취소() throws Exception {
        User amy = signup();
        httpPut("/users/me", amy.token(), Map.of("bio", "안녕하세요")).andExpect(status().isOk());
        assertThat(data(httpGet("/users/me", amy.token())).get("bio").asText()).isEqualTo("안녕하세요");

        httpPut("/users/me/password", amy.token(), Map.of("currentPassword", "Passw0rd!", "newPassword", "NewPassw0rd!"))
                .andExpect(status().isOk());
        httpPost("/users/" + amy.id() + "/report", signup().token(), Map.of("reason", "사칭")).andExpect(status().isOk());

        httpDelete("/users/me", amy.token()).andExpect(status().isOk());
        assertThat(data(httpGet("/users/me", amy.token())).get("withdrawalRequestedAt").isNull()).isFalse();
        httpPost("/users/me/withdrawal/cancel", amy.token(), null).andExpect(status().isOk());
        httpPost("/users/me/withdrawal/cancel", amy.token(), null).andExpect(status().isBadRequest());
    }

    @Test
    void 채팅방을_열어_메시지를_주고받고_미읽음과_읽음이_맞는다() throws Exception {
        User amy = signup(), ben = signup();
        long room = data(httpPost("/chat/rooms", ben.token(), Map.of("targetId", amy.id()))).asLong();
        assertThat(data(httpPost("/chat/rooms", amy.token(), Map.of("targetId", ben.id()))).asLong()).isEqualTo(room);

        httpPost("/chat/rooms/" + room + "/messages", ben.token(), Map.of("content", "안녕")).andExpect(status().isOk());
        httpPost("/chat/rooms/" + room + "/messages", ben.token(), Map.of("content", "뭐해?")).andExpect(status().isOk());

        JsonNode rooms = data(httpGet("/chat/rooms", amy.token())).get("content");
        assertThat(rooms.get(0).get("lastMessage").asText()).isEqualTo("뭐해?");
        assertThat(rooms.get(0).get("unreadCount").asLong()).isEqualTo(2);
        assertThat(data(httpGet("/chat/rooms/unread-count", amy.token())).get("count").asLong()).isEqualTo(2);

        httpPatch("/chat/rooms/" + room + "/read", amy.token()).andExpect(status().isOk());
        assertThat(data(httpGet("/chat/rooms/unread-count", amy.token())).get("count").asLong()).isZero();

        JsonNode page = data(httpGet("/chat/rooms/" + room + "/messages?size=1", amy.token()));
        assertThat(page.get("hasNext").asBoolean()).isTrue();
        httpGet("/chat/rooms/" + room + "/messages", signup().token()).andExpect(status().isNotFound());
    }

    @Test
    void 공지는_게시된_것만_보이고_열면_읽음_처리되며_문의는_본인만_본다() throws Exception {
        User amy = signup(), ben = signup();
        Notice published = noticeRepository.save(Notice.builder().title("점검").content("02시").published(true).adminId(1L).build());
        noticeRepository.save(Notice.builder().title("비공개").content("x").published(false).adminId(1L).build());
        faqRepository.save(Faq.builder().category(FaqCategory.ACCOUNT).question("비번 찾기?").answer("설정에서").build());

        long unread = data(httpGet("/notices/unread-count", amy.token())).get("count").asLong();
        data(httpGet("/notices/" + published.getId(), amy.token()));
        assertThat(data(httpGet("/notices/unread-count", amy.token())).get("count").asLong()).isEqualTo(unread - 1);
        assertThat(data(httpGet("/notices", amy.token())).get("content"))
                .allMatch(n -> !n.get("title").asText().equals("비공개"));
        assertThat(data(httpGet("/faqs?category=ACCOUNT&keyword=" + "비번", amy.token()))).isNotEmpty();

        long inquiry = data(httpPost("/inquiries", amy.token(),
                Map.of("category", "BUG", "title", "오류", "content", "피드가 안 보여요"))).asLong();
        assertThat(data(httpGet("/inquiries/me", amy.token())).get("content")).hasSize(1);
        assertThat(data(httpGet("/inquiries/" + inquiry, amy.token())).get("status").asText()).isEqualTo("WAITING");
        httpGet("/inquiries/" + inquiry, ben.token()).andExpect(status().isNotFound());
    }

    @Test
    void 검색_이력은_검색어별로_묶이고_지워도_인기_검색어에는_남는다() throws Exception {
        User amy = signup();
        String keyword = "키" + uid();
        data(httpGet("/search?q=" + keyword, amy.token()));
        data(httpGet("/search?q=" + keyword, amy.token()));
        data(httpGet("/search/suggestions?q=" + keyword, amy.token()));

        JsonNode history = data(httpGet("/search/history", amy.token()));
        assertThat(history).hasSize(1);
        httpDelete("/search/history/" + history.get(0).get("id").asLong(), amy.token()).andExpect(status().isOk());
        assertThat(data(httpGet("/search/history", amy.token()))).isEmpty();
        assertThat(data(httpGet("/search/popular", amy.token())))
                .anyMatch(k -> k.get("keyword").asText().equals(keyword));
        httpDelete("/search/history", amy.token()).andExpect(status().isOk());
    }
}
