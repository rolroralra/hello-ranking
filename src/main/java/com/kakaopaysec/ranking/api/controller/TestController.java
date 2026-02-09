package com.kakaopaysec.ranking.api.controller;

import com.kakaopaysec.ranking.api.dto.RandomizeRequest;
import com.kakaopaysec.ranking.api.dto.RandomizeResponse;
import com.kakaopaysec.ranking.domain.stock.service.StockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/test")
@RequiredArgsConstructor
public class TestController {

    private final StockService stockService;

    @PostMapping("/randomize")
    public ResponseEntity<RandomizeResponse> randomizeData(@Valid @RequestBody RandomizeRequest request) {
        log.info("Randomizing data - tag: {}, count: {}", request.getTargetTag(), request.getCount());

        List<String> affectedStocks = stockService.randomizeStockData(
                request.getTargetTag(),
                request.getCount()
        );

        RandomizeResponse response = RandomizeResponse.of(affectedStocks);
        return ResponseEntity.ok(response);
    }
}
