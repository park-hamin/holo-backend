-- =====================================================================
-- V1: 초기 테이블 (v1 구조 — 사용자, 게시물, 참여)
-- =====================================================================
-- Flyway가 서버 시작 때 자동으로 실행한다. 직접 실행하지 않는다.
-- ⚠️ 한 번 실행된 V파일은 절대 고치지 않는다. 바꿀 게 있으면 새 V파일(V2, V3…)을 만든다.
--    (Flyway가 파일 내용을 기억하고 있어서, 고치면 서버가 켜지지 않는다)
-- 설계 문서: holo-community/docs/db-schema.md
-- =====================================================================

-- ① 사용자
CREATE TABLE users (
  id                BIGSERIAL PRIMARY KEY,
  kakao_id          TEXT UNIQUE NOT NULL,               -- 카카오 로그인 연동
  nickname          TEXT NOT NULL,
  region            TEXT,                               -- 동네 (예: 연남동)
  is_verified       BOOLEAN NOT NULL DEFAULT FALSE,     -- 동네 인증
  trust_temperature NUMERIC(3,1) NOT NULL DEFAULT 36.5, -- 홀로 온기
  created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ② 게시물
CREATE TABLE posts (
  id         BIGSERIAL PRIMARY KEY,
  author_id  BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  title      TEXT NOT NULL,
  category   TEXT NOT NULL,
  status     TEXT NOT NULL DEFAULT '모집중'
             CHECK (status IN ('모집중', '마감임박', '모집 완료')),
  price      TEXT,
  capacity   INTEGER,                                   -- 모집 정원
  location   TEXT,
  lat        DOUBLE PRECISION,                          -- 좌표 (지도용)
  lng        DOUBLE PRECISION,
  content    TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ③ 참여 (누가 어느 글에 참여했는지)
CREATE TABLE post_participants (
  id        BIGSERIAL PRIMARY KEY,
  post_id   BIGINT NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
  user_id   BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (post_id, user_id)                             -- 중복 참여 방지
);

-- 자주 조회하는 컬럼에 인덱스 (조회 성능 향상)
CREATE INDEX idx_posts_author      ON posts (author_id);
CREATE INDEX idx_participants_post ON post_participants (post_id);
CREATE INDEX idx_participants_user ON post_participants (user_id);
