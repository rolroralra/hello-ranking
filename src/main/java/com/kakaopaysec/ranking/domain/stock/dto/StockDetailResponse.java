package com.kakaopaysec.ranking.domain.stock.dto;

import com.kakaopaysec.ranking.domain.stock.entity.Stock;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class StockDetailResponse {
    private String code;
    private String name;
    private Long price;
    private Long priceYesterday;
    private Double changeRate;
    private Long changeAmount;
    private Long volume;
    private Long viewCount;

    public static StockDetailResponse of(Stock stock, Long viewCount) {
        return StockDetailResponse.builder()
                .code(stock.getCode())
                .name(stock.getName())
                .price(stock.getPrice())
                .priceYesterday(stock.getPriceYesterday())
                .changeRate(stock.getChangeRate())
                .changeAmount(stock.getChangeAmount())
                .volume(stock.getVolume())
                .viewCount(viewCount)
                .build();
    }
}
