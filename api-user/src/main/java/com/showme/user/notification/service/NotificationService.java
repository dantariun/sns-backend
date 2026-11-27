package com.showme.user.notification.service;

import com.querydsl.jpa.impl.JPAQueryFactory;
import com.showme.core.common.CursorResponse;
import com.showme.core.entity.member.Member;
import com.showme.core.entity.notification.Notification;
import com.showme.core.entity.notification.NotificationSetting;
import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.core.notification.NotificationMessages;
import com.showme.core.repository.member.MemberRepository;
import com.showme.core.repository.notification.NotificationRepository;
import com.showme.core.repository.notification.NotificationSettingRepository;
import com.showme.user.common.AuthorResponse;
import com.showme.user.notification.dto.NotificationResponse;
import com.showme.user.notification.dto.NotificationSettingRequest;
import com.showme.user.notification.dto.NotificationSettingResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.showme.core.entity.notification.QNotification.notification;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationSettingRepository settingRepository;
    private final MemberRepository memberRepository;
    private final JPAQueryFactory queryFactory;

    public CursorResponse<NotificationResponse> list(Long me, Long cursor, int size) {
        List<Notification> rows = queryFactory.selectFrom(notification)
                .where(notification.receiverId.eq(me), cursor != null ? notification.id.lt(cursor) : null)
                .orderBy(notification.id.desc())
                .limit(size + 1L)
                .fetch();

        Map<Long, Member> actors = memberRepository.findAllById(
                        rows.stream().map(Notification::getActorId).filter(Objects::nonNull).distinct().toList())
                .stream().collect(Collectors.toMap(Member::getId, Function.identity()));

        List<NotificationResponse> content = rows.stream().map(n -> {
            Member actor = n.getActorId() != null ? actors.get(n.getActorId()) : null;
            AuthorResponse author = n.getActorId() == null ? null
                    : actor != null ? AuthorResponse.from(actor) : AuthorResponse.unknown(n.getActorId());
            return new NotificationResponse(n.getId(), n.getType(), author, n.getTargetId(), n.getPostId(),
                    NotificationMessages.of(n.getType(), actor != null ? actor.getNickname() : null),
                    n.isRead(), n.getCreatedAt());
        }).toList();
        return CursorResponse.of(content, size, NotificationResponse::id);
    }

    public long unreadCount(Long me) {
        return notificationRepository.countByReceiverIdAndReadAtIsNull(me);
    }

    @Transactional
    public void read(Long me, Long notificationId) {
        notificationRepository.findByIdAndReceiverId(notificationId, me)
                .orElseThrow(() -> new BusinessException(ErrorCode.NEWS_ITEM_NOT_FOUND))
                .read();
    }

    @Transactional
    public int readAll(Long me) {
        return notificationRepository.readAll(me, LocalDateTime.now());
    }

    public NotificationSettingResponse getSetting(Long me) {
        return NotificationSettingResponse.from(
                settingRepository.findById(me).orElseGet(() -> NotificationSetting.defaultsFor(me)));
    }

    @Transactional
    public NotificationSettingResponse updateSetting(Long me, NotificationSettingRequest r) {
        NotificationSetting setting = settingRepository.findById(me)
                .orElseGet(() -> settingRepository.save(NotificationSetting.defaultsFor(me)));
        setting.update(r.followPush(), r.likePush(), r.commentPush(), r.chatPush(), r.noticePush());
        return NotificationSettingResponse.from(setting);
    }
}
