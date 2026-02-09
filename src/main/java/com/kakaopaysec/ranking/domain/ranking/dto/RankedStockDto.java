package com.kakaopaysec.ranking.domain.ranking.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RankedStockDto {
    private Integer rank;
    private String code;
    private String name;
    private Long price;
    private Long priceYesterday;
    private Double changeRate;
    private Long changeAmount;
    private Long volume;
    private Double score; // 태그별 정렬 기준값 (조회수, 상승률, 거래량 등)
}
