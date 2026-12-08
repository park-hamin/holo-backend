-- =====================================================================
-- V1.1: 개발용 테스트 데이터 (내 PC에서만)
-- =====================================================================
-- 이 폴더(db/dev)는 application-local.properties 에서만 Flyway 위치로 추가한다.
--   spring.flyway.locations=classpath:db/migration,classpath:db/dev
-- → 실제 서버(맥)에는 가짜 사용자·글이 들어가지 않는다.
--
-- 번호를 V1_1 로 둔 이유: V1(테이블 생성) 바로 뒤, V2(구조 변경) 앞에 실행되게 하려고.
-- 그래서 V2부터는 "이미 데이터가 들어 있는 DB"를 바꾸는 연습이 된다.
--
-- 설계 메모: 작성자도 참여자로 취급 → 현재 인원 = post_participants 행 수
-- =====================================================================

-- ① 사용자 3명 (홍길동 = id 1 = 지금 글쓰기에서 쓰는 임시 작성자)
INSERT INTO users (kakao_id, nickname, region, is_verified) VALUES
  ('kakao_1', '홍길동', '연남동', TRUE),
  ('kakao_2', '김철수', '연남동', TRUE),
  ('kakao_3', '이영희', '강남',   FALSE);

-- ② 게시물 (author_id는 위 사용자를 kakao_id로 찾아서 연결)
INSERT INTO posts (author_id, title, category, status, price, capacity, location, content) VALUES
  ((SELECT id FROM users WHERE kakao_id = 'kakao_1'),
   '수박 한 통 사서 4등분 하실 분 구합니다!', '식재료 소분', '모집중', '5,000원', 4, '연남동',
   '혼자 살면 수박 한 통이 너무 크죠. 4등분해서 나눠요!'),
  ((SELECT id FROM users WHERE kakao_id = 'kakao_2'),
   '오늘 저녁 BHC 뿌링클 배달팁 반띵해요.', '배달 메이트', '마감임박', NULL, 2, '연남동 주민센터 앞',
   '오늘 저녁 7시쯤 뿌링클 같이 시키실 분!'),
  ((SELECT id FROM users WHERE kakao_id = 'kakao_3'),
   '코스트코 대용량 롤휴지 같이 사서 나누실 분', '생필품 소분', '모집 완료', NULL, 4, NULL,
   '30롤 대용량 화장지 4명이 나눠 써요. 마감됐어요!');

-- ③ 참여 기록
--   수박(정원4): 작성자 홍길동 + 김철수 → 2명 참여 → "2/4"
INSERT INTO post_participants (post_id, user_id) VALUES
  ((SELECT id FROM posts WHERE title LIKE '수박%'),
   (SELECT id FROM users WHERE kakao_id = 'kakao_1')),
  ((SELECT id FROM posts WHERE title LIKE '수박%'),
   (SELECT id FROM users WHERE kakao_id = 'kakao_2'));

--   롤휴지(정원4): 3명 참여 (테스트 사용자가 3명뿐이라)
INSERT INTO post_participants (post_id, user_id) VALUES
  ((SELECT id FROM posts WHERE title LIKE '코스트코%'),
   (SELECT id FROM users WHERE kakao_id = 'kakao_1')),
  ((SELECT id FROM posts WHERE title LIKE '코스트코%'),
   (SELECT id FROM users WHERE kakao_id = 'kakao_2')),
  ((SELECT id FROM posts WHERE title LIKE '코스트코%'),
   (SELECT id FROM users WHERE kakao_id = 'kakao_3'));
