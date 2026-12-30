-- =====================================================================
-- V3: 메뉴마다 다른 글쓰기 폼
--
--   1) post_recruitments.original_price  원가(전체 금액)
--   2) categories.price_mode             글쓰기에서 금액을 어떻게 받을지
--   3) categories.people_mode            글쓰기에서 인원을 어떻게 받을지
--
-- 2, 3을 DB에 두는 이유: 하위 메뉴를 추가할 때 화면 코드를 고치지 않고
-- DB에 한 줄만 넣으면 폼 모양까지 정해지게 하려고.
-- =====================================================================


-- ---------------------------------------------------------------------
-- 1) 원가
--    방식              price_type    price       original_price
--    공평하게 나눠요    TOTAL         전체 금액    NULL (price와 같으므로)
--    제가 더 낼게요     PER_PERSON    1인 금액     전체 금액
--    무료로 나눠요      PER_PERSON    0           전체 금액 (선택)
-- ---------------------------------------------------------------------
ALTER TABLE post_recruitments
  ADD COLUMN original_price INTEGER,
  ADD CONSTRAINT ck_recruit_original_price CHECK (
    original_price IS NULL
    OR (price_type = 'PER_PERSON' AND price IS NOT NULL AND price <= original_price)  -- 1인 금액이 원가보다 클 수 없다
  );


-- ---------------------------------------------------------------------
-- 2) 하위 메뉴별 글쓰기 방식
--    먼저 빈 칸으로 추가 → 값을 채움 → NOT NULL로 잠근다.
--    DEFAULT를 두지 않아서, 나중에 하위 메뉴를 추가할 때 방식을 꼭 정하게 된다.
-- ---------------------------------------------------------------------
ALTER TABLE categories
  ADD COLUMN price_mode  TEXT CHECK (price_mode  IN ('SPLIT', 'OPTIONAL', 'FREE', 'NONE')),
  ADD COLUMN people_mode TEXT CHECK (people_mode IN ('INPUT', 'HELPER', 'NONE'));

-- 금액: SPLIT 원가를 꼭 적고 나눔 / OPTIONAL 적어도 되고 안 적어도 됨 / FREE 항상 무료 / NONE 금액 없음
UPDATE categories SET price_mode = CASE
  WHEN code IN ('FOOD_SPLIT', 'GOODS_SPLIT', 'GROUP_BUY') THEN 'SPLIT'
  WHEN code IN ('DELIVERY', 'HOME_COOK', 'HOBBY')         THEN 'OPTIONAL'
  WHEN code IN ('FREE_GIVE', 'PET_GOODS')                 THEN 'FREE'
  ELSE 'NONE'
END;

-- 인원: INPUT 직접 입력 / HELPER 도와줄 1명 (정원 2명으로 고정) / NONE 모집이 아님
UPDATE categories SET people_mode = CASE
  WHEN post_type = 'GENERAL'                                                THEN 'NONE'
  WHEN code IN ('QUICK_HELP', 'LEND', 'REPAIR', 'PARCEL', 'PET_CARE')       THEN 'HELPER'
  ELSE 'INPUT'
END;

ALTER TABLE categories
  ALTER COLUMN price_mode  SET NOT NULL,
  ALTER COLUMN people_mode SET NOT NULL,
  -- 일반글에는 금액도 인원도 없고, 모집글에는 인원이 꼭 있다
  ADD CONSTRAINT ck_category_form CHECK (
    (post_type = 'GENERAL' AND price_mode = 'NONE' AND people_mode = 'NONE')
    OR (post_type = 'RECRUIT' AND people_mode <> 'NONE')
  );
