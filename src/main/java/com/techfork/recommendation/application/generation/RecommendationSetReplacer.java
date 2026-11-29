package com.techfork.recommendation.application.generation;

import com.techfork.post.application.query.lookup.PostLookupService;
import com.techfork.post.domain.Post;
import com.techfork.recommendation.domain.RecommendationHistory;
import com.techfork.recommendation.domain.RecommendationSet;
import com.techfork.recommendation.domain.RecommendedPost;
import com.techfork.recommendation.infrastructure.RecommendationHistoryRepository;
import com.techfork.recommendation.infrastructure.RecommendedPostRepository;
import com.techfork.useraccount.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 사용자의 현재 추천 목록을 새 {@link RecommendationSet}으로 교체한다.
 *
 * <p>교체 순서는 다음과 같다.
 * <ol>
 *     <li>기존 추천 조회</li>
 *     <li>{@link RecommendationHistory}로 변환해 저장</li>
 *     <li>기존 추천 삭제</li>
 *     <li>새 {@link RecommendedPost} 생성 및 저장</li>
 * </ol>
 *
 * <p><b>임시 계약:</b> 현재 {@link RecommendedPost}가 {@link User}/{@link Post} JPA 연관관계를 유지하기 때문에,
 * 영속화 과정에서만 엔티티 참조({@code User}, {@code postLookupService.getPostReference})를 사용한다.
 * 이 의존은 이 클래스 안에 가두며, {@link RecommendationSet}의 공개 계약에는 전파하지 않는다.
 * ID/projection 기반 계약으로의 전환은 후속 작업(#453)에서 다룬다.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class RecommendationSetReplacer {

    private final RecommendedPostRepository recommendedPostRepository;
    private final RecommendationHistoryRepository recommendationHistoryRepository;
    private final PostLookupService postLookupService;

    /**
     * 사용자의 현재 추천 목록을 {@code set}으로 교체한다.
     *
     * <p>빈 {@code set}을 넘기면 기존 추천을 이력으로 옮기고 삭제한 뒤 새 추천은 저장하지 않는다.
     * 즉 현재 추천 목록이 비게 되므로, 기존 추천을 유지하려면 호출하는 쪽에서 교체를 건너뛰어야 한다.
     * ({@code LlmRecommendationService}는 후보가 없으면 교체를 호출하지 않고 기존 추천을 유지한다.)
     *
     * @return 새로 저장한 추천 개수
     * @throws IllegalArgumentException {@code set}의 사용자가 {@code user}와 다른 경우
     */
    public int replace(User user, RecommendationSet set) {
        if (!set.getUserId().equals(user.getId())) {
            throw new IllegalArgumentException(
                    "추천 목록의 사용자와 교체 대상 사용자가 다릅니다. set.userId=" + set.getUserId()
                            + ", user.id=" + user.getId());
        }

        archiveCurrentRecommendations(user);
        return saveNewRecommendations(user, set);
    }

    private void archiveCurrentRecommendations(User user) {
        List<RecommendedPost> oldRecommendations = recommendedPostRepository.findByUserOrderByRankAsc(user);
        if (oldRecommendations.isEmpty()) {
            return;
        }

        List<RecommendationHistory> histories = oldRecommendations.stream()
                .map(RecommendationHistory::fromRecommendedPost)
                .toList();
        recommendationHistoryRepository.saveAll(histories);
        recommendedPostRepository.deleteByUser(user);
    }

    private int saveNewRecommendations(User user, RecommendationSet set) {
        List<RecommendedPost> recommendations = set.getItems().stream()
                .map(item -> RecommendedPost.create(
                        user,
                        postLookupService.getPostReference(item.postId()),
                        item.similarityScore(),
                        item.mmrScore(),
                        item.rank()))
                .toList();

        recommendedPostRepository.saveAll(recommendations);
        return recommendations.size();
    }
}
