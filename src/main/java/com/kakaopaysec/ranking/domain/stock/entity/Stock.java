package com.kakaopaysec.ranking.domain.stock.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "stock")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private Long price;

    @Column(nullable = false)
    private Long priceYesterday;

    @Column(nullable = false)
    private Long volume;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public Stock(String code, String name, Long price, Long priceYesterday, Long volume) {
        this.code = code;
        this.name = name;
        this.price = price;
        this.priceYesterday = priceYesterday;
        this.volume = volume;
    }

    public void updatePrice(Long price) {
        this.price = price;
    }

    public void updateVolume(Long volume) {
        this.volume = volume;
    }

    public void updatePriceAndVolume(Long price, Long volume) {
        this.price = price;
        this.volume = volume;
    }

    /**
     * 가격 변동률 계산 (백분율)
     * @return 변동률 (예: 1.5 = 1.5%)
     */
    public double getChangeRate() {
        if (priceYesterday == null || priceYesterday == 0) {
            return 0.0;
        }
        return ((double) (price - priceYesterday) / priceYesterday) * 100.0;
    }

    /**
     * 가격 변동액 계산
     * @return 변동액 (현재가 - 전일가)
     */
    public long getChangeAmount() {
        return price - priceYesterday;
    }
}
