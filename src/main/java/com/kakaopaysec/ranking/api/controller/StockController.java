package com.kakaopaysec.ranking.api.controller;

import com.kakaopaysec.ranking.api.exception.StockNotFoundException;
import com.kakaopaysec.ranking.domain.stock.dto.StockDetailResponse;
import com.kakaopaysec.ranking.domain.stock.entity.Stock;
import com.kakaopaysec.ranking.domain.stock.repository.StockRepository;
import com.kakaopaysec.ranking.domain.stock.service.StockService;
import com.kakaopaysec.ranking.infra.messaging.StockViewEventProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/stocks")
@RequiredArgsConstructor
public class StockController {

    private final StockService stockService;
    private final StockRepository stockRepository;
    private final StockViewEventProducer viewEventProducer;

    @GetMapping("/{code}")
    public ResponseEntity<StockDetailResponse> getStock(@PathVariable String code) {
        // 종목 존재 여부 확인
        Stock stock = stockRepository.findByCode(code)
                .orElseThrow(() -> new StockNotFoundException("Stock not found: " + code));

        // 비동기로 조회 이벤트 발행
        viewEventProducer.sendViewEvent(stock.getId(), stock.getCode());

        // 종목 상세 정보 조회
        StockDetailResponse response = stockService.getStockDetail(code);
        return ResponseEntity.ok(response);
    }
}
