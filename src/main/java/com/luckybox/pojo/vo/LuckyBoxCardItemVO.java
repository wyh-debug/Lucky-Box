package com.luckybox.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LuckyBoxCardItemVO {
    private Long id;
    // 盲盒ID
    private Long luckyBoxId;
    private String luckyBoxName;
    // 卡片ID
    private Long cardId;
    private String cardName;
    // 覆盖卡片默认概率
    private BigDecimal probabilityOverride;
    private Integer status = 0;
    private Long stock;
}
