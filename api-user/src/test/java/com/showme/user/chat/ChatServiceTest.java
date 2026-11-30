package com.showme.user.chat;

import com.showme.core.entity.chat.ChatParticipant;
import com.showme.core.entity.chat.ChatRoom;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.chat.ChatMessageRepository;
import com.showme.core.repository.chat.ChatParticipantRepository;
import com.showme.core.repository.chat.ChatRoomRepository;
import com.showme.core.repository.member.MemberBlockRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.user.chat.service.ChatRoomCreator;
import com.showme.user.chat.service.ChatService;
import com.showme.user.member.service.UserMemberService;
import com.querydsl.jpa.impl.JPAQueryFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static com.showme.user.support.Fixtures.assertError;
import static com.showme.user.support.Fixtures.member;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    static final long ME = 1L, PARTNER = 2L, ROOM = 7L;

    @Mock ChatRoomRepository roomRepository;
    @Mock ChatParticipantRepository participantRepository;
    @Mock ChatMessageRepository messageRepository;
    @Mock MemberRepository memberRepository;
    @Mock MemberBlockRepository blockRepository;
    @Mock UserMemberService memberService;
    @Mock JPAQueryFactory queryFactory;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock ChatRoomCreator roomCreator;
    @InjectMocks ChatService chatService;

    @Test
    void 자기_자신과는_방을_열_수_없다() {
        assertError(() -> chatService.openRoom(ME, ME), ErrorCode.CHAT_CANNOT_SELF);
    }

    @Test
    void 차단_관계면_방을_열_수_없다() {
        given(memberService.findVisibleMember(ME, PARTNER)).willReturn(member(PARTNER));
        given(blockRepository.existsBetween(ME, PARTNER)).willReturn(true);

        assertError(() -> chatService.openRoom(ME, PARTNER), ErrorCode.CHAT_BLOCKED);
    }

    @Test
    void 동시에_방을_만들어_충돌하면_먼저_만들어진_방을_돌려준다() {
        ChatRoom existing = ChatRoom.between(ME, PARTNER);
        org.springframework.test.util.ReflectionTestUtils.setField(existing, "id", ROOM);
        given(memberService.findVisibleMember(ME, PARTNER)).willReturn(member(PARTNER));
        given(roomRepository.findByMemberAIdAndMemberBId(ME, PARTNER))
                .willReturn(Optional.empty())
                .willReturn(Optional.of(existing));
        given(roomCreator.create(ME, PARTNER)).willThrow(new DataIntegrityViolationException("uk_chat_room_pair"));

        assertThat(chatService.openRoom(ME, PARTNER)).isEqualTo(ROOM);
    }

    @Test
    void 빈_메시지는_보낼_수_없다() {
        assertError(() -> chatService.send(ME, ROOM, "   "), ErrorCode.INVALID_INPUT);
    }

    @Test
    void 참여하지_않은_방에는_보낼_수_없다() {
        given(participantRepository.findByRoomIdAndMemberId(ROOM, ME)).willReturn(Optional.empty());
        assertError(() -> chatService.send(ME, ROOM, "안녕"), ErrorCode.CHAT_ROOM_NOT_FOUND);
    }

    @Test
    void 차단_관계면_메시지를_보낼_수_없다() {
        given(participantRepository.findByRoomIdAndMemberId(ROOM, ME))
                .willReturn(Optional.of(ChatParticipant.builder().roomId(ROOM).memberId(ME).build()));
        given(roomRepository.findById(ROOM)).willReturn(Optional.of(ChatRoom.between(ME, PARTNER)));
        given(blockRepository.existsBetween(ME, PARTNER)).willReturn(true);

        assertError(() -> chatService.send(ME, ROOM, "안녕"), ErrorCode.CHAT_BLOCKED);
        verify(messageRepository, never()).saveAndFlush(any());
    }
}
