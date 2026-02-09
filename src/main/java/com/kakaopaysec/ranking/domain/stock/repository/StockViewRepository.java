package com.kakaopaysec.ranking.domain.stock.repository;

import com.kakaopaysec.ranking.domain.stock.entity.StockView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface StockViewRepository extends JpaRepository<StockView, Long> {

    @Query("SELECT COUNT(sv) FROM StockView sv WHERE sv.stockId = :stockId")
    long countByStockId(@Param("stockId") Long stockId);
}
