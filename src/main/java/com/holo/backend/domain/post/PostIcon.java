package com.holo.backend.domain.post;

import java.util.Arrays;

/**
 * 글에 붙일 수 있는 대표 도트 아이콘의 코드.
 *
 * 그림은 프론트의 client/src/lib/pixelIcons.ts 에 있다.
 * 아이콘을 추가하거나 빼면 두 곳을 함께 고친다. (한쪽만 고치면 글쓰기가 거절되거나 기본 아이콘으로 보인다)
 */
public enum PostIcon {
    WATERMELON, TISSUE, BASKET, GIFT,        // 같이 나눠요
    CHICKEN, BOWL, POT, COFFEE,              // 같이 먹어요
    SNEAKER, DUMBBELL, MOUNTAIN, PALETTE,    // 같이 즐겨요
    HAND, DRILL, WRENCH, PARCEL,             // 도와줘요
    LEASH, PET_BOWL, BONE, PAW, STETHOSCOPE, // 반려생활
    BUBBLE, QUESTION, HEART,                 // 혼잣말
    PAN, BROOM, PIGGY, SOFA;                 // 자취 꿀팁

    /** 목록에 있는 코드인지 확인한다 */
    static boolean exists(String code) {
        return Arrays.stream(values()).anyMatch(icon -> icon.name().equals(code));
    }
}
