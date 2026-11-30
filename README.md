# ShowMe Backend

[![CI](https://github.com/dantariun/sns-backend/actions/workflows/ci.yml/badge.svg)](https://github.com/dantariun/sns-backend/actions/workflows/ci.yml)

SNS 플랫폼 백엔드 포트폴리오 프로젝트.  
Spring Boot 멀티모듈 구조로 관리자 API(api-admin)와 사용자 API(api-user)를 단일 레포지토리에서 운영한다.

> [!IMPORTANT]
> **이 저장소의 코드는 한 줄도 직접 타이핑하지 않았습니다.**
> 설계 방향과 기술 판단을 자연어 프롬프트로 지시하고, [Claude Code](https://claude.com/claude-code)가
> 에이전트·스킬·자동화 도구를 활용해 코드·문서·커밋을 전부 작성했습니다.

연관 프로젝트: [loop-sns-showcase](https://github.com/dantariun/loop-sns-showcase) (React Native 앱) · [sns-admin-dashboard](https://github.com/dantariun/sns-admin-dashboard) (관리자 웹)

| | |
|---|---|
| API | **115개** — 관리자 43 · 사용자 72 (전부 Swagger 문서화) |
| DB | MySQL 8.4 · 테이블 27개 · Flyway 마이그레이션 6단계 |
| 실시간 | WebSocket(STOMP) 1:1 채팅 · FCM 푸시 |
| 테스트 | **103개** — 단위 + 실제 MySQL(Testcontainers) 통합 · 서비스 계층 라인 커버리지 70~89% |
| CI/CD | GitHub Actions — PR 빌드·테스트 · main 머지 시 Docker 이미지 GHCR 배포 |

---

## 목차

- [어떻게 만들어졌나 — AI 에이전트 기반 개발](#어떻게-만들어졌나--ai-에이전트-기반-개발)
- [아키텍처](#아키텍처)
- [설계 결정](#설계-결정)
- [API 개요](#api-개요)
- [테스트](#테스트)
- [CI/CD](#cicd)
- [개발하며 잡은 버그](#개발하며-잡은-버그)
- [로컬 실행](#로컬-실행)
- [개발 진행 현황](#개발-진행-현황)
- [범위와 한계](#범위와-한계)

---

## 어떻게 만들어졌나 — AI 에이전트 기반 개발

sns-app과 같은 방향성으로, **"프롬프트와 에이전트만으로 실무 수준의 백엔드를 단계적으로 쌓아 올릴 수 있는가"** 를 산출물로 남기는 프로젝트입니다.

### 역할 분담

| 사람(프롬프트) | 에이전트(Claude Code) |
|---|---|
| 무엇을 만들지 — "운영 중인 실무 백엔드를 공개용 포트폴리오로" | 실무 프로젝트 분석, 공개 범위 산정 |
| 범위 결정 — "sns-admin 프론트와 기능 일치", "커머스 기능 제외" | 요구사항 정의서·로드맵 작성 |
| 제약 — "실무 코드 수정 금지", "민감 정보 비공개" | 참조만 하고 새로 작성, 비밀값은 환경변수·예시 파일로 분리 |
| 진행 방식 — "Phase 단위로 커밋해 고도화 과정을 보여줄 것" | Phase별 구현 → 실제 기동 검증 → 로드맵 갱신 → 커밋·푸시 |
| 승인과 반려 — 범위 축소, 이력 재작성, 방향 수정 | 수정 반영, 재검증 |

### 활용한 도구

| 도구 | 용도 |
|---|---|
| **Claude Code** | 코드·문서·커밋 메시지 작성, 빌드·서버 기동·API 호출로 검증 |
| **커스텀 스킬 `portfolio-setup`** | 진행 중인 실무 프로젝트를 분석해 빈 뼈대 + 요구사항 정의서 + 로드맵을 갖춘 포트폴리오 프로젝트로 구성하는 작업을 재사용 가능한 절차로 정리 |
| **서브 에이전트** | 참조 프로젝트 탐색·분석 |
| **검증 스크립트** | Phase마다 서버를 실제로 띄워 Python(REST)·Node(WebSocket/STOMP) 시나리오를 실행 |

### 진행 방식

```
1. 실무 프로젝트(비공개) 분석        → 모듈·엔티티·API 인벤토리
2. 범위 정의                         → 연계 프론트(sns-admin) 기준으로 SNS 기능만 선별
3. 문서 우선                         → 요구사항 정의서 · 로드맵 작성
4. 빈 뼈대에서 시작                  → 소스 복사 없이 Phase별로 새로 작성
5. Phase 단위 커밋                   → 실제 기동·시나리오 검증 → 로드맵·README 갱신 → 커밋·푸시
```

"컴파일이 되면 끝"이 아니라 **매 Phase 서버를 띄워 API를 호출**했고, 그 과정에서 빌드로는 드러나지 않는 버그를
여럿 잡았습니다 → [개발하며 잡은 버그](#개발하며-잡은-버그)

### 솔직한 한계

- **사람의 판단을 대체하지는 않았습니다.** 범위·방향 결정은 전부 프롬프트에서 나왔습니다.
- **잘 아는 도메인이라 가능했습니다.** 같은 서비스를 실무에서 먼저 개발해 두었기에 결과물의 옳고 그름을 검수할 수 있었습니다.

---

## 아키텍처

```mermaid
flowchart LR
  subgraph Clients
    WEB["sns-admin<br/>(관리자 웹)"]
    APP["모바일 앱"]
  end

  subgraph Backend["showme-backend (Gradle 멀티모듈)"]
    ADMIN["api-admin :8081<br/>회원·피드·신고·공지·FAQ·문의·통계"]
    USER["api-user :8080<br/>인증·게시물·댓글·검색·알림·채팅"]
    CORE["core<br/>Entity · Repository · NotificationWriter · PushSender"]
  end

  WEB -->|REST + JWT| ADMIN
  APP -->|REST + JWT| USER
  APP <-->|WebSocket / STOMP| USER
  ADMIN --> CORE
  USER --> CORE
  CORE --> DB[("MySQL 8.4<br/>Flyway")]
  USER -->|업로드| S3[("S3 / 로컬 디스크")]
  CORE -->|푸시| FCM["Firebase FCM"]
```

| 모듈 | 역할 |
|---|---|
| `core` | 엔티티·리포지토리, 공통 응답·예외, QueryDSL·JPA 설정, **알림 작성기와 푸시 발송**(두 앱이 함께 사용), Flyway 마이그레이션 |
| `api-admin` | 운영자 API. 관리자 전용 JWT(SUPER·ADMIN 역할) |
| `api-user` | 사용자 앱 API. 사용자 JWT, WebSocket 채팅, 파일 업로드 |

관리자와 사용자는 **계정·토큰·Security 설정을 완전히 분리**했습니다. 한쪽 토큰으로 다른 쪽 API를 부를 수 없습니다.

---

## 설계 결정

| 문제 | 결정 |
|---|---|
| 게시물 노출 규칙(삭제·비공개·블라인드·차단·탈퇴)이 상세·좋아요·댓글·신고마다 흩어지면 하나만 빠져도 새어 나간다 | **`PostAccessPolicy` 단일 출처**. 볼 수 없는 글은 존재 여부를 숨기기 위해 모두 404 |
| 좋아요 연타·동시 요청에 카운트가 어긋난다 | 카운트는 **DB에서 원자적으로 증감**(`set count = count + 1`), 관계 행은 유니크 제약 + **단일 DELETE 문**으로 삭제 |
| 알림 생성이 실패하면 좋아요까지 롤백되거나, 롤백된 행동에 알림이 나간다 | 도메인 이벤트 → **커밋 후(`@TransactionalEventListener`) 별도 트랜잭션**에서 알림 생성, 푸시는 커밋 후 **비동기** |
| 알림 문구에 닉네임을 저장하면 닉네임 변경이 반영되지 않는다 | 문구는 저장하지 않고 **조회 시점에 생성** |
| 좋아요를 눌렀다 뗐다 반복하면 알림이 쌓인다 | 같은 (수신자·발신자·유형·대상) 알림은 **24시간 중복 방지** |
| 게시물에 외부 URL을 넣어 피싱·추적 링크를 심을 수 있다 | 미디어는 **우리 저장소가 발급한 URL만** 허용. 이미지는 확장자가 아니라 **파일 시그니처**로 검사 |
| 채팅 메시지를 받았는데 저장이 롤백되면 상대 화면에만 남는다 | STOMP 방송은 **커밋 후**. 구독은 **채팅방 참여자만**, CONNECT 시 JWT 검증 |
| 무한 스크롤에서 새 글이 끼면 offset 페이지가 밀린다 | 피드·댓글·알림·채팅은 **커서 페이지네이션**(`CursorResponse`) |
| 인기 검색어를 한 사람이 반복 검색으로 조작할 수 있다 | **검색한 사람 수(distinct)** 기준 집계. 이력 삭제는 숨김 처리라 집계에 영향 없음 |
| 로컬·CI 에서 AWS·Firebase 키 없이도 전체 흐름을 검증하고 싶다 | `FileStorage`·`PushSender`·`SmsSender` **인터페이스로 분리**, 설정 하나로 실제 구현 ↔ 로컬 구현 전환 |

---

## API 개요

전체 명세는 Swagger UI에서 확인할 수 있습니다 (로컬 실행 후 `/swagger-ui/index.html`).

### api-admin (`/admin/**`)

| 메뉴 | 주요 API |
|---|---|
| 인증 | 로그인 · 토큰 재발급(Rotation) · 로그아웃 |
| 대시보드 | 요약 카드 · 일별 가입자/게시물 추이(빈 날 0 채움) · 미처리 신고 · 최근 가입 |
| 회원 | 검색·필터·페이지 · 상세(팔로워·피드 수) · 피드·팔로워·팔로잉 · 정지/해제 · 강제 탈퇴/복구 · 제재 이력 |
| 피드 | 검색·상태 필터 · 상세 · 댓글·좋아요 목록 · 블라인드/해제 · 삭제 |
| 신고 | 목록 · 상세(대상 요약) · 처리 이력 · 처리(경고·블라인드·정지·기각 — 대상에 실제 반영) |
| 공지·FAQ | 작성·조회·수정·삭제(소프트) |
| 1:1 문의 | 목록 · 상세 · 답변(첫 답변 시 사용자 알림) |

### api-user

| 영역 | 주요 API |
|---|---|
| 인증 | SMS 인증(만료·5회 잠금) · 가입 · 로그인 · 재발급 · 로그아웃 · FCM 토큰 · 닉네임 확인 |
| 회원 | 내 프로필·수정 · 비밀번호 변경 · 30일 유예 탈퇴/취소 · 타인 프로필 · 좋아요·북마크 목록 · 차단 · 신고 |
| 팔로우 | 팔로우/언팔로우 · 팔로워·팔로잉(맞팔 여부) |
| 게시물 | 작성·수정·삭제 · 팔로잉 피드(커서) · 추천 피드(7일 반응순) · 좋아요 · 북마크 · 신고 · 관심 없음 |
| 댓글 | 댓글·답글(1단계) · 목록(답글 수) · 수정·삭제 · 좋아요 · 신고 |
| 검색 | 통합(회원·게시물·태그, `#태그` 정확 일치) · 자동완성 · 인기 검색어 · 이력 |
| 파일 | 이미지·비디오·오디오 업로드 (S3 / 로컬) |
| 알림 | 목록 · 미읽음 · 읽음/모두 읽음 · 푸시 수신 설정 |
| 채팅 | 방 열기 · 목록(방별 미읽음) · 메시지(커서) · 읽음 · WebSocket `SEND /pub/chat/{roomId}` → `/topic/chat/rooms/{roomId}` |
| 고객센터 | 공지(읽음 여부·미읽음 수) · FAQ · 1:1 문의 |

---

## 테스트

```bash
./gradlew test          # 단위 + 통합 테스트 (Docker 필요)
./gradlew build         # 테스트 + JaCoCo 리포트 → */build/reports/jacoco/test/html
```

| 구분 | 방식 | 대상 |
|---|---|---|
| 단위 | JUnit 5 + Mockito | 도메인 규칙, 서비스 규칙(노출 정책·알림 생성 규칙·상태 전이·업로드 검증·신고 처리) |
| 통합 | **Testcontainers MySQL 8.4** + MockMvc | HTTP → Security → 서비스 → QueryDSL → MySQL 전 구간, Flyway 마이그레이션과 `ddl-auto=validate` |
| 동시성 | 실제 DB에서 20 스레드 동시 요청 | 좋아요·취소·팔로우·언팔로우가 정확히 1건만 반영되는지 |

**H2 대신 실제 MySQL을 쓴 이유** — 마이그레이션이 MySQL 문법이고, 이 프로젝트에서 잡은 버그 상당수(동시 삭제 충돌,
Hibernate 6 정렬식, 날짜 변환 집계)가 **실제 DB에서만 재현**되는 종류였습니다. 이 버그들은 회귀 테스트로 고정했고,
수정 전 코드로 되돌리면 테스트가 실패하는 것까지 확인했습니다.

| 모듈 | 서비스 계층 라인 커버리지 | 전체 라인 |
|---|---|---|
| core | 70.5% | 28.6% ※ |
| api-user | 88.9% | 79.8% |
| api-admin | 81.9% | 79.0% |

<sub>※ core 의 엔티티·리포지토리는 api-user·api-admin 테스트에서 실행되지만 JaCoCo 는 모듈별로 집계한다. DTO·설정·QueryDSL Q클래스는 집계에서 제외.</sub>

---

## CI/CD

```mermaid
flowchart LR
  PR["PR / push"] --> CI["CI<br/>./gradlew build<br/>(단위 + Testcontainers)"]
  CI -->|main 성공| IMG["CD: 이미지 빌드<br/>api-admin · api-user"]
  IMG --> GHCR[("GHCR<br/>:latest · :sha")]
  GHCR -. "DEPLOY_ENABLED=true 일 때만" .-> SRV["서버<br/>docker compose pull · up"]
```

| 워크플로 | 내용 |
|---|---|
| [`ci.yml`](.github/workflows/ci.yml) | PR·main push 시 빌드와 전체 테스트, 커버리지 요약을 Job Summary에 표시, 리포트 아티팩트 업로드 |
| [`cd.yml`](.github/workflows/cd.yml) | CI가 main에서 성공하면 모듈별 이미지를 `ghcr.io/dantariun/sns-backend-{api-admin,api-user}`에 푸시 |
| 배포 단계 | 저장소 변수 `DEPLOY_ENABLED=true` 와 SSH 시크릿(`DEPLOY_HOST`·`DEPLOY_USER`·`DEPLOY_SSH_KEY`)을 설정했을 때만 서버에서 [`deploy/docker-compose.prod.yml`](deploy/docker-compose.prod.yml)로 갱신 |

이미지는 멀티 스테이지 [`Dockerfile`](Dockerfile)로 만들며, alpine JRE 위에서 **root가 아닌 사용자**로 실행됩니다.

---

## 개발하며 잡은 버그

매 Phase 실제로 서버를 띄워 호출하는 과정에서 발견했습니다. 빌드는 모두 통과하던 상태였습니다.

| Phase | 증상 | 원인 → 조치 |
|---|---|---|
| 2 | 서버가 뜨지 않음 | 앱 메인 클래스 패키지 밖의 core 엔티티·리포지토리가 스캔되지 않음 → `JpaConfig`에 스캔 범위 명시 |
| 2 | 같은 초에 재발급하면 500 | JWT `iat`가 초 단위라 동일 토큰 생성 → 유니크 위반. 토큰에 `jti`(UUID) 추가 |
| 4 | 잘못된 enum·깨진 JSON이 500, 내부 클래스명 노출 | 예외 핸들러 누락 → 400 응답 + 필드명만 안내 |
| 5 | `size=0` 같은 파라미터 위반이 500 | 메서드 검증 예외 미처리 → 400 |
| 6 | api-user 기동 실패 | S3 자동 설정이 AWS 리전을 못 찾음 (Phase 1부터 잠재) → 리전 기본값 지정 |
| 7 | 좋아요 취소를 동시에 보내면 500 | 파생 `deleteBy`가 조회 후 건별 삭제 → 충돌. **단일 DELETE 문**으로 변경 (팔로우·차단·토큰 삭제 포함) |
| 7 | 회원 검색 500 | Hibernate 6이 ORDER BY의 비교식 미지원 → CASE 식으로 변경 |
| 9 | 통합 테스트가 다른 클래스에서 DB 접속 실패 | `@Container`가 클래스마다 컨테이너를 내리지만 Spring은 컨텍스트를 재사용 → JVM당 1회 기동하는 싱글턴 컨테이너 |
| 9 | Docker 29에서 Testcontainers 인식 실패 | 엔진이 API 1.44 미만 요청 거부 → 테스트 클래스패스에 `docker-java.properties`로 API 버전 지정 |

---

## 로컬 실행

### 사전 요구사항

- JDK 21
- Docker (DB 컨테이너·통합 테스트)

### 1. DB 컨테이너 기동

```bash
docker compose -f docker-compose.dev.yml up -d
```

### 2. 환경 설정

```bash
cp api-admin/src/main/resources/application-local.yml.example api-admin/src/main/resources/application-local.yml
```

```bash
cp api-user/src/main/resources/application-local.yml.example api-user/src/main/resources/application-local.yml
```

`application-local.yml` 에 DB 비밀번호와 JWT 시크릿을 채웁니다 (커밋되지 않음).
파일 저장소는 기본이 로컬 디스크(`./uploads`), 푸시는 로그 출력이라 AWS·Firebase 키 없이 전체 기능이 동작합니다.

### 3. 실행

```bash
./gradlew :api-admin:bootRun --args='--spring.profiles.active=local'
```

```bash
./gradlew :api-user:bootRun --args='--spring.profiles.active=local'
```

| | Swagger UI |
|---|---|
| 관리자 | http://localhost:8081/swagger-ui/index.html |
| 사용자 | http://localhost:8080/swagger-ui/index.html |

### Docker 이미지로 실행

```bash
docker build --build-arg MODULE=api-user -t sns-backend-api-user .
```

---

## 개발 진행 현황

| Phase | 내용 | 상태 |
|-------|------|------|
| 1 | 프로젝트 셋업 & core 모듈 | ✅ 완료 |
| 2 | api-admin 인증 & Spring Security | ✅ 완료 |
| 3 | api-admin 회원 관리 | ✅ 완료 |
| 4 | api-admin 피드·신고·공지·FAQ | ✅ 완료 |
| 5 | api-admin 대시보드 통계 | ✅ 완료 |
| 6 | api-user 인증 & 회원 & 팔로우 | ✅ 완료 |
| 7 | api-user 게시물 & 댓글 & 검색 (S3 업로드) | ✅ 완료 |
| 8 | api-user 알림(FCM) & 채팅(WebSocket) & 고객센터 | ✅ 완료 |
| 9 | 테스트 & CI/CD & 마무리 | ✅ 완료 |

상세 항목과 Phase별 검증 내역은 [개발 로드맵](docs/roadmap.md), 범위는 [개발 요구사항 정의서](docs/requirements.md) 참고.

---

## 범위와 한계

- **실제 S3·FCM 발송은 검증하지 않았습니다.** 키 없이 동작하는 로컬 구현(디스크 저장·로그 출력)으로 전체 흐름을 검증했고,
  S3·FCM 구현은 컴파일과 설정까지만 확인했습니다.
- **SMS는 발송 인터페이스만 있습니다.** 업체 연동 구현을 `@Primary` 빈으로 추가하면 교체됩니다.
- **서버 자동 배포는 꺼져 있습니다.** 이미지 배포(GHCR)까지만 자동이고, 서버 반영 단계는 설정으로 켜야 실행됩니다.
- **채팅 브로커는 인메모리**입니다. 서버를 여러 대로 늘리면 외부 브로커(RabbitMQ·Redis 등)로 바꿔야 합니다.

---

## 브랜치 전략

```
main        기준 브랜치 — PR 병합만
feature/*   기능 개발
fix/*       버그 수정
docs/*      문서 작업
```
