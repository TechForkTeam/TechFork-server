package com.techfork.recommendation.presentation;

import com.techfork.recommendation.presentation.response.RecommendationListResponse;
import com.techfork.recommendation.application.command.RecommendationCommandService;
import com.techfork.recommendation.application.query.RecommendationQueryService;
import com.techfork.recommendation.application.query.result.GetRecommendationsResult;
import com.techfork.global.common.code.SuccessCode;
import com.techfork.global.response.BaseResponse;
import com.techfork.auth.security.oauth.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Recommendation", description = "추천 API")
@Slf4j
@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationQueryService recommendationQueryService;
    private final RecommendationCommandService recommendationCommandService;
    private final RecommendationConverter recommendationConverter;

    @Operation(
            summary = "추천 게시글 조회",
            description = "사용자의 개인화된 추천 게시글 목록을 조회합니다. MMR 알고리즘으로 생성된 다양성 있는 추천을 제공합니다."
    )
    @GetMapping
    public ResponseEntity<BaseResponse<RecommendationListResponse>> getRecommendations(
            @AuthenticationPrincipal UserPrincipal userPrincipal
            ) {
        GetRecommendationsResult result = recommendationQueryService.getRecommendations(userPrincipal.getId());
        RecommendationListResponse response = recommendationConverter.toRecommendationListResponse(result);
        return BaseResponse.of(SuccessCode.OK, response);
    }

    @Operation(
            summary = "추천 즉시 재생성",
            description = "사용자의 추천 게시글을 즉시 재생성합니다. 기존 추천을 삭제하고 최신 사용자 프로필 기반으로 새로운 추천을 생성합니다."
    )
    @PostMapping("/regenerate")
    public ResponseEntity<BaseResponse<Void>> regenerateRecommendations(
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        recommendationCommandService.regenerateRecommendations(userPrincipal.getId());
        return BaseResponse.of(SuccessCode.CREATED);
    }
}
