package com.techfork.recommendation.domain;

import com.techfork.recommendation.domain.RecommendationSet.Item;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("RecommendationSet 테스트")
class RecommendationSetTest {

    private static final Long USER_ID = 1L;
    private static final int MAX_SIZE = 3;

    private static Item item(long postId, int rank) {
        return new Item(postId, 0.9, 0.8, rank);
    }

    @Nested
    @DisplayName("생성")
    class Create {

        @Test
        @DisplayName("rank가 1부터 연속이고 중복이 없으면 생성된다")
        void createsValidSet() {
            RecommendationSet set = RecommendationSet.of(USER_ID, List.of(item(10, 1), item(20, 2)), MAX_SIZE);

            assertThat(set.getUserId()).isEqualTo(USER_ID);
            assertThat(set.size()).isEqualTo(2);
            assertThat(set.getItems()).extracting(Item::postId).containsExactly(10L, 20L);
        }

        @Test
        @DisplayName("입력 순서와 무관하게 rank 오름차순으로 정렬된다")
        void sortsByRank() {
            RecommendationSet set = RecommendationSet.of(
                    USER_ID, List.of(item(30, 3), item(10, 1), item(20, 2)), MAX_SIZE);

            assertThat(set.getItems()).extracting(Item::rank).containsExactly(1, 2, 3);
            assertThat(set.getItems()).extracting(Item::postId).containsExactly(10L, 20L, 30L);
        }

        @Test
        @DisplayName("빈 목록도 허용된다")
        void allowsEmpty() {
            RecommendationSet set = RecommendationSet.of(USER_ID, List.of(), MAX_SIZE);

            assertThat(set.isEmpty()).isTrue();
        }

        @Test
        @DisplayName("크기가 상한과 같으면 생성된다")
        void allowsSizeEqualToMax() {
            RecommendationSet set = RecommendationSet.of(
                    USER_ID, List.of(item(10, 1), item(20, 2), item(30, 3)), MAX_SIZE);

            assertThat(set.size()).isEqualTo(MAX_SIZE);
        }

        @Test
        @DisplayName("반환된 목록은 수정할 수 없다")
        void itemsAreImmutable() {
            RecommendationSet set = RecommendationSet.of(USER_ID, List.of(item(10, 1)), MAX_SIZE);

            assertThatThrownBy(() -> set.getItems().add(item(20, 2)))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    @DisplayName("불변식 위반")
    class InvariantViolation {

        @Test
        @DisplayName("같은 post가 중복되면 예외가 발생한다")
        void rejectsDuplicatePost() {
            List<Item> items = List.of(item(10, 1), item(10, 2));

            assertThatThrownBy(() -> RecommendationSet.of(USER_ID, items, MAX_SIZE))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("중복");
        }

        @Test
        @DisplayName("rank가 0부터 시작하면 예외가 발생한다")
        void rejectsRankStartingFromZero() {
            List<Item> items = List.of(item(10, 0), item(20, 1));

            assertThatThrownBy(() -> RecommendationSet.of(USER_ID, items, MAX_SIZE))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("rank");
        }

        @Test
        @DisplayName("rank가 중간에 비면 예외가 발생한다")
        void rejectsRankGap() {
            List<Item> items = List.of(item(10, 1), item(20, 3));

            assertThatThrownBy(() -> RecommendationSet.of(USER_ID, items, MAX_SIZE))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("rank");
        }

        @Test
        @DisplayName("rank가 중복되면 예외가 발생한다")
        void rejectsDuplicateRank() {
            List<Item> items = List.of(item(10, 1), item(20, 1));

            assertThatThrownBy(() -> RecommendationSet.of(USER_ID, items, MAX_SIZE))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("rank");
        }

        @Test
        @DisplayName("크기가 상한을 넘으면 예외가 발생한다")
        void rejectsOverMaxSize() {
            List<Item> items = List.of(item(10, 1), item(20, 2), item(30, 3), item(40, 4));

            assertThatThrownBy(() -> RecommendationSet.of(USER_ID, items, MAX_SIZE))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("상한");
        }

        @Test
        @DisplayName("userId가 null이면 예외가 발생한다")
        void rejectsNullUserId() {
            assertThatThrownBy(() -> RecommendationSet.of(null, List.of(), MAX_SIZE))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("항목의 postId나 점수가 null이면 예외가 발생한다")
        void rejectsNullItemFields() {
            assertThatThrownBy(() -> new Item(null, 0.9, 0.8, 1))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new Item(10L, null, 0.8, 1))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
