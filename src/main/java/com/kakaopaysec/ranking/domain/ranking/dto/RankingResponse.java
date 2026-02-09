package com.kakaopaysec.ranking.domain.ranking.dto;

import lombok.Builder;
import lombok.Getter;
import org.springframework.data.domain.Page;

import java.util.List;

@Getter
@Builder
public class RankingResponse {
    private List<RankedStockDto> content;
    private PageInfo pageable;
    private Integer totalElements;
    private Integer totalPages;

    @Getter
    @Builder
    public static class PageInfo {
        private Integer pageNumber;
        private Integer pageSize;
        private Integer numberOfElements;
        private Boolean first;
        private Boolean last;
    }

    public static RankingResponse of(List<RankedStockDto> content, int page, int size, int totalElements) {
        int totalPages = (int) Math.ceil((double) totalElements / size);

        return RankingResponse.builder()
                .content(content)
                .pageable(PageInfo.builder()
                        .pageNumber(page)
                        .pageSize(size)
                        .numberOfElements(content.size())
                        .first(page == 0)
                        .last(page >= totalPages - 1)
                        .build())
                .totalElements(totalElements)
                .totalPages(totalPages)
                .build();
    }
}
