package com.kakaopaysec.ranking.domain.stock.service;

import com.kakaopaysec.ranking.domain.ranking.service.RankingCacheService;
import com.kakaopaysec.ranking.domain.ranking.service.RankingService;
import com.kakaopaysec.ranking.domain.stock.dto.StockDetailResponse;
import com.kakaopaysec.ranking.domain.stock.entity.Stock;
import com.kakaopaysec.ranking.domain.stock.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockService {

    private final StockRepository stockRepository;
    private final RankingCacheService rankingCacheService;
    private final RankingService rankingService;
    private final Random random = new Random();

    /**
     * 종목 상세 조회
     *
     * @param code 종목 코드
     * @return 종목 상세 정보
     */
    @Transactional(readOnly = true)
    public StockDetailResponse getStockDetail(String code) {
        Stock stock = stockRepository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Stock not found: " + code));

        Long viewCount = rankingCacheService.getViewCount(code);

        return StockDetailResponse.of(stock, viewCount);
    }

    /**
     * 종목 조회수 증가 (비동기 처리 대신 직접 호출)
     *
     * @param code 종목 코드
     */
    public void incrementViewCount(String code) {
        rankingCacheService.incrementViewCount(code);
        rankingService.updatePopularRanking(code);
    }

    /**
     * 랜덤 데이터 변경
     *
     * @param targetTag 대상 태그
     * @param count     변경할 종목 수
     * @return 변경된 종목 코드 리스트
     */
    @Transactional
    public List<String> randomizeStockData(String targetTag, int count) {
        List<Stock> allStocks = stockRepository.findAll();

        if (allStocks.isEmpty()) {
            return List.of();
        }

        // 랜덤하게 종목 선택
        List<Stock> selectedStocks = selectRandomStocks(allStocks, count);
        List<String> affectedCodes = new ArrayList<>();

        for (Stock stock : selectedStocks) {
            switch (targetTag.toLowerCase()) {
                case "all":
                    randomizeAll(stock);
                    break;
                case "popular":
                    randomizeViewCount(stock);
                    break;
                case "rising":
                case "falling":
                    randomizePrice(stock);
                    break;
                case "volume":
                    randomizeVolume(stock);
                    break;
                default:
                    throw new IllegalArgumentException("Invalid target tag: " + targetTag);
            }

            stockRepository.save(stock);
            rankingService.updateStockRanking(stock);
            affectedCodes.add(stock.getCode());
        }

        log.info("Randomized {} stocks for tag: {}", affectedCodes.size(), targetTag);
        return affectedCodes;
    }

    private List<Stock> selectRandomStocks(List<Stock> allStocks, int count) {
        List<Stock> shuffled = new ArrayList<>(allStocks);
        java.util.Collections.shuffle(shuffled);
        return shuffled.subList(0, Math.min(count, shuffled.size()));
    }

    private void randomizeAll(Stock stock) {
        randomizePrice(stock);
        randomizeVolume(stock);
        randomizeViewCount(stock);
    }

    private void randomizePrice(Stock stock) {
        // 현재가 기준 ±10% 범위로 랜덤 변경
        long currentPrice = stock.getPrice();
        double changeRate = (random.nextDouble() * 20.0) - 10.0; // -10% ~ +10%
        long newPrice = (long) (currentPrice * (1 + changeRate / 100.0));
        stock.updatePrice(Math.max(1, newPrice)); // 최소 1원
    }

    private void randomizeVolume(Stock stock) {
        // 거래량 ±30% 범위로 랜덤 변경
        long currentVolume = stock.getVolume();
        double changeRate = (random.nextDouble() * 60.0) - 30.0; // -30% ~ +30%
        long newVolume = (long) (currentVolume * (1 + changeRate / 100.0));
        stock.updateVolume(Math.max(1, newVolume)); // 최소 1
    }

    private void randomizeViewCount(Stock stock) {
        // 조회수를 랜덤으로 설정 (0 ~ 100000)
        long newViewCount = random.nextInt(100000);
        rankingCacheService.setViewCount(stock.getCode(), newViewCount);
        rankingService.updatePopularRanking(stock.getCode());
    }
}
