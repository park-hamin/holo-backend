# Holo 백엔드 (holo-backend)

1인 가구 동네 커뮤니티 **Holo(홀로)**의 API 서버.
프론트는 `../holo-community` (React + Vite)이며, `/api/*` 요청을 Vite 프록시로 이 서버(9045)에 보낸다.

- Spring Boot 3.5 / Java 17 / Spring Data JPA / PostgreSQL / Lombok
- 실행: `./gradlew bootRun` (포트 9045)
- DB 비밀번호는 `src/main/resources/application-local.properties`에 둔다 (git 제외)
- DB 구조 설계 문서: `../holo-community/docs/db-schema.md`

## 작업 원칙

- 프로젝트를 바꾸는 작업은 **시작 전에 계획을 설명하고 확인을 받는다.**
- 구조 정리(이동·이름 변경)와 기능 변경은 **한 커밋에 섞지 않는다.**
- 주석은 한국어로, "왜 이렇게 했는지"가 보이게 쓴다.

## 패키지 구조 — 기능(도메인)별로 묶는다

```
com.holo.backend
 ├ HoloBackendApplication.java
 ├ domain/                    ← 기능별 폴더. 한 기능의 코드는 한 폴더에 모은다
 │  ├ post/
 │  │  ├ PostController.java  (HTTP 요청 받기)
 │  │  ├ PostService.java     (업무 로직)
 │  │  ├ PostRepository.java  (DB 접근)
 │  │  ├ PostCreateValidator.java (글쓰기 값 검사)
 │  │  ├ Post.java            (Entity — 모든 글 공통)
 │  │  ├ PostRecruitment.java (Entity — 모집글 전용, 글과 1:1)
 │  │  └ dto/                 (요청·응답 클래스)
 │  ├ participation/          PostParticipant, PostParticipantRepository
 │  ├ board/                  Board(메뉴), Category(하위 메뉴), PriceMode·PeopleMode(글쓰기 방식), BoardController, BoardService, CategoryRepository, dto/
 │  ├ region/                 Region(동네)
 │  └ user/                   User, UserRepository
 └ global/                    ← 여러 기능이 같이 쓰는 것
    ├ exception/              ErrorCode, BusinessException, ErrorResponse, GlobalExceptionHandler
    ├ config/                 (설정: CORS, Security 등 — 필요할 때 추가)
    └ common/                 (공통 클래스 — 필요할 때 추가)
```

새 기능(예: 댓글)은 `domain/comment/` 폴더를 만들고 같은 모양으로 채운다.

## 계층별 역할

| 계층 | 하는 일 | 하지 않는 일 |
|---|---|---|
| Controller | 요청을 받아 Service를 부르고 결과를 그대로 반환 | 업무 로직, Repository 직접 호출, try-catch |
| Service | 업무 로직, 트랜잭션, 규칙 검사, DTO 변환 | HTTP 관련 처리 |
| Repository | DB 조회·저장 | 업무 로직 |

- Service 클래스에는 `@Transactional(readOnly = true)`를 붙이고, 저장·수정 메서드에만 `@Transactional`을 따로 붙인다.
- Entity를 그대로 응답하지 않는다. 항상 `XxxResponse` DTO로 바꿔서 내보낸다.

## 이름 규칙

| 대상 | 규칙 | 예 |
|---|---|---|
| Controller / Service / Repository | `Xxx` + 역할 | `PostController`, `PostService`, `PostRepository` |
| Entity | 테이블 이름의 단수형 (PascalCase) | `posts` → `Post`, `post_participants` → `PostParticipant` |
| 요청 DTO | `Xxx` + 동작 + `Request` | `PostCreateRequest`, `PostUpdateRequest` |
| 응답 DTO | `Xxx` + `Response` | `PostResponse` |
| DTO 형태 | Java `record` 사용 | |

### 메서드 이름

| 계층 | 조회 | 생성 | 수정 | 삭제 |
|---|---|---|---|---|
| Repository (Spring Data 규칙) | `findXxx` | `save` | `save` | `delete` |
| Service · Controller | `getXxx`, `getXxxList` | `createXxx` | `updateXxx` | `deleteXxx` |

- 조회에 `select`는 쓰지 않는다. (Spring Data JPA가 인식하지 못함)
- 목록은 `getXxxList`, 하나는 `getXxx`.
- 프론트 API 함수 이름도 같은 규칙을 쓴다 → 백엔드와 프론트에서 같은 이름으로 짝을 찾을 수 있다.

## API 규칙

- 주소는 `/api/` + 복수형 명사: `GET /api/posts`, `GET /api/posts/{id}`, `POST /api/posts`
- 목록은 20개씩 보낸다. 응답의 `nextCursor`를 다음 요청의 `cursor`로 보내면 이어서 받고, `null`이면 마지막이다.
  조건: `GET /api/posts?board=SHARE&category=FOOD_SPLIT&openOnly=true&keyword=수박&cursor=57` (모두 선택)
- 메뉴: `GET /api/boards` (전체 메뉴), `GET /api/boards/summary` (하위 메뉴별 글 개수와 대표 글)
- 에러는 `BusinessException(ErrorCode.XXX)`를 던진다. 응답 모양은 `GlobalExceptionHandler`가 통일한다.
  ```json
  { "status": 404, "code": "POST_NOT_FOUND", "message": "게시물을 찾을 수 없습니다." }
  ```
- 새 에러 종류는 `ErrorCode`에 한 줄 추가한다.
- 입력값이 틀렸으면 **어느 칸(`field`)인지도** 보낸다. `field`는 요청의 값 이름과 같게 쓴다. 화면이 그 칸 아래에 `message`를 보여준다.
  ```json
  { "status": 400, "code": "INVALID_INPUT", "message": "나를 포함해 2명 이상이어야 해요", "field": "capacity" }
  ```
- 잘못된 값을 조용히 고쳐서 저장하지 않고 거절한다. 화면에서 검사하더라도 서버에서 꼭 다시 검사한다.
- 금액·날짜는 숫자와 시각 그대로 보낸다. "5,000원" 같은 문구는 화면이 만든다.

### 글쓰기 (`POST /api/posts`)

- 하위 메뉴마다 받는 값이 다르다. `categories.price_mode`, `people_mode`가 정하고 `PostCreateValidator`가 검사한다.
- 메뉴 이름이나 코드로 `if`를 나누지 않는다. 하위 메뉴를 추가할 때는 V파일에서 두 값을 정하기만 하면 된다.
- 제한 숫자나 문구를 바꾸면 프론트 `features/post/model/writeForm.ts`도 같이 바꾼다.

## DB

- 테이블은 **Flyway**가 만든다. 서버가 켜질 때 아직 실행 안 된 V파일을 순서대로 실행하고, 기록을 `flyway_schema_history`에 남긴다.
  - `src/main/resources/db/migration/` — 테이블 변경 (`V1__init.sql`, `V2__...sql` …). 모든 환경에서 실행
  - `src/main/resources/db/dev/` — 개발용 테스트 데이터 (`V1_1__dev_sample_data.sql`). **내 PC에서만** 실행
- **한 번 실행된 V파일은 고치지 않는다.** 바꿀 게 있으면 다음 번호의 새 V파일을 만든다. (고치면 Flyway가 내용이 바뀐 걸 알아채고 서버가 켜지지 않는다)
- `spring.jpa.hibernate.ddl-auto=validate` — JPA는 테이블을 만들지 않고, Entity가 테이블과 맞는지만 검사한다. 테이블을 바꾸는 V파일과 Entity 수정은 같은 커밋에 넣는다.
- 새 PC에서 처음 실행할 때: 빈 `holo` 데이터베이스만 만들고(`CREATE DATABASE holo;`) 서버를 켜면 된다.
  `application-local.properties`에는 아래 두 줄을 둔다.
  ```properties
  spring.datasource.password=본인_비밀번호
  spring.flyway.locations=classpath:db/migration,classpath:db/dev
  ```

## Git

- 커밋 메시지: `[YYYY. MM. DD] -작업 구분- ㄴ 내용 ㄴ 내용`
  - 예: `[2026. 11. 30] -구조 정리- ㄴ 기능별 패키지로 이동 ㄴ PostService 분리`
- 브랜치 흐름: 작업 브랜치(선택) → `test` → GitHub PR → `main`
