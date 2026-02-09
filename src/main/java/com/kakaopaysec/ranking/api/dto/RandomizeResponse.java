package com.kakaopaysec.ranking.api.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class RandomizeResponse {
    private String message;
    private List<String> affectedStocks;

    public static RandomizeResponse of(List<String> affectedStocks) {
        return RandomizeResponse.builder()
                .message("Successfully randomized " + affectedStocks.size() + " stocks")
                .affectedStocks(affectedStocks)
                .build();
    }
}
