package com.kakaopaysec.ranking.domain.ranking.service;

import com.kakaopaysec.ranking.domain.stock.entity.Stock;
import com.kakaopaysec.ranking.domain.stock.repository.StockRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RankingServiceTest {

    @Mock
    private RankingCacheService rankingCacheService;

    @Mock
    private StockRepository stockRepository;

    @InjectMocks
    private RankingService rankingService;

    @Test
    @DisplayName("순위 초기화 - 성공")
    void initializeRankings_Success() {
        // Given
        Stock stock1 = Stock.builder()
                .code("005930")
                .name("삼성전자")
                .price(61500L)
                .priceYesterday(62115L)
                .volume(9757604L)
                .build();

        Stock stock2 = Stock.builder()
                .code("373220")
                .name("LG에너지솔루션")
                .price(452000L)
                .priceYesterday(447480L)
                .volume(1187695L)
                .build();

        when(stockRepository.findAll()).thenReturn(List.of(stock1, stock2));

        // When
        rankingService.initializeRankings();

        // Then
        verify(rankingCacheService, atLeastOnce()).setViewCount(anyString(), anyLong());
        verify(rankingCacheService, atLeastOnce()).updateRanking(anyString(), anyString(), anyDouble());
    }

    @Test
    @DisplayName("종목 순위 갱신 - 성공")
    void updateStockRanking_Success() {
        // Given
        Stock stock = Stock.builder()
                .code("005930")
                .name("삼성전자")
                .price(63000L)
                .priceYesterday(62115L)
                .volume(10000000L)
                .build();

        // When
        rankingService.updateStockRanking(stock);

        // Then
        verify(rankingCacheService).updateRanking(eq("rising"), eq("005930"), anyDouble());
        verify(rankingCacheService).updateRanking(eq("volume"), eq("005930"), eq(10000000.0));
    }
}
