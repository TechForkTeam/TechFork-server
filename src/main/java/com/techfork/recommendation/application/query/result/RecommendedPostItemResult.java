package com.techfork.recommendation.application.query.result;

import lombok.Builder;

import java.time.LocalDateTime;
import java.util.List;

@Builder(toBuilder = true)
public record RecommendedPostItemResult(
        Long id,
        Long postId,
        String title,
        String shortSummary,
        String company,
        String url,
        String logoUrl,
        String thumbnailUrl,
        Long viewCount,
        boolean isBookmarked,
        LocalDateTime publishedAt,
        List<String> keywords,
        Double similarityScore,
        Double mmrScore,
        Integer rank,
        LocalDateTime recommendedAt
) {
}
