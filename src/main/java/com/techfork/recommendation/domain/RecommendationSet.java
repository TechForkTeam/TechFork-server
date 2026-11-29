package com.techfork.recommendation.domain;

import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 특정 사용자의 현재 추천 게시글 목록 전체를 나타내는 도메인 모델이다.
 *
 * <p>저장 단위는 기존 {@link RecommendedPost} 테이블을 유지하고, 이 모델은 목록 단위의 불변식만 책임진다.
 * 공개 계약에는 User/Post JPA 엔티티를 노출하지 않고 {@code userId}/{@code postId}로만 표현한다.
 *
 * <p>불변식은 다음과 같다.
 * <ul>
 *     <li>같은 post는 한 번만 포함된다.</li>
 *     <li>rank는 1부터 N까지 연속된다.</li>
 *     <li>목록 크기는 상한({@code maxSize})을 넘지 않는다.</li>
 * </ul>
 */
@Getter
public final class RecommendationSet {

    private final Long userId;

    /** rank 오름차순으로 정렬된 변경 불가능한 목록이다. */
    private final List<Item> items;

    private RecommendationSet(Long userId, List<Item> items) {
        this.userId = userId;
        this.items = items;
    }

    /**
     * 불변식을 검증하고 rank 오름차순으로 정렬된 추천 목록을 생성한다.
     *
     * @throws IllegalArgumentException 불변식을 위반한 경우
     */
    public static RecommendationSet of(Long userId, List<Item> items, int maxSize) {
        validateArguments(userId, items, maxSize);
        validateMaxSize(items, maxSize);

        List<Item> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparingInt(Item::rank));

        validateUniquePosts(sorted);
        validateContiguousRanks(sorted);

        return new RecommendationSet(userId, List.copyOf(sorted));
    }

    private static void validateArguments(Long userId, List<Item> items, int maxSize) {
        if (userId == null) {
            throw new IllegalArgumentException("userId는 필수입니다.");
        }
        if (items == null) {
            throw new IllegalArgumentException("추천 항목 목록은 필수입니다.");
        }
        if (maxSize < 1) {
            throw new IllegalArgumentException("추천 목록 크기 상한은 1 이상이어야 합니다. maxSize=" + maxSize);
        }
    }

    private static void validateMaxSize(List<Item> items, int maxSize) {
        if (items.size() > maxSize) {
            throw new IllegalArgumentException(
                    "추천 목록 크기가 상한을 초과했습니다. size=" + items.size() + ", maxSize=" + maxSize);
        }
    }

    private static void validateUniquePosts(List<Item> sorted) {
        Set<Long> postIds = new HashSet<>();
        for (Item item : sorted) {
            if (!postIds.add(item.postId())) {
                throw new IllegalArgumentException("추천 목록에 중복된 게시글이 있습니다. postId=" + item.postId());
            }
        }
    }

    private static void validateContiguousRanks(List<Item> sorted) {
        for (int i = 0; i < sorted.size(); i++) {
            int expected = i + 1;
            if (sorted.get(i).rank() != expected) {
                throw new IllegalArgumentException(
                        "추천 rank는 1부터 연속되어야 합니다. expected=" + expected + ", actual=" + sorted.get(i).rank());
            }
        }
    }

    public int size() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public record Item(Long postId, Double similarityScore, Double mmrScore, int rank) {

        public Item {
            if (postId == null) {
                throw new IllegalArgumentException("postId는 필수입니다.");
            }
            if (similarityScore == null || mmrScore == null) {
                throw new IllegalArgumentException("추천 점수는 필수입니다. postId=" + postId);
            }
        }
    }
}
