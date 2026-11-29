package com.techfork.recommendation.presentation;

import com.techfork.recommendation.application.query.result.GetRecommendationsResult;
import com.techfork.recommendation.application.query.result.RecommendedPostItemResult;
import com.techfork.recommendation.presentation.response.RecommendationListResponse;
import com.techfork.recommendation.presentation.response.RecommendedPostDto;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RecommendationConverter {

    public RecommendationListResponse toRecommendationListResponse(GetRecommendationsResult result) {
        List<RecommendedPostDto> dtos = result.recommendations().stream()
                .map(this::toRecommendedPostDto)
                .toList();

        return RecommendationListResponse.builder()
                .recommendations(dtos)
                .totalCount(result.totalCount())
                .build();
    }

    private RecommendedPostDto toRecommendedPostDto(RecommendedPostItemResult item) {
        return RecommendedPostDto.builder()
                .id(item.id())
                .postId(item.postId())
                .title(item.title())
                .shortSummary(item.shortSummary())
                .company(item.company())
                .url(item.url())
                .logoUrl(item.logoUrl())
                .thumbnailUrl(item.thumbnailUrl())
                .viewCount(item.viewCount())
                .isBookmarked(item.isBookmarked())
                .publishedAt(item.publishedAt())
                .keywords(item.keywords())
                .similarityScore(item.similarityScore())
                .mmrScore(item.mmrScore())
                .rank(item.rank())
                .recommendedAt(item.recommendedAt())
                .build();
    }
}
