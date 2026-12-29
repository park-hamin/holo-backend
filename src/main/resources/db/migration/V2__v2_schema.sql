-- =====================================================================
-- V2: 메뉴·동네·모집 정보를 나눈 v2 구조
-- =====================================================================
-- Flyway가 서버 시작 때 자동으로 실행한다. 직접 실행하지 않는다.
-- ⚠️ 한 번 실행된 V파일은 절대 고치지 않는다. 바꿀 게 있으면 새 V파일(V3…)을 만든다.
-- 설계 문서: holo-community/docs/db-schema.md
--
-- [1부] 새 테이블 만들기      ← 기존 데이터는 건드리지 않는다
-- [2부] 기존 글을 새 구조로 옮기고, 필요 없어진 옛 컬럼 지우기
-- =====================================================================


-- =====================================================================
-- [1부] 새 테이블
-- =====================================================================
-- 만드는 순서가 중요하다. REFERENCES로 가리키는 테이블이 먼저 있어야 한다.
--   boards → categories,  posts(V1에 있음) → post_recruitments, comments …

-- ① 동네
CREATE TABLE regions (
  id         BIGSERIAL PRIMARY KEY,
  code       TEXT UNIQUE,                        -- 행정동 코드 (공식 데이터 넣을 때 채움)
  sido       TEXT NOT NULL,                      -- 서울특별시
  sigungu    TEXT NOT NULL,                      -- 마포구
  name       TEXT NOT NULL,                      -- 연남동 (화면에 보이는 이름)
  lat        DOUBLE PRECISION,                   -- 동네 중심 좌표 (날씨, 해 뜨는 시각용)
  lng        DOUBLE PRECISION,
  is_active  BOOLEAN NOT NULL DEFAULT TRUE,      -- 서비스 지역 여부
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (sido, sigungu, name)                   -- 신사동처럼 이름이 같은 동이 있어 셋을 묶어 구분
);

-- ② 메뉴 (도트 동네의 건물)
CREATE TABLE boards (
  id         BIGSERIAL PRIMARY KEY,
  code       TEXT UNIQUE NOT NULL,               -- 프로그램이 쓰는 이름 (SHARE)
  name       TEXT NOT NULL,                      -- 화면에 보이는 이름 (같이 나눠요)
  icon       TEXT,                               -- 메뉴 목록 아이콘 (lucide)
  sort_order INTEGER NOT NULL,                   -- 순서 (작을수록 앞)
  is_active  BOOLEAN NOT NULL DEFAULT TRUE,      -- FALSE면 화면에서 숨김
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ③ 하위 메뉴 (도트 동네의 창문)
CREATE TABLE categories (
  id         BIGSERIAL PRIMARY KEY,
  board_id   BIGINT NOT NULL REFERENCES boards(id),                       -- 어느 메뉴에 속하는지
  code       TEXT UNIQUE NOT NULL,
  name       TEXT NOT NULL,
  icon       TEXT,
  post_type  TEXT NOT NULL CHECK (post_type IN ('RECRUIT', 'GENERAL')),   -- 모집글 / 일반글
  sort_order INTEGER NOT NULL,
  is_active  BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ④ 모집글 전용 정보 (글 하나에 최대 한 줄)
--    post_id가 PK이면서 FK → 같은 글에 모집 정보가 두 번 들어갈 수 없다.
CREATE TABLE post_recruitments (
  post_id          BIGINT PRIMARY KEY REFERENCES posts(id) ON DELETE CASCADE,
  capacity         INTEGER NOT NULL CHECK (capacity >= 2),                -- 정원 (작성자 포함)
  min_people       INTEGER NOT NULL DEFAULT 2,                            -- 최소 인원 (작성자 포함)
  join_type        TEXT NOT NULL DEFAULT 'FIRST_COME'                     -- 선착순 / 승인제
                   CHECK (join_type IN ('FIRST_COME', 'APPROVAL')),
  status           TEXT NOT NULL DEFAULT 'OPEN'                           -- 모집중 / 모집 끝
                   CHECK (status IN ('OPEN', 'CLOSED')),
  close_reason     TEXT                                                   -- 끝난 이유
                   CHECK (close_reason IN ('FULL', 'MANUAL', 'TIME', 'NOT_ENOUGH', 'CANCELLED')),
  price            INTEGER CHECK (price >= 0),                            -- 금액(원). NULL = 금액 없음
  price_type       TEXT NOT NULL DEFAULT 'PER_PERSON'                     -- 1인 고정 / 전체 나누기
                   CHECK (price_type IN ('PER_PERSON', 'TOTAL')),
  adult_only       BOOLEAN NOT NULL DEFAULT FALSE,                        -- 19세 이상만
  same_gender_only BOOLEAN NOT NULL DEFAULT FALSE,                        -- 글쓴이와 같은 성별만
  location         TEXT,                                                  -- 만날 장소
  lat              DOUBLE PRECISION,
  lng              DOUBLE PRECISION,
  meet_at          TIMESTAMPTZ,                                           -- 만날 시간
  CHECK (min_people BETWEEN 2 AND capacity),                              -- 최소 인원은 정원을 넘을 수 없다
  CHECK ((status = 'OPEN') = (close_reason IS NULL))                      -- 끝난 글에만 이유가 있다
);

-- ⑤ 글 사진 (테이블만 먼저. 올리는 기능은 나중에)
CREATE TABLE post_images (
  id            BIGSERIAL PRIMARY KEY,
  post_id       BIGINT NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
  url           TEXT NOT NULL,
  original_name TEXT,
  file_size     BIGINT,
  sort_order    INTEGER NOT NULL,                -- 0번 = 대표 사진
  created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (post_id, sort_order)
);

-- ⑥ 댓글 (테이블만 먼저. 기능은 F6)
CREATE TABLE comments (
  id         BIGSERIAL PRIMARY KEY,
  post_id    BIGINT NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
  author_id  BIGINT NOT NULL REFERENCES users(id),
  parent_id  BIGINT REFERENCES comments(id),     -- 대댓글이면 원래 댓글. NULL = 일반 댓글
  content    TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  deleted_at TIMESTAMPTZ                         -- NULL = 살아 있는 댓글
);
CREATE INDEX idx_comments_post ON comments (post_id, created_at);

-- ⑦ 좋아요 (테이블만 먼저. 기능은 F6)
CREATE TABLE post_likes (
  post_id    BIGINT NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
  user_id    BIGINT NOT NULL REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (post_id, user_id)                 -- 한 사람이 한 글에 한 번만
);


-- ---------------------------------------------------------------------
-- 기초 데이터 (실제 서버에도 꼭 있어야 하는 값이라 db/dev가 아니라 여기에 둔다)
-- ---------------------------------------------------------------------

-- 동네: 지금 쓰는 동네 한 줄만. 전국 목록은 동네 인증(2단계) 때 넣는다.
-- 좌표는 동네 중심의 대략적인 값
INSERT INTO regions (sido, sigungu, name, lat, lng) VALUES
  ('서울특별시', '마포구', '연남동', 37.5625, 126.9215);

-- 메뉴 7개
INSERT INTO boards (code, name, icon, sort_order) VALUES
  ('SHARE', '같이 나눠요', 'ShoppingBag',     1),
  ('EAT',   '같이 먹어요', 'UtensilsCrossed', 2),
  ('PLAY',  '같이 즐겨요', 'PersonStanding',  3),
  ('HELP',  '도와줘요',    'HandHelping',     4),
  ('PET',   '반려생활',    'PawPrint',        5),
  ('TALK',  '혼잣말',      'MessageCircle',   6),
  ('TIP',   '자취 꿀팁',   'Lightbulb',       7);

-- 하위 메뉴 28개
-- board_id 숫자를 직접 쓰지 않고, 메뉴 코드(SHARE)로 찾아서 연결한다.
INSERT INTO categories (board_id, code, name, icon, post_type, sort_order)
SELECT b.id, c.code, c.name, c.icon, c.post_type, c.sort_order
FROM (VALUES
  ('SHARE', 'FOOD_SPLIT',   '식재료 소분',   'Salad',         'RECRUIT', 1),
  ('SHARE', 'GOODS_SPLIT',  '생필품 소분',   'Package',       'RECRUIT', 2),
  ('SHARE', 'GROUP_BUY',    '공동구매',      'ShoppingBag',   'RECRUIT', 3),
  ('SHARE', 'FREE_GIVE',    '무료 나눔',     'Gift',          'RECRUIT', 4),
  ('EAT',   'DELIVERY',     '배달 메이트',   'Bike',          'RECRUIT', 1),
  ('EAT',   'RESTAURANT',   '맛집 메이트',   'Utensils',      'RECRUIT', 2),
  ('EAT',   'HOME_COOK',    '집밥 메이트',   'CookingPot',    'RECRUIT', 3),
  ('EAT',   'DRINK',        '한잔 메이트',   'Coffee',        'RECRUIT', 4),
  ('PLAY',  'RUNNING',      '러닝 메이트',   'Footprints',    'RECRUIT', 1),
  ('PLAY',  'GYM',          '헬스 메이트',   'Dumbbell',      'RECRUIT', 2),
  ('PLAY',  'OUTDOOR',      '등산·자전거',   'Mountain',      'RECRUIT', 3),
  ('PLAY',  'HOBBY',        '취미 메이트',   'Palette',       'RECRUIT', 4),
  ('HELP',  'QUICK_HELP',   '잠깐 도와줘요', 'Hand',          'RECRUIT', 1),
  ('HELP',  'LEND',         '빌려줘요',      'Repeat',        'RECRUIT', 2),
  ('HELP',  'REPAIR',       '수리·조립',     'Wrench',        'RECRUIT', 3),
  ('HELP',  'PARCEL',       '대신 받아줘요', 'PackageCheck',  'RECRUIT', 4),
  ('PET',   'PET_WALK',     '산책 메이트',   'PawPrint',      'RECRUIT', 1),
  ('PET',   'PET_CARE',     '돌봄 부탁',     'House',         'RECRUIT', 2),
  ('PET',   'PET_GOODS',    '용품 나눔',     'Bone',          'RECRUIT', 3),
  ('PET',   'PET_BRAG',     '우리 애 자랑',  'Camera',        'GENERAL', 4),
  ('PET',   'PET_INFO',     '동물병원·정보', 'Stethoscope',   'GENERAL', 5),
  ('TALK',  'CHAT',         '그냥 수다',     'MessageCircle', 'GENERAL', 1),
  ('TALK',  'QUESTION',     '물어봐요',      'CircleHelp',    'GENERAL', 2),
  ('TALK',  'CONFIDE',      '털어놔요',      'Heart',         'GENERAL', 3),
  ('TIP',   'COOKING',      '요리',          'ChefHat',       'GENERAL', 1),
  ('TIP',   'HOUSEKEEPING', '살림·청소',     'Sparkles',      'GENERAL', 2),
  ('TIP',   'SAVING',       '절약',          'PiggyBank',     'GENERAL', 3),
  ('TIP',   'INTERIOR',     '인테리어',      'Sofa',          'GENERAL', 4)
) AS c(board_code, code, name, icon, post_type, sort_order)
JOIN boards b ON b.code = c.board_code;


-- =====================================================================
-- [2부] 기존 글을 새 구조로 옮기기
-- =====================================================================
-- 항상 같은 순서로 한다:  새 칸 만들기 → 값 옮기기 → 옛 칸 지우기
-- 옛 칸을 먼저 지우면 옮길 값이 사라진다.
--
-- 중간에 하나라도 실패하면 V2 전체가 취소되고 원래대로 돌아간다.
-- (PostgreSQL은 테이블 변경도 되돌릴 수 있고, Flyway가 V파일 하나를 한 묶음으로 실행한다)


-- ① 사용자 ------------------------------------------------------------
ALTER TABLE users
  ADD COLUMN region_id  BIGINT REFERENCES regions(id),
  ADD COLUMN role       TEXT NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
  ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

-- 동네 글자("연남동") → regions의 id. 등록 안 된 동네("강남")는 NULL로 남는다.
UPDATE users u
SET region_id = r.id
FROM regions r
WHERE r.name = u.region;

-- 수정한 적이 없으므로 수정일 = 가입일
UPDATE users SET updated_at = created_at;

ALTER TABLE users
  DROP COLUMN region,
  DROP COLUMN trust_temperature;                 -- 신뢰 표시는 "켠 불"(만남 완료 수)로 바꾼다


-- ② 참여 기록 ----------------------------------------------------------
-- 이미 있는 기록은 모두 참여가 확정된 것이므로 기본값 JOINED가 들어간다.
ALTER TABLE post_participants
  ADD COLUMN status       TEXT NOT NULL DEFAULT 'JOINED'
             CHECK (status IN ('PENDING', 'JOINED', 'REJECTED', 'EXPIRED', 'CANCELLED', 'REMOVED')),
  ADD COLUMN message      TEXT,                              -- 신청 한 줄 인사
  ADD COLUMN min_people   INTEGER CHECK (min_people >= 2),   -- 몇 명 이상이면 함께할지
  ADD COLUMN decided_at   TIMESTAMPTZ,                       -- 승인·거절·내보내기·만료 시각
  ADD COLUMN cancelled_at TIMESTAMPTZ;

-- 정원에는 글쓴이도 포함된다. 글쓴이가 빠져 있는 글에는 글쓴이를 넣는다.
INSERT INTO post_participants (post_id, user_id, joined_at)
SELECT p.id, p.author_id, p.created_at
FROM posts p
WHERE NOT EXISTS (
  SELECT 1 FROM post_participants pp
  WHERE pp.post_id = p.id AND pp.user_id = p.author_id
);


-- ③ 글: 새 칸 만들기 ----------------------------------------------------
-- category_id는 아직 값이 없으므로 일단 NULL을 허용하고, 다 채운 뒤에 막는다.
ALTER TABLE posts
  ADD COLUMN category_id BIGINT REFERENCES categories(id),
  ADD COLUMN icon        TEXT,                               -- 대표 도트 아이콘 (NULL = 하위 메뉴 기본)
  ADD COLUMN region_id   BIGINT REFERENCES regions(id),
  ADD COLUMN view_count  INTEGER NOT NULL DEFAULT 0,
  ADD COLUMN updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  ADD COLUMN deleted_at  TIMESTAMPTZ;


-- ④ 글: 값 옮기기 ------------------------------------------------------
-- 카테고리 글자("식재료 소분") → categories의 id
UPDATE posts p
SET category_id = c.id
FROM categories c
WHERE c.name = p.category;

-- 글의 동네 = 글쓴이의 동네
UPDATE posts p
SET region_id = u.region_id
FROM users u
WHERE u.id = p.author_id;

UPDATE posts SET updated_at = created_at;

-- 모집 정보 → post_recruitments
-- 지금까지의 글은 네 가지 카테고리 모두 모집글이므로 전부 옮긴다.
INSERT INTO post_recruitments
  (post_id, capacity, status, close_reason, price, location, lat, lng)
SELECT
  p.id,
  n.capacity,
  -- 마감임박은 저장하지 않고 화면에서 계산하므로 모집중과 같이 OPEN.
  -- 단, 자리가 이미 다 찬 글은 마감(FULL)으로 옮긴다.
  CASE WHEN p.status = '모집 완료' OR n.joined >= n.capacity THEN 'CLOSED' ELSE 'OPEN' END,
  CASE WHEN p.status = '모집 완료'   THEN 'MANUAL'
       WHEN n.joined >= n.capacity THEN 'FULL' END,
  -- 금액: "5,000원", "5000" 처럼 확실한 것만 숫자로 바꾼다 (9자리까지)
  CASE
    WHEN TRIM(p.price) = '무료' THEN 0
    WHEN p.price ~ '^\s*[0-9][0-9,]*\s*원?\s*$'
     AND LENGTH(REGEXP_REPLACE(p.price, '[^0-9]', '', 'g')) <= 9
      THEN REGEXP_REPLACE(p.price, '[^0-9]', '', 'g')::INTEGER
  END,
  p.location, p.lat, p.lng
FROM posts p
-- 글마다 참여 인원과 정원을 먼저 계산해 둔다 (위에서 여러 번 쓰기 때문)
-- 정원: 비어 있으면 2명. 이미 참여한 사람이 더 많으면 그 수에 맞춘다.
CROSS JOIN LATERAL (
  SELECT COUNT(*) AS joined,
         GREATEST(COALESCE(p.capacity, 2), 2, COUNT(*)) AS capacity
  FROM post_participants pp
  WHERE pp.post_id = p.id
) n;

-- 숫자로 못 바꾼 금액("1만원", "반반")은 버리지 않고 본문 끝에 남긴다.
UPDATE posts p
SET content = CONCAT_WS(E'\n\n', p.content, '(금액: ' || TRIM(p.price) || ')')
FROM post_recruitments r
WHERE r.post_id = p.id
  AND r.price IS NULL
  AND TRIM(p.price) <> '';


-- ⑤ 글: 옛 칸 지우기 ----------------------------------------------------
-- 카테고리를 못 찾은 글이 하나라도 있으면 여기서 실패하고 전체가 취소된다. (안전장치)
ALTER TABLE posts ALTER COLUMN category_id SET NOT NULL;

ALTER TABLE posts
  DROP COLUMN category,
  DROP COLUMN status,
  DROP COLUMN price,
  DROP COLUMN capacity,
  DROP COLUMN location,
  DROP COLUMN lat,
  DROP COLUMN lng;


-- ⑥ 사용자를 지워도 글과 참여 기록이 함께 사라지지 않게 ----------------------
-- V1에서는 ON DELETE CASCADE라, 사용자 한 명을 지우면 그 사람의 글이 모두 지워졌다.
-- 이제는 글이 남아 있으면 사용자를 지울 수 없다. (탈퇴 처리는 로그인 단계에서 따로 만든다)
ALTER TABLE posts
  DROP CONSTRAINT posts_author_id_fkey,
  ADD  CONSTRAINT posts_author_id_fkey FOREIGN KEY (author_id) REFERENCES users(id);
ALTER TABLE post_participants
  DROP CONSTRAINT post_participants_user_id_fkey,
  ADD  CONSTRAINT post_participants_user_id_fkey FOREIGN KEY (user_id) REFERENCES users(id);


-- ⑦ 목록을 빨리 찾기 위한 색인 (삭제된 글은 뺀다) ----------------------------
CREATE INDEX idx_posts_category_created ON posts (category_id, created_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX idx_posts_region_created   ON posts (region_id,   created_at DESC) WHERE deleted_at IS NULL;
