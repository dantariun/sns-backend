package com.showme.user.chat.service;

import com.showme.core.entity.chat.ChatParticipant;
import com.showme.core.entity.chat.ChatRoom;
import com.showme.core.repository.chat.ChatParticipantRepository;
import com.showme.core.repository.chat.ChatRoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 방 생성을 별도 트랜잭션으로 분리한다.
 * 동시 생성으로 유니크 제약에 걸려도 바깥 트랜잭션은 rollback-only 가 되지 않아 기존 방을 다시 조회할 수 있다.
 */
@Component
@RequiredArgsConstructor
public class ChatRoomCreator {

    private final ChatRoomRepository roomRepository;
    private final ChatParticipantRepository participantRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Long create(Long x, Long y) {
        ChatRoom room = roomRepository.saveAndFlush(ChatRoom.between(x, y));
        participantRepository.save(ChatParticipant.builder().roomId(room.getId()).memberId(x).build());
        participantRepository.save(ChatParticipant.builder().roomId(room.getId()).memberId(y).build());
        return room.getId();
    }
}
