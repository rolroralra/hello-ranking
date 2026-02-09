package com.kakaopaysec.ranking.domain.ranking.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class RankingCacheService {

    private final StringRedisTemplate stringRedisTemplate;

    private static final String RANKING_KEY_PREFIX = "ranking:";
    private static final String VIEW_COUNT_KEY_PREFIX = "stock:views:";

    /**
     * 순위 데이터를 Sorted Set에 저장
     *
     * @param tag   태그 (popular, rising, falling, volume)
     * @param code  종목 코드
     * @param score 점수 (조회수, 상승률, 거래량 등)
     */
    public void updateRanking(String tag, String code, double score) {
        String key = RANKING_KEY_PREFIX + tag;
        stringRedisTemplate.opsForZSet().add(key, code, score);
    }

    /**
     * 순위 데이터 조회 (내림차순, 페이징)
     *
     * @param tag   태그
     * @param start 시작 인덱스 (0부터)
     * @param end   종료 인덱스
     * @return 종목 코드와 점수 (내림차순 정렬)
     */
    public Set<ZSetOperations.TypedTuple<String>> getRanking(String tag, long start, long end) {
        String key = RANKING_KEY_PREFIX + tag;
        return stringRedisTemplate.opsForZSet().reverseRangeWithScores(key, start, end);
    }

    /**
     * 전체 순위 개수 조회
     *
     * @param tag 태그
     * @return 순위 개수
     */
    public Long getRankingCount(String tag) {
        String key = RANKING_KEY_PREFIX + tag;
        Long count = stringRedisTemplate.opsForZSet().size(key);
        return count != null ? count : 0L;
    }

    /**
     * 조회수 증가
     *
     * @param code 종목 코드
     * @return 증가 후 조회수
     */
    public Long incrementViewCount(String code) {
        String key = VIEW_COUNT_KEY_PREFIX + code;
        return stringRedisTemplate.opsForValue().increment(key);
    }

    /**
     * 조회수 조회
     *
     * @param code 종목 코드
     * @return 조회수
     */
    public Long getViewCount(String code) {
        String key = VIEW_COUNT_KEY_PREFIX + code;
        String value = stringRedisTemplate.opsForValue().get(key);
        return value != null ? Long.parseLong(value) : 0L;
    }

    /**
     * 조회수 설정 (초기화 또는 수동 설정용)
     *
     * @param code      종목 코드
     * @param viewCount 조회수
     */
    public void setViewCount(String code, long viewCount) {
        String key = VIEW_COUNT_KEY_PREFIX + code;
        stringRedisTemplate.opsForValue().set(key, String.valueOf(viewCount));
    }

    /**
     * 특정 태그의 순위 캐시 삭제
     *
     * @param tag 태그
     */
    public void deleteRanking(String tag) {
        String key = RANKING_KEY_PREFIX + tag;
        stringRedisTemplate.delete(key);
    }

    /**
     * 모든 순위 캐시 삭제
     */
    public void deleteAllRankings() {
        String pattern = RANKING_KEY_PREFIX + "*";
        Set<String> keys = stringRedisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            stringRedisTemplate.delete(keys);
        }
    }
}
