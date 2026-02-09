package com.kakaopaysec.ranking.domain.ranking.service;

import com.kakaopaysec.ranking.domain.ranking.dto.RankedStockDto;
import com.kakaopaysec.ranking.domain.ranking.dto.RankingResponse;
import com.kakaopaysec.ranking.domain.stock.entity.Stock;
import com.kakaopaysec.ranking.domain.stock.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RankingService {

    private final RankingCacheService rankingCacheService;
    private final StockRepository stockRepository;

    /**
     * 초기 순위 데이터 생성 (애플리케이션 시작 시 호출)
     */
    @Transactional(readOnly = true)
    public void initializeRankings() {
        log.info("Initializing rankings...");

        List<Stock> stocks = stockRepository.findAll();

        // 인기 순위: 초기에는 모두 0으로 설정
        for (Stock stock : stocks) {
            rankingCacheService.setViewCount(stock.getCode(), 0);
            rankingCacheService.updateRanking("popular", stock.getCode(), 0);
        }

        // 상승 순위
        for (Stock stock : stocks) {
            double changeRate = stock.getChangeRate();
            if (changeRate > 0) {
                rankingCacheService.updateRanking("rising", stock.getCode(), changeRate);
            }
        }

        // 하락 순위
        for (Stock stock : stocks) {
            double changeRate = stock.getChangeRate();
            if (changeRate < 0) {
                rankingCacheService.updateRanking("falling", stock.getCode(), Math.abs(changeRate));
            }
        }

        // 거래량 순위
        for (Stock stock : stocks) {
            rankingCacheService.updateRanking("volume", stock.getCode(), stock.getVolume());
        }

        log.info("Rankings initialized successfully");
    }

    /**
     * 태그별 순위 조회
     *
     * @param tag  태그 (popular, rising, falling, volume)
     * @param page 페이지 번호 (0부터 시작)
     * @param size 페이지 크기
     * @return 순위 응답
     */
    @Transactional(readOnly = true)
    public RankingResponse getRanking(String tag, int page, int size) {
        long start = (long) page * size;
        long end = start + size - 1;

        // Valkey에서 순위 데이터 조회
        Set<ZSetOperations.TypedTuple<String>> rankingData =
                rankingCacheService.getRanking(tag, start, end);

        if (rankingData == null || rankingData.isEmpty()) {
            return RankingResponse.of(List.of(), page, size, 0);
        }

        // 종목 코드 추출
        List<String> codes = rankingData.stream()
                .map(ZSetOperations.TypedTuple::getValue)
                .collect(Collectors.toList());

        // DB에서 종목 정보 조회
        List<Stock> stocks = stockRepository.findAll().stream()
                .filter(stock -> codes.contains(stock.getCode()))
                .collect(Collectors.toList());

        Map<String, Stock> stockMap = stocks.stream()
                .collect(Collectors.toMap(Stock::getCode, Function.identity()));

        // 순위 데이터 생성
        List<RankedStockDto> rankedStocks = new ArrayList<>();
        int rank = (int) start + 1;

        for (ZSetOperations.TypedTuple<String> tuple : rankingData) {
            String code = tuple.getValue();
            Double score = tuple.getScore();
            Stock stock = stockMap.get(code);

            if (stock != null && score != null) {
                RankedStockDto dto = RankedStockDto.builder()
                        .rank(rank++)
                        .code(stock.getCode())
                        .name(stock.getName())
                        .price(stock.getPrice())
                        .priceYesterday(stock.getPriceYesterday())
                        .changeRate(stock.getChangeRate())
                        .changeAmount(stock.getChangeAmount())
                        .volume(stock.getVolume())
                        .score(score)
                        .build();

                rankedStocks.add(dto);
            }
        }

        Long totalCount = rankingCacheService.getRankingCount(tag);

        return RankingResponse.of(rankedStocks, page, size, totalCount.intValue());
    }

    /**
     * 종목 가격/거래량 변경 시 순위 갱신
     *
     * @param stock 변경된 종목
     */
    public void updateStockRanking(Stock stock) {
        String code = stock.getCode();

        // 상승 순위 갱신
        double changeRate = stock.getChangeRate();
        if (changeRate > 0) {
            rankingCacheService.updateRanking("rising", code, changeRate);
        }

        // 하락 순위 갱신
        if (changeRate < 0) {
            rankingCacheService.updateRanking("falling", code, Math.abs(changeRate));
        }

        // 거래량 순위 갱신
        rankingCacheService.updateRanking("volume", code, stock.getVolume());
    }

    /**
     * 조회수 기반 인기 순위 갱신
     *
     * @param code 종목 코드
     */
    public void updatePopularRanking(String code) {
        Long viewCount = rankingCacheService.getViewCount(code);
        rankingCacheService.updateRanking("popular", code, viewCount);
    }
}
