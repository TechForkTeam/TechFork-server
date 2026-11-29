package com.techfork.recommendation.application.query;

import com.techfork.activity.bookmark.application.query.lookup.BookmarkLookupService;
import com.techfork.global.util.CloudflareThirdPartyThumbnailOptimizer;
import com.techfork.post.domain.Post;
import com.techfork.post.domain.PostKeyword;
import com.techfork.recommendation.application.query.result.GetRecommendationsResult;
import com.techfork.recommendation.application.query.result.RecommendedPostItemResult;
import com.techfork.recommendation.domain.RecommendedPost;
import com.techfork.recommendation.infrastructure.RecommendedPostRepository;
import com.techfork.useraccount.application.query.lookup.UserLookupService;
import com.techfork.useraccount.domain.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RecommendationQueryService {

    private final RecommendedPostRepository recommendedPostRepository;
    private final UserLookupService userLookupService;
    private final BookmarkLookupService bookmarkLookupService;
    private final CloudflareThirdPartyThumbnailOptimizer thumbnailOptimizer;

    public GetRecommendationsResult getRecommendations(Long userId) {
        User user = userLookupService.getUserReference(userId);
        List<RecommendedPost> recommendedPosts = recommendedPostRepository.findByUserOrderByRankAsc(user);
        log.info("사용자 {} 추천 목록 조회: {} 개", userId, recommendedPosts.size());

        if (recommendedPosts.isEmpty()) {
            return GetRecommendationsResult.of(List.of());
        }

        List<Long> postIds = recommendedPosts.stream()
                .map(recommendedPost -> recommendedPost.getPost().getId())
                .toList();
        Set<Long> bookmarkedPostIds = bookmarkLookupService.getBookmarkedPostIds(userId, postIds);

        List<RecommendedPostItemResult> items = recommendedPosts.stream()
                .map(recommendedPost -> toItemResult(recommendedPost, bookmarkedPostIds))
                .toList();

        return GetRecommendationsResult.of(items);
    }

    private RecommendedPostItemResult toItemResult(RecommendedPost recommendedPost, Set<Long> bookmarkedPostIds) {
        Post post = recommendedPost.getPost();

        List<String> keywords = post.getKeywords().stream()
                .map(PostKeyword::getKeyword)
                .toList();

        return RecommendedPostItemResult.builder()
                .id(recommendedPost.getId())
                .postId(post.getId())
                .title(post.getTitle())
                .shortSummary(post.getShortSummary())
                .company(post.getCompany())
                .url(post.getUrl())
                .logoUrl(post.getTechBlog().getLogoUrl())
                .thumbnailUrl(thumbnailOptimizer.optimize(post.getThumbnailUrl()))
                .viewCount(post.getViewCount())
                .isBookmarked(bookmarkedPostIds.contains(post.getId()))
                .publishedAt(post.getPublishedAt())
                .keywords(keywords)
                .similarityScore(recommendedPost.getSimilarityScore())
                .mmrScore(recommendedPost.getMmrScore())
                .rank(recommendedPost.getRankOrder())
                .recommendedAt(recommendedPost.getRecommendedAt())
                .build();
    }
}
