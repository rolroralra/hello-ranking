package com.kakaopaysec.ranking.api.controller;

import com.kakaopaysec.ranking.domain.ranking.dto.RankedStockDto;
import com.kakaopaysec.ranking.domain.ranking.dto.RankingResponse;
import com.kakaopaysec.ranking.domain.ranking.service.RankingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RankingController.class)
class RankingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RankingService rankingService;

    @Test
    @DisplayName("인기 순위 조회 - 성공")
    void getRanking_Popular_Success() throws Exception {
        // Given
        RankedStockDto stock = RankedStockDto.builder()
                .rank(1)
                .code("005930")
                .name("삼성전자")
                .price(61500L)
                .priceYesterday(62115L)
                .changeRate(-0.99)
                .changeAmount(-615L)
                .volume(9757604L)
                .score(12345.0)
                .build();

        RankingResponse response = RankingResponse.of(List.of(stock), 0, 20, 1);

        when(rankingService.getRanking(eq("popular"), anyInt(), anyInt()))
                .thenReturn(response);

        // When & Then
        mockMvc.perform(get("/api/v1/rankings/popular")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].code").value("005930"))
                .andExpect(jsonPath("$.content[0].name").value("삼성전자"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("잘못된 태그 - 실패")
    void getRanking_InvalidTag_Fail() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/rankings/invalid")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isBadRequest());
    }
}
