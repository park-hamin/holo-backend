package com.holo.backend.domain.post;

import com.holo.backend.domain.board.Category;
import com.holo.backend.domain.participation.ParticipantStatus;
import com.holo.backend.domain.participation.PostParticipant;
import com.holo.backend.domain.region.Region;
import com.holo.backend.domain.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * posts 테이블과 매핑되는 Entity. (모든 글의 공통 정보)
 *
 * 정원·금액·장소처럼 모집글에만 있는 정보는 PostRecruitment에 있다.
 */
@Entity
@Table(name = "posts")
@Getter
@Setter
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 작성자: posts.author_id → users.id (여러 게시물이 한 명의 작성자를 가리킴)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    // 하위 메뉴: posts.category_id → categories.id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    // 글을 쓴 동네: posts.region_id → regions.id (글쓴이가 이사해도 글의 동네는 그대로)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;

    private String title;

    private String content;

    private String icon; // 대표 도트 아이콘 코드. null = 하위 메뉴의 기본 아이콘

    @Column(name = "view_count")
    private Integer viewCount = 0;

    @Column(name = "created_at")
    private OffsetDateTime createdAt;

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt; // null = 살아 있는 글

    // 모집 정보 (모집글에만 있고, 일반글이면 null)
    // cascade = ALL: 글을 저장하면 모집 정보도 함께 저장된다.
    @OneToOne(mappedBy = "post", cascade = CascadeType.ALL)
    private PostRecruitment recruitment;

    // 이 게시물의 참여 기록들. 취소·거절된 기록도 들어 있으므로 인원은 countJoined()로 센다.
    @OneToMany(mappedBy = "post")
    private List<PostParticipant> participants = new ArrayList<>();

    /** 글과 모집 정보를 서로 연결한다. (양쪽을 모두 채워야 JPA가 post_id를 알 수 있다) */
    public void attachRecruitment(PostRecruitment recruitment) {
        this.recruitment = recruitment;
        recruitment.setPost(this);
    }

    /** 참여가 확정된 인원 수 (글쓴이 포함) */
    public long countJoined() {
        return participants.stream()
                .filter(p -> p.getStatus() == ParticipantStatus.JOINED)
                .count();
    }
}
