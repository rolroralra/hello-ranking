package com.kakaopaysec.ranking.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class RandomizeRequest {

    @NotBlank(message = "targetTag는 필수입니다")
    private String targetTag; // all, popular, rising, falling, volume

    @NotNull(message = "count는 필수입니다")
    @Min(value = 1, message = "count는 1 이상이어야 합니다")
    private Integer count; // 변경할 종목 수
}
