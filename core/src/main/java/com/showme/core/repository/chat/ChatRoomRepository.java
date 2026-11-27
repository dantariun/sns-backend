package com.showme.core.repository.chat;

import com.showme.core.entity.chat.ChatRoom;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ChatRoomRepository extends JpaRepository<ChatRoom, Long> {

    Optional<ChatRoom> findByMemberAIdAndMemberBId(Long memberAId, Long memberBId);
}
