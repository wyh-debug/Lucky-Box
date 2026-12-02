package com.luckybox.pojo.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Accessors(chain = true)
@TableName("lucky_box_card")
public class LuckyBoxCard implements Serializable {
    @Serial
    private static final long serialVersionUID = 12L;

    @TableId(type = IdType.AUTO)
    private Long id;
    // 创建时间
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;
    // 更新时间
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    // 创建人ID
    @TableField(fill = FieldFill.INSERT)
    private Long creatorId;
    // 更新人ID
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateId;

    // 盲盒ID
    private Long luckyBoxId;
    // 卡片ID
    private Long cardId;
    // 覆盖卡片默认概率
    private BigDecimal probabilityOverride;
    private Integer status = 0;
    private Long stock;
}