package com.techfork.recommendation.application.generation;

import com.techfork.post.application.query.lookup.PostLookupService;
import com.techfork.post.domain.Post;
import com.techfork.recommendation.domain.RecommendationHistory;
import com.techfork.recommendation.domain.RecommendationSet;
import com.techfork.recommendation.domain.RecommendationSet.Item;
import com.techfork.recommendation.domain.RecommendedPost;
import com.techfork.recommendation.infrastructure.RecommendationHistoryRepository;
import com.techfork.recommendation.infrastructure.RecommendedPostRepository;
import com.techfork.useraccount.domain.User;
import com.techfork.useraccount.fixture.UserFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static com.techfork.recommendation.fixture.RecommendedPostFixture.recommendedPost;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("RecommendationSetReplacer 단위 테스트")
class RecommendationSetReplacerTest {

    private static final Long USER_ID = 1L;
    private static final int MAX_SIZE = 30;

    @Mock
    private RecommendedPostRepository recommendedPostRepository;

    @Mock
    private RecommendationHistoryRepository recommendationHistoryRepository;

    @Mock
    private PostLookupService postLookupService;

    private RecommendationSetReplacer replacer;
    private User user;

    @BeforeEach
    void setUp() {
        replacer = new RecommendationSetReplacer(
                recommendedPostRepository, recommendationHistoryRepository, postLookupService);
        user = UserFixture.socialUserWithId(USER_ID);
    }

    private RecommendationSet newSet() {
        return RecommendationSet.of(USER_ID, List.of(
                new Item(10L, 0.9, 0.8, 1),
                new Item(20L, 0.7, 0.6, 2)
        ), MAX_SIZE);
    }

    @Nested
    @DisplayName("replace")
    class Replace {

        @Test
        @DisplayName("기존 추천이 있으면 이력 저장, 기존 삭제, 신규 저장 순서로 수행한다")
        void archivesAndDeletesBeforeSavingNew() {
            Post oldPost = mock(Post.class);
            List<RecommendedPost> old = List.of(recommendedPost(user, oldPost, 1));
            when(recommendedPostRepository.findByUserOrderByRankAsc(user)).thenReturn(old);
            when(postLookupService.getPostReference(any())).thenReturn(mock(Post.class));

            int saved = replacer.replace(user, newSet());

            assertThat(saved).isEqualTo(2);
            InOrder order = inOrder(recommendationHistoryRepository, recommendedPostRepository);
            order.verify(recommendationHistoryRepository).saveAll(any());
            order.verify(recommendedPostRepository).deleteByUser(user);
            order.verify(recommendedPostRepository).saveAll(any());
        }

        @Test
        @DisplayName("기존 추천을 이력으로 변환해 저장한다")
        void convertsOldRecommendationsToHistory() {
            Post oldPost = mock(Post.class);
            List<RecommendedPost> old = List.of(recommendedPost(user, oldPost, 1));
            when(recommendedPostRepository.findByUserOrderByRankAsc(user)).thenReturn(old);
            when(postLookupService.getPostReference(any())).thenReturn(mock(Post.class));

            replacer.replace(user, newSet());

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<RecommendationHistory>> captor = ArgumentCaptor.forClass(List.class);
            verify(recommendationHistoryRepository).saveAll(captor.capture());
            assertThat(captor.getValue()).hasSize(1);
            assertThat(captor.getValue().get(0).getRankOrder()).isEqualTo(1);
        }

        @Test
        @DisplayName("기존 추천이 없으면 이력 저장과 삭제를 건너뛴다")
        void skipsArchiveWhenNoOldRecommendations() {
            when(recommendedPostRepository.findByUserOrderByRankAsc(user)).thenReturn(List.of());
            when(postLookupService.getPostReference(any())).thenReturn(mock(Post.class));

            int saved = replacer.replace(user, newSet());

            assertThat(saved).isEqualTo(2);
            verifyNoInteractions(recommendationHistoryRepository);
            verify(recommendedPostRepository, never()).deleteByUser(any());
            verify(recommendedPostRepository).saveAll(any());
        }

        @Test
        @DisplayName("신규 추천에 점수와 rank를 그대로 전달한다")
        void savesNewRecommendationsWithScoresAndRank() {
            when(recommendedPostRepository.findByUserOrderByRankAsc(user)).thenReturn(List.of());
            when(postLookupService.getPostReference(any())).thenReturn(mock(Post.class));

            replacer.replace(user, newSet());

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<RecommendedPost>> captor = ArgumentCaptor.forClass(List.class);
            verify(recommendedPostRepository).saveAll(captor.capture());
            List<RecommendedPost> saved = captor.getValue();
            assertThat(saved).extracting(RecommendedPost::getRankOrder).containsExactly(1, 2);
            assertThat(saved).extracting(RecommendedPost::getSimilarityScore).containsExactly(0.9, 0.7);
            assertThat(saved).extracting(RecommendedPost::getMmrScore).containsExactly(0.8, 0.6);
            verify(postLookupService).getPostReference(10L);
            verify(postLookupService).getPostReference(20L);
        }

        @Test
        @DisplayName("빈 추천 목록이면 기존 추천만 이력으로 옮기고 0을 반환한다")
        void replacesWithEmptySet() {
            Post oldPost = mock(Post.class);
            when(recommendedPostRepository.findByUserOrderByRankAsc(user))
                    .thenReturn(List.of(recommendedPost(user, oldPost, 1)));
            RecommendationSet empty = RecommendationSet.of(USER_ID, List.of(), MAX_SIZE);

            int saved = replacer.replace(user, empty);

            assertThat(saved).isZero();
            verify(recommendationHistoryRepository).saveAll(any());
            verify(recommendedPostRepository).deleteByUser(user);
        }

        @Test
        @DisplayName("추천 목록의 사용자와 대상 사용자가 다르면 예외가 발생한다")
        void rejectsUserMismatch() {
            RecommendationSet other = RecommendationSet.of(999L, List.of(), MAX_SIZE);

            assertThatThrownBy(() -> replacer.replace(user, other))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("사용자");
            verifyNoInteractions(recommendedPostRepository, recommendationHistoryRepository);
        }
    }
}
