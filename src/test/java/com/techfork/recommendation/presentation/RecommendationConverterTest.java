package com.techfork.recommendation.presentation;

import com.techfork.recommendation.application.query.result.GetRecommendationsResult;
import com.techfork.recommendation.application.query.result.RecommendedPostItemResult;
import com.techfork.recommendation.presentation.response.RecommendationListResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecommendationConverterTest {

    private final RecommendationConverter converter = new RecommendationConverter();

    @Nested
    @DisplayName("toRecommendationListResponse")
    class ToRecommendationListResponse {

        @Test
        @DisplayName("Result의 모든 필드를 Response로 그대로 옮긴다")
        void result_MapsAllFieldsToResponse() {
            LocalDateTime publishedAt = LocalDateTime.of(2026, 4, 1, 9, 0);
            LocalDateTime recommendedAt = LocalDateTime.of(2026, 4, 13, 8, 0);
            RecommendedPostItemResult item = RecommendedPostItemResult.builder()
                    .id(11L)
                    .postId(101L)
                    .title("게시글")
                    .shortSummary("요약")
                    .company("테스트 회사")
                    .url("https://test.com/post")
                    .logoUrl("https://test.com/logo.png")
                    .thumbnailUrl("https://cdn.test.com/thumb.png")
                    .viewCount(100L)
                    .isBookmarked(true)
                    .publishedAt(publishedAt)
                    .keywords(List.of("Spring", "JPA"))
                    .similarityScore(0.9)
                    .mmrScore(0.85)
                    .rank(1)
                    .recommendedAt(recommendedAt)
                    .build();

            RecommendationListResponse response = converter.toRecommendationListResponse(
                    new GetRecommendationsResult(List.of(item), 1)
            );

            assertThat(response.totalCount()).isEqualTo(1);
            assertThat(response.recommendations()).singleElement().satisfies(dto -> {
                assertThat(dto.id()).isEqualTo(11L);
                assertThat(dto.postId()).isEqualTo(101L);
                assertThat(dto.title()).isEqualTo("게시글");
                assertThat(dto.shortSummary()).isEqualTo("요약");
                assertThat(dto.company()).isEqualTo("테스트 회사");
                assertThat(dto.url()).isEqualTo("https://test.com/post");
                assertThat(dto.logoUrl()).isEqualTo("https://test.com/logo.png");
                assertThat(dto.thumbnailUrl()).isEqualTo("https://cdn.test.com/thumb.png");
                assertThat(dto.viewCount()).isEqualTo(100L);
                assertThat(dto.isBookmarked()).isTrue();
                assertThat(dto.publishedAt()).isEqualTo(publishedAt);
                assertThat(dto.keywords()).containsExactly("Spring", "JPA");
                assertThat(dto.similarityScore()).isEqualTo(0.9);
                assertThat(dto.mmrScore()).isEqualTo(0.85);
                assertThat(dto.rank()).isEqualTo(1);
                assertThat(dto.recommendedAt()).isEqualTo(recommendedAt);
            });
        }

        @Test
        @DisplayName("빈 Result는 빈 Response로 변환한다")
        void emptyResult_ReturnsEmptyResponse() {
            RecommendationListResponse response = converter.toRecommendationListResponse(
                    GetRecommendationsResult.of(List.of())
            );

            assertThat(response.recommendations()).isEmpty();
            assertThat(response.totalCount()).isZero();
        }
    }
}
