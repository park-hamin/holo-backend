package com.holo.backend.domain.post;

import java.util.regex.Pattern;

/**
 * PriceText - 금액을 화면 글자("5,000원")와 DB 숫자(5000) 사이에서 바꿔준다.
 *
 * 지금 글쓰기 화면은 금액을 자유롭게 쓰는 칸이라 "1만원" 같은 값도 들어온다.
 * F4에서 숫자 입력칸으로 바꾸면 parse()는 없앤다.
 */
final class PriceText {

    // "5,000원", "5000", " 5000 원 " 처럼 확실한 모양만 (V2 SQL과 같은 규칙)
    private static final Pattern NUMBER = Pattern.compile("[0-9][0-9,]*\\s*원?");

    private PriceText() {
    }

    /** "5,000원" → 5000, "무료" → 0. 숫자로 바꿀 수 없으면 null */
    static Integer parse(String text) {
        if (text == null) return null;
        String value = text.trim();
        if (value.equals("무료")) return 0;
        if (!NUMBER.matcher(value).matches()) return null;

        String digits = value.replaceAll("[^0-9]", "");
        return digits.length() <= 9 ? Integer.valueOf(digits) : null; // 9자리가 넘으면 INTEGER에 안 들어갈 수 있다
    }
}
