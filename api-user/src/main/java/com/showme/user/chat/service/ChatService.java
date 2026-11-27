package com.showme.user.chat.service;

import com.querydsl.core.Tuple;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.showme.core.common.CursorResponse;
import com.showme.core.common.PageResponse;
import com.showme.core.entity.chat.ChatMessage;
import com.showme.core.entity.chat.ChatParticipant;
import com.showme.core.entity.chat.ChatRoom;
import com.showme.core.entity.member.Member;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.core.repository.chat.ChatMessageRepository;
import com.showme.core.repository.chat.ChatParticipantRepository;
import com.showme.core.repository.chat.ChatRoomRepository;
import com.showme.core.repository.member.MemberBlockRepository;
import com.showme.core.repository.member.MemberRepository;
import com.showme.user.chat.dto.ChatMessageResponse;
import com.showme.user.chat.dto.ChatRoomResponse;
import com.showme.user.chat.event.ChatMessageSentEvent;
import com.showme.user.chat.event.ChatReadEvent;
import com.showme.user.common.AuthorResponse;
import com.showme.user.member.service.UserMemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.showme.core.entity.chat.QChatMessage.chatMessage;
import static com.showme.core.entity.chat.QChatParticipant.chatParticipant;
import static com.showme.core.entity.chat.QChatRoom.chatRoom;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChatService {

    private static final int MAX_CONTENT = 1000;

    private final ChatRoomRepository roomRepository;
    private final ChatParticipantRepository participantRepository;
    private final ChatMessageRepository messageRepository;
    private final MemberRepository memberRepository;
    private final MemberBlockRepository blockRepository;
    private final UserMemberService memberService;
    private final JPAQueryFactory queryFactory;
    private final ApplicationEventPublisher eventPublisher;
    private final ChatRoomCreator roomCreator;

    /** 두 사람의 방이 이미 있으면 그 방을, 없으면 새로 만들어 id 를 돌려준다 */
    @Transactional
    public Long openRoom(Long me, Long targetId) {
        if (me.equals(targetId)) throw new BusinessException(ErrorCode.CHAT_CANNOT_SELF);
        memberService.findVisibleMember(me, targetId);
        if (blockRepository.existsBetween(me, targetId)) throw new BusinessException(ErrorCode.CHAT_BLOCKED);

        Long a = Math.min(me, targetId), b = Math.max(me, targetId);
        return roomRepository.findByMemberAIdAndMemberBId(a, b)
                .map(ChatRoom::getId)
                .orElseGet(() -> {
                    try {
                        return roomCreator.create(me, targetId);
                    } catch (DataIntegrityViolationException e) {
                        // 두 사람이 동시에 방을 연 경우 — 먼저 만들어진 방을 쓴다
                        return roomRepository.findByMemberAIdAndMemberBId(a, b).orElseThrow().getId();
                    }
                });
    }

    /** 최근 대화순. 메시지가 한 번도 없는 방은 목록에 나오지 않는다 */
    public PageResponse<ChatRoomResponse> rooms(Long me, Pageable pageable) {
        List<Tuple> rows = queryFactory.select(chatRoom, chatParticipant.lastReadMessageId)
                .from(chatParticipant)
                .join(chatRoom).on(chatRoom.id.eq(chatParticipant.roomId))
                .where(chatParticipant.memberId.eq(me), chatRoom.lastMessageId.isNotNull())
                .orderBy(chatRoom.lastMessageAt.desc(), chatRoom.id.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory.select(chatParticipant.count()).from(chatParticipant)
                .join(chatRoom).on(chatRoom.id.eq(chatParticipant.roomId))
                .where(chatParticipant.memberId.eq(me), chatRoom.lastMessageId.isNotNull())
                .fetchOne();

        List<Long> roomIds = rows.stream().map(t -> t.get(chatRoom).getId()).toList();
        Map<Long, Long> unreadByRoom = unreadCounts(me, roomIds);
        Map<Long, Member> partners = memberRepository.findAllById(
                        rows.stream().map(t -> t.get(chatRoom).partnerOf(me)).distinct().toList())
                .stream().collect(Collectors.toMap(Member::getId, Function.identity()));

        List<ChatRoomResponse> content = rows.stream().map(t -> {
            ChatRoom room = t.get(chatRoom);
            Long partnerId = room.partnerOf(me);
            Member partner = partners.get(partnerId);
            return new ChatRoomResponse(room.getId(),
                    partner != null && !partner.isWithdrawn() ? AuthorResponse.from(partner) : AuthorResponse.unknown(partnerId),
                    room.getLastMessagePreview(), room.getLastMessageAt(), unreadByRoom.getOrDefault(room.getId(), 0L));
        }).toList();
        return PageResponse.of(new PageImpl<>(content, pageable, Optional.ofNullable(total).orElse(0L)));
    }

    /** 최신순 커서 (id < cursor) */
    public CursorResponse<ChatMessageResponse> messages(Long me, Long roomId, Long cursor, int size) {
        requireParticipant(me, roomId);
        List<ChatMessageResponse> rows = queryFactory.selectFrom(chatMessage)
                .where(chatMessage.roomId.eq(roomId), cursor != null ? chatMessage.id.lt(cursor) : null)
                .orderBy(chatMessage.id.desc())
                .limit(size + 1L)
                .fetch().stream().map(ChatMessageResponse::from).toList();
        return CursorResponse.of(rows, size, ChatMessageResponse::id);
    }

    @Transactional
    public ChatMessageResponse send(Long me, Long roomId, String content) {
        if (!StringUtils.hasText(content)) throw new BusinessException(ErrorCode.INVALID_INPUT, "메시지를 입력해주세요.");
        if (content.length() > MAX_CONTENT) throw new BusinessException(ErrorCode.INVALID_INPUT, "메시지는 1,000자 이하여야 합니다.");

        ChatParticipant sender = requireParticipant(me, roomId);
        ChatRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BusinessException(ErrorCode.CHAT_ROOM_NOT_FOUND));
        Long partnerId = room.partnerOf(me);
        if (blockRepository.existsBetween(me, partnerId)) throw new BusinessException(ErrorCode.CHAT_BLOCKED);
        Member partner = memberRepository.findById(partnerId).filter(m -> !m.isWithdrawn())
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        ChatMessage message = messageRepository.saveAndFlush(
                ChatMessage.builder().roomId(roomId).senderId(me).content(content).build());
        room.updateLastMessage(message);
        sender.readUpTo(message.getId());

        ChatMessageResponse response = ChatMessageResponse.from(message);
        String senderNickname = memberRepository.findById(me).map(Member::getNickname).orElse("");
        eventPublisher.publishEvent(new ChatMessageSentEvent(response, partner.getId(), senderNickname));
        return response;
    }

    @Transactional
    public void read(Long me, Long roomId) {
        ChatParticipant participant = requireParticipant(me, roomId);
        ChatRoom room = roomRepository.findById(roomId).orElseThrow(() -> new BusinessException(ErrorCode.CHAT_ROOM_NOT_FOUND));
        if (room.getLastMessageId() == null || participant.getLastReadMessageId() >= room.getLastMessageId()) return;
        participant.readUpTo(room.getLastMessageId());
        eventPublisher.publishEvent(new ChatReadEvent(roomId, me, room.getLastMessageId()));
    }

    public long totalUnread(Long me) {
        Long count = queryFactory.select(chatMessage.count())
                .from(chatMessage)
                .join(chatParticipant).on(chatParticipant.roomId.eq(chatMessage.roomId), chatParticipant.memberId.eq(me))
                .where(chatMessage.id.gt(chatParticipant.lastReadMessageId), chatMessage.senderId.ne(me))
                .fetchOne();
        return count != null ? count : 0L;
    }

    public boolean isParticipant(Long memberId, Long roomId) {
        return participantRepository.existsByRoomIdAndMemberId(roomId, memberId);
    }

    private Map<Long, Long> unreadCounts(Long me, List<Long> roomIds) {
        if (roomIds.isEmpty()) return Map.of();
        return queryFactory.select(chatMessage.roomId, chatMessage.count())
                .from(chatMessage)
                .join(chatParticipant).on(chatParticipant.roomId.eq(chatMessage.roomId), chatParticipant.memberId.eq(me))
                .where(chatMessage.roomId.in(roomIds),
                        chatMessage.id.gt(chatParticipant.lastReadMessageId),
                        chatMessage.senderId.ne(me))
                .groupBy(chatMessage.roomId)
                .fetch().stream()
                .collect(Collectors.toMap(t -> t.get(chatMessage.roomId), t -> t.get(chatMessage.count())));
    }

    /** 참여하지 않은 방은 존재 여부를 숨기기 위해 404 */
    private ChatParticipant requireParticipant(Long me, Long roomId) {
        return participantRepository.findByRoomIdAndMemberId(roomId, me)
                .orElseThrow(() -> new BusinessException(ErrorCode.CHAT_ROOM_NOT_FOUND));
    }
}
