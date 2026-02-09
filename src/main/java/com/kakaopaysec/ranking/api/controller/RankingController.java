package com.kakaopaysec.ranking.api.controller;

import com.kakaopaysec.ranking.api.exception.InvalidTagException;
import com.kakaopaysec.ranking.domain.ranking.dto.RankingResponse;
import com.kakaopaysec.ranking.domain.ranking.service.RankingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@Slf4j
@RestController
@RequestMapping("/api/v1/rankings")
@RequiredArgsConstructor
public class RankingController {

    private final RankingService rankingService;
    private static final Set<String> VALID_TAGS = Set.of("popular", "rising", "falling", "volume");

    @GetMapping("/{tag}")
    public ResponseEntity<RankingResponse> getRanking(
            @PathVariable String tag,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        if (!VALID_TAGS.contains(tag.toLowerCase())) {
            throw new InvalidTagException("Invalid tag: " + tag + ". Valid tags are: " + VALID_TAGS);
        }

        if (page < 0) {
            throw new IllegalArgumentException("Page must be >= 0");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Size must be between 1 and 100");
        }

        RankingResponse response = rankingService.getRanking(tag.toLowerCase(), page, size);
        return ResponseEntity.ok(response);
    }
}
