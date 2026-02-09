package com.kakaopaysec.ranking.infra.messaging;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class StockViewEvent implements Serializable {
    private Long stockId;
    private String stockCode;
}
