package com.kakaopaysec.ranking.domain.stock.dto;

import com.kakaopaysec.ranking.domain.stock.entity.Stock;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class StockResponse {
    private String code;
    private String name;
    private Long price;
    private Long priceYesterday;
    private Long volume;
    private Double changeRate;
    private Long changeAmount;

    public static StockResponse from(Stock stock) {
        return StockResponse.builder()
                .code(stock.getCode())
                .name(stock.getName())
                .price(stock.getPrice())
                .priceYesterday(stock.getPriceYesterday())
                .volume(stock.getVolume())
                .changeRate(stock.getChangeRate())
                .changeAmount(stock.getChangeAmount())
                .build();
    }
}
