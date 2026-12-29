package com.holo.backend.domain.participation;

import com.holo.backend.domain.post.Post;
import com.holo.backend.domain.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * post_participants 테이블과 매핑되는 Entity.
 * "누가(user) 어느 게시물(post)에 참여했는지" 한 건을 나타냄.
 * (테이블 이름 post_participants 와 맞추기 위해 Participation → PostParticipant 로 이름 변경)
 */
@Entity
@Table(name = "post_participants")
@Getter
@Setter
public class PostParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id")
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    private ParticipantStatus status = ParticipantStatus.JOINED;

    private String message; // 승인제에서 신청할 때 쓰는 한 줄 인사

    @Column(name = "min_people")
    private Integer minPeople; // "몇 명 이상이면 함께할지". null = 글의 최소 인원과 같음

    @Column(name = "joined_at")
    private OffsetDateTime joinedAt; // 신청(참여)한 시각

    @Column(name = "decided_at")
    private OffsetDateTime decidedAt; // 승인·거절·내보내기·만료된 시각

    @Column(name = "cancelled_at")
    private OffsetDateTime cancelledAt;
}
