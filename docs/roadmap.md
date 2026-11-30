# ShowMe Backend — 개발 로드맵

> 작성일: 2026-11-05  
> 연계 프론트: [sns-admin](../sns-admin)

---

## Phase 1 — 프로젝트 셋업 & core 모듈 ✅

**목표**: 멀티모듈 뼈대 + 공유 엔티티 + DB 연결 완성  
**완료일**: 2026-11-11

### 1-1. 프로젝트 초기화
- [x] Spring Boot 3.4.1 + Java 21 멀티모듈 Gradle 프로젝트 생성
- [x] 모듈 구성: core / api-admin / api-user
- [x] Gradle wrapper 설정
- [x] .gitignore 설정 (민감 정보 제외)
- [x] docker-compose.dev.yml (로컬 MySQL 컨테이너)

### 1-2. core 모듈 — 공유 엔티티
- [x] 공통 응답 형식 (`ApiResponse<T>`, `PageResponse<T>`)
- [x] 공통 예외 (`BusinessException`, `ErrorCode`)
- [x] 글로벌 예외 핸들러 (`GlobalExceptionHandler`)
- [x] JPA BaseEntity (createdAt, updatedAt)
- [x] Member 엔티티 (회원 기본 정보)
- [x] QueryDSL 설정

### 1-3. 공통 설정
- [x] application.yml / application-local.yml.example
- [x] DataSource, JPA 설정
- [x] README.md 초안

---

## Phase 2 — api-admin 인증 & Spring Security ✅

**목표**: 관리자 JWT 인증 흐름 완성  
**완료일**: 2026-11-16

- [x] JWT Provider (토큰 생성·검증·파싱, access/refresh 타입 구분)
- [x] JwtAuthenticationFilter
- [x] Spring Security Config (관리자 Role — SUPER / ADMIN, CORS, 401·403 JSON 응답)
- [x] AdminMember 엔티티 + Repository
- [x] AdminRefreshToken 엔티티 (Refresh Token Rotation)
- [x] Flyway `V1` 마이그레이션 (member · admin_member · admin_refresh_token)
- [x] `POST /admin/auth/login` — 로그인
- [x] `POST /admin/auth/refresh` — 토큰 재발급
- [x] `POST /admin/auth/logout`
- [x] Swagger UI 연동 (Bearer 인증 스킴)

**검증**: 로컬 MySQL 컨테이너에서 기동 후 로그인 → 재발급 → 사용된 refresh 재사용 거부 → 로그아웃 흐름 확인

**작업 중 발견·수정**
- core의 엔티티·리포지토리가 앱 모듈에서 스캔되지 않던 문제 → `JpaConfig`에 스캔 범위 명시
- 같은 초에 재발급하면 동일한 refresh 토큰이 생성돼 유니크 제약 위반 → 토큰에 `jti`(UUID) 추가

---

## Phase 3 — api-admin 회원 관리 ✅

**목표**: sns-admin 회원 메뉴 API 완성  
**완료일**: 2026-11-17

- [x] MemberSanction 엔티티 (제재 이력 — 정지·해제·강제 탈퇴·복구)
- [x] Follow 엔티티, 기본 Post 엔티티 (회원 상세의 팔로워·피드 수 집계용으로 선행 도입)
- [x] Flyway `V2` 마이그레이션 (member.suspended_until · member_sanction · follow · post)
- [x] `GET /admin/members` — 목록 (닉네임·이메일 검색, 상태·가입일 필터, 페이지네이션, QueryDSL)
- [x] `GET /admin/members/{id}` — 상세 (프로필 + 팔로워·팔로잉·피드 수)
- [x] `GET /admin/members/{id}/posts` — 회원 피드 (삭제·블라인드 포함)
- [x] `GET /admin/members/{id}/followers` — 팔로워
- [x] `GET /admin/members/{id}/followings` — 팔로잉
- [x] `GET /admin/members/{id}/sanction-history` — 제재 이력
- [x] `PATCH /admin/members/{id}/sanction` — 계정 정지 (기간 지정 / 무기한)
- [x] `PATCH /admin/members/{id}/sanction/release` — 정지 해제
- [x] `PATCH /admin/members/{id}/withdraw` — 강제 탈퇴
- [x] `PATCH /admin/members/{id}/restore` — 계정 복구

**검증**: 로컬 MySQL에 테스트 회원·팔로우·게시물을 넣고 검색·필터·페이지·집계·상태 전이(정지 → 해제, 탈퇴 → 복구)와 잘못된 전이 거부, 제재 이력 기록을 확인

---

## Phase 4 — api-admin 피드·신고·공지·FAQ ✅

**목표**: sns-admin 콘텐츠·신고·고객센터 메뉴 API 완성  
**완료일**: 2026-11-18

### 4-1. 피드(게시물) 관리
- [x] Post 확장 (공개 범위 · 미디어 · 태그) / PostComment / PostLike 엔티티
- [x] `GET /admin/posts` — 목록 (본문·작성자 검색, 상태 PUBLIC·PRIVATE·BLINDED, 작성일 필터, 신고 수)
- [x] `GET /admin/posts/{id}` — 상세 (미디어·태그·신고 수)
- [x] `GET /admin/posts/{id}/comments` — 댓글 목록 (답글·삭제·블라인드 포함)
- [x] `GET /admin/posts/{id}/likes` — 좋아요 목록
- [x] `PATCH /admin/posts/{id}/blind` · `/unblind` — 블라인드 처리·해제
- [x] `DELETE /admin/posts/{id}` — 삭제 (소프트 삭제)
- [x] `DELETE /admin/comments/{id}` — 댓글 삭제 (게시물 댓글 수 차감)

### 4-2. 신고 관리
- [x] Report 엔티티 (대상: FEED · COMMENT · MEMBER)
- [x] `GET /admin/reports` — 목록 (처리 상태·대상 유형 필터)
- [x] `GET /admin/reports/{id}` — 상세 (대상 요약 + 같은 대상 누적 신고 수)
- [x] `GET /admin/reports/{id}/history` — 처리 이력 (같은 대상의 신고와 처리 결과)
- [x] `PATCH /admin/reports/{id}` — 처리 (경고 · 블라인드 · 정지 · 기각, 정지 시 제재 이력 기록)

### 4-3. 공지사항
- [x] Notice 엔티티
- [x] `GET /admin/notices` — 목록 (제목 검색, 게시 여부 필터)
- [x] `GET /admin/notices/{id}` — 상세
- [x] `POST /admin/notices` — 작성
- [x] `PUT /admin/notices/{id}` — 수정
- [x] `DELETE /admin/notices/{id}` — 삭제 (소프트 삭제)

### 4-4. FAQ
- [x] Faq 엔티티
- [x] `GET /admin/faqs` — 목록 (질문·답변 검색, 카테고리 필터)
- [x] `GET /admin/faqs/{id}` — 상세
- [x] `POST /admin/faqs` — 작성
- [x] `PUT /admin/faqs/{id}` — 수정
- [x] `DELETE /admin/faqs/{id}` — 삭제 (소프트 삭제)

- [x] Flyway `V3` 마이그레이션 (post 확장 · post_media · post_tag · post_comment · post_like · report · notice · faq)

**검증**: 로컬 MySQL에 게시물·댓글·좋아요·신고 데이터를 넣고 검색·필터·블라인드·삭제, 신고 처리 4종의 실제 반영(게시물·댓글 블라인드, 작성자 정지와 제재 이력), 잘못된 처리 거부, 공지·FAQ CRUD를 확인

**작업 중 발견·수정**
- 잘못된 enum 값·깨진 JSON이 500으로 응답되던 문제 → 400으로 처리
- 잘못된 검색 조건이 내부 클래스명이 담긴 메시지로 응답되던 문제 → 필드명만 알려주도록 정리

---

## Phase 5 — api-admin 대시보드 통계 ✅

**목표**: sns-admin 대시보드 메뉴 API 완성  
**완료일**: 2026-11-19

- [x] `GET /admin/stats/summary` — 통계 요약 카드 (총 회원(탈퇴 제외), 오늘 가입자, 총 게시물(삭제 제외), 미처리 신고)
- [x] `GET /admin/stats/members/trend` — 가입자 추이 (일별, 기본 최근 14일·최대 90일, 빈 날 0 채움)
- [x] `GET /admin/stats/posts/trend` — 게시물 추이 (일별, 같은 규칙)
- [x] `GET /admin/stats/reports/pending` — 미처리 신고 현황 (최근 N건)
- [x] `GET /admin/stats/members/recent` — 최근 가입 회원 (대시보드 목록용으로 추가)

**검증**: 로컬 MySQL에서 같은 조건을 SQL로 직접 집계한 값과 API 응답(요약 4종, 일별 추이)이 일치하는지 비교, 기간·개수 파라미터 검증 확인

**작업 중 발견·수정**
- 쿼리 파라미터 제약(`size` 범위 등) 위반이 500으로 응답되던 문제 → 400으로 처리

---

## Phase 6 — api-user 인증 & 회원 & 팔로우 ✅

**목표**: 사용자 JWT 인증 + 소셜 프로필 기능 완성  
**완료일**: 2026-11-23

### 6-1. 사용자 인증
- [x] 사용자 JWT Provider / Filter (관리자와 분리, Refresh 14일)
- [x] Spring Security Config (사용자 Role)
- [x] `POST /auth/sms/send` — SMS 인증번호 발송 (발송 인터페이스 + 로컬용 로그 구현)
- [x] `POST /auth/sms/verify` — 인증번호 확인 (3분 유효, 5회 실패 시 재발송 필요)
- [x] `POST /auth/signup` — 회원가입 (휴대폰 인증 필수, 가입 즉시 토큰 발급)
- [x] `POST /auth/login` — 로그인 (탈퇴·정지 차단, 기한 지난 정지는 자동 해제)
- [x] `POST /auth/refresh` — 토큰 재발급 (Rotation)
- [x] `POST /auth/logout`
- [x] `PUT /auth/fcm-token` — FCM 토큰 등록
- [x] `GET /auth/check/nickname` — 닉네임 중복 확인

### 6-2. 회원 프로필
- [x] `GET /users/me` — 내 프로필
- [x] `PUT /users/me` — 프로필 수정 (보낸 항목만)
- [x] `PUT /users/me/password` — 비밀번호 변경 (다른 기기 세션 종료)
- [x] `DELETE /users/me` — 탈퇴 신청 (30일 유예) / `POST /users/me/withdrawal/cancel` — 취소
- [x] `GET /users/{memberId}` — 타인 프로필 (탈퇴했거나 나를 차단한 회원은 404)
- [x] `GET /users/me/liked-posts` — 좋아요한 게시물
- [x] `GET /users/me/bookmarks` — 북마크 목록 (PostBookmark 엔티티 선행 도입)
- [x] `POST /users/{memberId}/block` / `DELETE` — 차단/해제 (차단 시 양방향 팔로우 해제)
- [x] `POST /users/{memberId}/report` — 신고 (대기 중 중복 신고 방지)

### 6-3. 팔로우
- [x] Follow 엔티티 (Phase 3에서 선행 도입)
- [x] `POST /users/{id}/follow` — 팔로우 (차단 관계·정지 회원 불가)
- [x] `DELETE /users/{id}/follow` — 언팔로우
- [x] `GET /users/{id}/followers` — 팔로워 목록 (내가 팔로우 중인지 함께 반환)
- [x] `GET /users/{id}/following` — 팔로잉 목록

- [x] Flyway `V4` 마이그레이션 (member_refresh_token · sms_verification · member_block · post_bookmark, 닉네임 유니크)

**검증**: api-user를 로컬 MySQL로 띄워 가입부터 탈퇴 취소까지 59개 시나리오 확인 — SMS 인증 실패·잠금, 입력 검증, 토큰 회전, 팔로우·차단 관계 규칙, 좋아요·북마크 목록의 노출 규칙(삭제·블라인드·남의 비공개 글 제외), 정지 기한 자동 해제

**작업 중 발견·수정**
- api-user가 AWS 리전을 찾지 못해 기동에 실패하던 문제 (Phase 1부터 잠재) → 리전 기본값 지정

---

## Phase 7 — api-user 게시물 & 댓글 & 검색 ✅

**목표**: SNS 핵심 콘텐츠 API + 파일 업로드 완성  
**완료일**: 2026-11-25

### 7-1. 파일 업로드
- [x] 저장소 추상화 `FileStorage` — S3 / 로컬 디스크를 `storage.type` 설정으로 전환
- [x] `POST /files/image` — 이미지 (jpg·png·gif·webp, 10MB, 파일 시그니처 검사)
- [x] `POST /files/video` — 비디오 (mp4·mov, 100MB)
- [x] `POST /files/audio` — 오디오 (mp3·m4a·aac·wav, 20MB)
- [x] 저장 경로는 UUID — 원본 파일명 미사용

### 7-2. 게시물
- [x] Post 수정 메서드 / PostBookmark(Phase 6 선행) / PostHidden 엔티티
- [x] 노출 규칙 단일화 `PostAccessPolicy` — 삭제·남의 비공개·블라인드·차단 관계·탈퇴 작성자 글은 404
- [x] `POST /posts` — 작성 (자체 업로드 미디어만 허용, 본문 #해시태그 자동 태그)
- [x] `GET /posts/{id}` — 상세
- [x] `PUT /posts/{id}` — 수정
- [x] `DELETE /posts/{id}` — 삭제
- [x] `GET /posts/feed/following` — 팔로잉 피드 (커서 페이지네이션)
- [x] `GET /posts/feed/recommend` — 추천 피드 (최근 7일 반응순, 관심 없음·차단·팔로잉 제외)
- [x] `GET /users/{memberId}/posts` — 회원 게시물 목록 (프로필 그리드용으로 추가)
- [x] `POST /posts/{id}/like` / `DELETE` — 좋아요
- [x] `POST /posts/{id}/bookmark` / `DELETE` — 북마크
- [x] `POST /posts/{id}/report` — 신고
- [x] `POST /posts/{id}/not-interested` — 관심없음

### 7-3. 댓글
- [x] CommentLike 엔티티
- [x] `POST /posts/{id}/comments` — 댓글·답글 작성 (답글의 답글 불가)
- [x] `GET /posts/{id}/comments` — 댓글 목록 (커서, 답글 수, 답글 남은 삭제 댓글은 자리 유지)
- [x] `GET /posts/comments/{id}/replies` — 답글 목록
- [x] `PUT /posts/comments/{id}` — 수정
- [x] `DELETE /posts/comments/{id}` — 삭제 (댓글 작성자 또는 게시물 작성자)
- [x] `POST /posts/comments/{id}/like` / `DELETE` — 좋아요
- [x] `POST /posts/comments/{id}/report` — 신고

### 7-4. 검색
- [x] SearchLog 엔티티 (이력 삭제는 숨김 처리 — 인기 검색어 집계 보존)
- [x] `GET /search` — 통합 검색 (회원·게시물·태그, `#태그` 정확 일치)
- [x] `GET /search/suggestions` — 자동완성 (닉네임·태그 앞부분 일치)
- [x] `GET /search/popular` — 인기 검색어 (최근 7일, 검색한 사람 수 기준)
- [x] `GET /search/history` — 검색 이력 (검색어별 최근 1건)
- [x] `DELETE /search/history/{id}` · `DELETE /search/history` — 이력 삭제

- [x] Flyway `V5` 마이그레이션 (comment_like · post_hidden · search_log, 피드·검색 인덱스)

**검증**: 로컬 저장소 모드로 api-user를 띄워 86개 시나리오 확인 — 업로드 검증(위장 파일·용량·형식), 외부·경로 조작 미디어 URL 거부, 노출 규칙, 커서 페이지, 댓글 트리, 검색·인기 검색어, 차단 관계. Phase 6 시나리오(63개)도 회귀 확인. 좋아요·북마크·댓글 좋아요·팔로우와 각 취소를 20건씩 동시에 보내 1건만 성공하고 카운트가 정확한지 확인

**작업 중 발견·수정**
- Hibernate 6이 ORDER BY 의 비교식을 받지 않아 회원 검색이 500 → CASE 식으로 변경
- 좋아요 취소 등을 동시에 보내면 500 — 파생 `deleteBy` 가 조회 후 건별 삭제라 충돌 → 단일 DELETE 문으로 변경 (Phase 2·6의 팔로우·차단·토큰 삭제도 함께)

---

## Phase 8 — api-user 알림(FCM) & 채팅 & 고객센터 ✅

**목표**: 실시간 알림 파이프라인 + WebSocket 채팅 완성  
**완료일**: 2026-11-27

### 8-1. 알림 (FCM 연동)
- [x] Notification · NotificationSetting 엔티티 (문구는 저장하지 않고 조회 시점 닉네임으로 생성)
- [x] `PushSender` 추상화 — `firebase.enabled` 로 FCM / 로그 전환, 무효 토큰 응답 시 회원 토큰 삭제
- [x] `NotificationWriter` (core) — 자기 자신·차단 관계·탈퇴 회원 제외, 좋아요·팔로우 반복 시 24시간 중복 방지, 커밋 후 비동기 푸시
- [x] 도메인 이벤트 연결 — 팔로우·게시물 좋아요·댓글·답글·댓글 좋아요가 커밋된 뒤 별도 트랜잭션에서 알림 생성
- [x] `GET /notifications` — 알림 목록 (커서)
- [x] `GET /notifications/unread-count` — 미읽음 수
- [x] `PATCH /notifications/{id}/read` · `PATCH /notifications/read-all` — 읽음 처리
- [x] `GET` · `PUT /notifications/settings` — 푸시 수신 설정 (목록에는 설정과 무관하게 쌓임)

### 8-2. 채팅 (WebSocket)
- [x] ChatRoom / ChatParticipant / ChatMessage 엔티티 (1:1, 참여자별 읽음 위치)
- [x] WebSocket + STOMP 설정 — CONNECT 시 JWT 인증, SUBSCRIBE 시 참여자 확인
- [x] `POST /chat/rooms` — DM 채팅방 열기 (있으면 기존 방, 동시 생성 대비)
- [x] `GET /chat/rooms` — 채팅방 목록 (최근 대화순, 방별 미읽음)
- [x] `GET /chat/rooms/{id}/messages` — 메시지 목록 (커서)
- [x] `POST /chat/rooms/{id}/messages` — REST 전송 (WebSocket 미사용 환경용)
- [x] `PATCH /chat/rooms/{id}/read` — 읽음 처리 (상대에게 READ 이벤트 방송)
- [x] `GET /chat/rooms/unread-count` — 전체 미읽음 수
- [x] 실시간 송수신 — SEND `/pub/chat/{roomId}` → `/topic/chat/rooms/{roomId}` 방송(커밋 후), 오류는 `/user/queue/errors`
- [x] 차단 관계면 채팅 불가, 상대에게 채팅 푸시

### 8-3. 고객센터 (api-user)
- [x] `GET /notices` — 공지사항 목록 (읽음 여부 포함)
- [x] `GET /notices/{id}` — 공지사항 상세 (열람 시 읽음 처리)
- [x] `GET /notices/unread-count` — 미읽음 공지 수
- [x] `GET /faqs` — FAQ 목록 (카테고리·키워드)
- [x] `POST /inquiries` — 1:1 문의 작성
- [x] `GET /inquiries/me` · `GET /inquiries/{id}` — 내 문의 목록·상세
- [x] api-admin `GET /admin/inquiries` · `PUT /admin/inquiries/{id}/answer` — 문의 답변 (첫 답변 시 사용자 알림, 추가)

- [x] Flyway `V6` 마이그레이션 (notification · notification_setting · chat_room · chat_participant · chat_message · notice_read · inquiry)

**검증**: api-user·api-admin을 함께 띄워 확인
- REST 43개 — 알림 생성 규칙(자기 자신·차단·중복 방지·답글/댓글 분기), 닉네임 변경 반영, 읽음 처리, 푸시 설정, 공지 읽음, 문의 작성·답변·알림
- WebSocket 22개(Node 내장 WebSocket으로 STOMP 프레임 직접 송수신) — 토큰 없는/잘못된 CONNECT 거부, 비참여자 구독 거부, 실시간 수신, REST 전송의 실시간 방송, 오류 큐 격리, READ 이벤트, 차단 시 전송 거부
- Phase 6·7 시나리오 회귀 (63개·86개)

**작업 중 발견·수정**
- 알림 설정 필드 누락 시 어떤 필드인지 알 수 없던 검증 메시지 → 필드명 포함

---

## Phase 9 — 테스트 & CI/CD & 마무리 ✅

**목표**: 품질 검증 + 자동 배포 + 포트폴리오 완성  
**완료일**: 2026-11-30

### 9-1. 테스트
- [x] JUnit 5 + Mockito 단위 테스트 — 도메인 규칙, 노출 정책, 알림 생성 규칙, 인증·SMS, 업로드 검증, 신고 처리, 상태 전이, 통계
- [x] 통합 테스트 — **H2 대신 Testcontainers MySQL 8.4** (Flyway 마이그레이션 + `ddl-auto=validate` 포함)
- [x] API 계층 테스트 — MockMvc로 HTTP → Security → 서비스 → QueryDSL → MySQL 전 구간
- [x] 동시성 회귀 테스트 — 20 스레드 동시 좋아요·취소·팔로우·언팔로우
- [x] 커버리지 — JaCoCo, 서비스 계층 라인 core 70.5% · api-user 88.9% · api-admin 81.9% (목표 60% 이상)

### 9-2. CI/CD
- [x] GitHub Actions CI — PR·main push 시 `./gradlew build`(전체 테스트), 커버리지 요약, 리포트 아티팩트
- [x] CD — CI 성공 시 모듈별 Docker 이미지를 GHCR에 푸시 (`:latest`, `:sha`)
- [x] 서버 배포 단계 — `DEPLOY_ENABLED` 변수와 SSH 시크릿으로 켜는 구조 (기본 비활성)
- [x] 멀티 스테이지 Dockerfile (alpine JRE, 비 root 실행), 배포용 `deploy/docker-compose.prod.yml`

### 9-3. 마무리
- [x] README 완성 (아키텍처·설계 결정·API 개요·테스트·CI/CD·잡은 버그·한계)
- [x] Swagger 주석 — REST 115개 전부 `@Operation` 확인
- [x] 아키텍처·CI/CD 다이어그램 (Mermaid)

**검증**: 전체 테스트 103개 통과. 회귀 테스트는 수정 전 코드로 되돌렸을 때 실패하는 것까지 확인(노출 정책의 차단 규칙, 동시 삭제). Docker 이미지를 로컬 MySQL에 붙여 기동·Swagger·인증 응답 확인. GitHub Actions에서 CI 실행 확인

**로드맵과 달라진 점**
- 테스트 DB를 H2에서 실제 MySQL(Testcontainers)로 — 마이그레이션이 MySQL 문법이고 잡은 버그 다수가 실제 DB에서만 재현됨
- "main 머지 시 EC2 자동 배포" → 이미지 배포(GHCR)까지 자동, 서버 반영은 설정으로 켜는 구조. 기존 EC2는 운영 중인 실무 서비스라 포트폴리오를 자동 배포하지 않음

**작업 중 발견·수정**
- Docker Engine 29에서 Testcontainers가 Docker를 인식하지 못함 → 테스트 클래스패스에 `docker-java.properties`(API 1.44)
- 테스트 클래스가 바뀌면 DB 접속 실패 → 클래스마다 컨테이너를 내리던 `@Container` 대신 JVM당 1회 기동하는 싱글턴 컨테이너

---

## 기술 스택 요약

| 분류 | 기술 | 버전 |
|------|------|------|
| Language | Java | 21 |
| Framework | Spring Boot | 3.4.1 |
| Build | Gradle (Multi-module) | 8.11.1 |
| ORM | Spring Data JPA + QueryDSL | — / 5.1.0 |
| DB | MySQL | 8.4 |
| Auth | JWT (jjwt) | 0.12.6 |
| Security | Spring Security | 6 |
| Docs | SpringDoc OpenAPI | 2.8.6 |
| Push | Firebase Admin SDK (FCM) | 9.3.0 |
| Storage | AWS S3 (Spring Cloud AWS) | 3.2.1 |
| Realtime | Spring WebSocket + STOMP | — |
| Container | Docker + Docker Compose | — |
| Test | JUnit 5 · Mockito · Testcontainers(MySQL) · JaCoCo | — |
| CI/CD | GitHub Actions → GHCR (Docker) | — |
