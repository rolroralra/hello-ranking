package com.kakaopaysec.ranking.infra.loader;

import com.kakaopaysec.ranking.domain.ranking.service.RankingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RankingInitializer {

    private final RankingService rankingService;

    @EventListener(ApplicationReadyEvent.class)
    public void initializeRankings() {
        log.info("Initializing rankings after CSV data load...");
        rankingService.initializeRankings();
        log.info("Rankings initialization completed");
    }
}
