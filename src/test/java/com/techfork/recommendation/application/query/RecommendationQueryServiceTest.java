package com.techfork.recommendation.application.query;

import com.techfork.activity.bookmark.application.query.lookup.BookmarkLookupService;
import com.techfork.domain.source.entity.TechBlog;
import com.techfork.global.util.CloudflareThirdPartyThumbnailOptimizer;
import com.techfork.post.domain.Post;
import com.techfork.recommendation.application.query.result.GetRecommendationsResult;
import com.techfork.recommendation.application.query.result.RecommendedPostItemResult;
import com.techfork.recommendation.domain.RecommendedPost;
import com.techfork.recommendation.infrastructure.RecommendedPostRepository;
import com.techfork.useraccount.application.query.lookup.UserLookupService;
import com.techfork.useraccount.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;

import static com.techfork.domain.source.fixture.TechBlogFixture.createTechBlog;
import static com.techfork.post.fixture.PostFixture.DEFAULT_PUBLISHED_AT;
import static com.techfork.post.fixture.PostFixture.createPost;
import static com.techfork.recommendation.fixture.RecommendedPostFixture.recommendedPost;
import static com.techfork.useraccount.fixture.UserFixture.socialUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("RecommendationQueryService 단위 테스트")
class RecommendationQueryServiceTest {

    @Mock
    private RecommendedPostRepository recommendedPostRepository;

    @Mock
    private UserLookupService userLookupService;

    @Mock
    private BookmarkLookupService bookmarkLookupService;

    @Mock
    private CloudflareThirdPartyThumbnailOptimizer thumbnailOptimizer;

    @InjectMocks
    private RecommendationQueryService recommendationQueryService;

    private User testUser;
    private TechBlog testTechBlog;
    private Post post1;
    private Post post2;
    private Post post3;
    private RecommendedPost recommendedPost1;
    private RecommendedPost recommendedPost2;
    private RecommendedPost recommendedPost3;

    @BeforeEach
    void setUp() {
        testUser = socialUser("test-social-id", "test@example.com");
        testTechBlog = createTechBlog("테스트 회사", "https://test.com");

        post1 = createPost(testTechBlog, "게시글 1", "전체 내용 1", "내용 1", null, "요약 1", "https://test.com/thumb1.png", "https://test.com/post1", DEFAULT_PUBLISHED_AT.minusDays(1));
        post2 = createPost(testTechBlog, "게시글 2", "전체 내용 2", "내용 2", null, "요약 2", "https://test.com/thumb2.png", "https://test.com/post2", DEFAULT_PUBLISHED_AT.minusDays(2));
        post3 = createPost(testTechBlog, "게시글 3", "전체 내용 3", "내용 3", null, "요약 3", "https://test.com/thumb3.png", "https://test.com/post3", DEFAULT_PUBLISHED_AT.minusDays(3));
        ReflectionTestUtils.setField(post1, "id", 101L);
        ReflectionTestUtils.setField(post2, "id", 102L);
        ReflectionTestUtils.setField(post3, "id", 103L);

        recommendedPost1 = recommendedPost(testUser, post1, 1);
        recommendedPost2 = recommendedPost(testUser, post2, 2);
        recommendedPost3 = recommendedPost(testUser, post3, 3);
    }

    @Nested
    @DisplayName("추천 게시글 조회")
    class GetRecommendations {

        @Test
        @DisplayName("북마크가 없으면 모든 항목의 isBookmarked가 false이다")
        void noBookmarks_ReturnsAllNotBookmarked() {
            // given
            Long userId = 1L;
            List<RecommendedPost> recommendedPosts = List.of(recommendedPost1, recommendedPost2, recommendedPost3);
            List<Long> postIds = List.of(101L, 102L, 103L);

            given(userLookupService.getUserReference(userId)).willReturn(testUser);
            given(recommendedPostRepository.findByUserOrderByRankAsc(testUser)).willReturn(recommendedPosts);
            given(bookmarkLookupService.getBookmarkedPostIds(userId, postIds)).willReturn(Set.of());
            given(thumbnailOptimizer.optimize(any())).willAnswer(invocation -> invocation.getArgument(0));

            // when
            GetRecommendationsResult result = recommendationQueryService.getRecommendations(userId);

            // then
            assertThat(result.recommendations()).hasSize(3);
            assertThat(result.totalCount()).isEqualTo(3);
            assertThat(result.recommendations().get(0).title()).isEqualTo("게시글 1");
            assertThat(result.recommendations()).allSatisfy(item -> assertThat(item.isBookmarked()).isFalse());

            verify(userLookupService).getUserReference(userId);
            verify(recommendedPostRepository).findByUserOrderByRankAsc(testUser);
            verify(bookmarkLookupService).getBookmarkedPostIds(userId, postIds);
        }

        @Test
        @DisplayName("북마크한 게시글은 isBookmarked가 true로 설정된다")
        void bookmarkedPostsExist_ReturnsBookmarkedRecommendations() {
            // given
            Long userId = 1L;
            List<RecommendedPost> recommendedPosts = List.of(recommendedPost1, recommendedPost2, recommendedPost3);
            List<Long> postIds = List.of(101L, 102L, 103L);

            given(userLookupService.getUserReference(userId)).willReturn(testUser);
            given(recommendedPostRepository.findByUserOrderByRankAsc(testUser)).willReturn(recommendedPosts);
            given(bookmarkLookupService.getBookmarkedPostIds(userId, postIds)).willReturn(Set.of(101L, 103L));
            given(thumbnailOptimizer.optimize(any())).willAnswer(invocation -> invocation.getArgument(0));

            // when
            GetRecommendationsResult result = recommendationQueryService.getRecommendations(userId);

            // then
            assertThat(result.recommendations()).extracting(RecommendedPostItemResult::postId)
                    .containsExactly(101L, 102L, 103L);
            assertThat(result.recommendations()).extracting(RecommendedPostItemResult::isBookmarked)
                    .containsExactly(true, false, true);
            verify(bookmarkLookupService).getBookmarkedPostIds(userId, postIds);
        }

        @Test
        @DisplayName("추천 게시글이 없으면 빈 결과를 반환하고 북마크를 조회하지 않는다")
        void noRecommendations_ReturnsEmptyResult() {
            // given
            Long userId = 1L;

            given(userLookupService.getUserReference(userId)).willReturn(testUser);
            given(recommendedPostRepository.findByUserOrderByRankAsc(testUser)).willReturn(List.of());

            // when
            GetRecommendationsResult result = recommendationQueryService.getRecommendations(userId);

            // then
            assertThat(result.recommendations()).isEmpty();
            assertThat(result.totalCount()).isZero();

            verify(userLookupService).getUserReference(userId);
            verify(recommendedPostRepository).findByUserOrderByRankAsc(testUser);
            verify(bookmarkLookupService, never()).getBookmarkedPostIds(any(), any());
            verify(thumbnailOptimizer, never()).optimize(any());
        }

        @Test
        @DisplayName("추천 항목은 게시글과 추천 정보를 담은 Result로 매핑된다")
        void recommendedPost_MapsAllFields() {
            // given
            Long userId = 1L;
            post1.replaceKeywords(List.of("Spring", "JPA"));
            ReflectionTestUtils.setField(recommendedPost1, "id", 11L);

            given(userLookupService.getUserReference(userId)).willReturn(testUser);
            given(recommendedPostRepository.findByUserOrderByRankAsc(testUser)).willReturn(List.of(recommendedPost1));
            given(bookmarkLookupService.getBookmarkedPostIds(userId, List.of(101L))).willReturn(Set.of());
            given(thumbnailOptimizer.optimize("https://test.com/thumb1.png")).willReturn("https://cdn.test.com/optimized/thumb1.png");

            // when
            RecommendedPostItemResult item = recommendationQueryService.getRecommendations(userId)
                    .recommendations().get(0);

            // then
            assertThat(item.id()).isEqualTo(11L);
            assertThat(item.postId()).isEqualTo(101L);
            assertThat(item.title()).isEqualTo("게시글 1");
            assertThat(item.shortSummary()).isEqualTo("요약 1");
            assertThat(item.company()).isEqualTo("테스트 회사");
            assertThat(item.url()).isEqualTo("https://test.com/post1");
            assertThat(item.logoUrl()).isEqualTo("https://test.com/logo.png");
            assertThat(item.thumbnailUrl()).isEqualTo("https://cdn.test.com/optimized/thumb1.png");
            assertThat(item.viewCount()).isEqualTo(post1.getViewCount());
            assertThat(item.publishedAt()).isEqualTo(post1.getPublishedAt());
            assertThat(item.keywords()).containsExactly("Spring", "JPA");
            assertThat(item.similarityScore()).isEqualTo(recommendedPost1.getSimilarityScore());
            assertThat(item.mmrScore()).isEqualTo(recommendedPost1.getMmrScore());
            assertThat(item.rank()).isEqualTo(1);
            assertThat(item.recommendedAt()).isEqualTo(recommendedPost1.getRecommendedAt());
        }
    }
}
