package com.techfork.recommendation.application.query.result;

import java.util.List;

public record GetRecommendationsResult(
        List<RecommendedPostItemResult> recommendations,
        int totalCount
) {

    public static GetRecommendationsResult of(List<RecommendedPostItemResult> recommendations) {
        return new GetRecommendationsResult(recommendations, recommendations.size());
    }
}
