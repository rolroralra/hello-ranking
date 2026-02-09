package com.kakaopaysec.ranking.domain.stock.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "stock_view")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockView {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long stockId;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime viewedAt;

    @Builder
    public StockView(Long stockId) {
        this.stockId = stockId;
    }

    public static StockView of(Long stockId) {
        return StockView.builder()
                .stockId(stockId)
                .build();
    }
}
