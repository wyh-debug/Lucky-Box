package com.luckybox.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LuckyBoxCardsVO {
    private Long luckyBoxId;
    //盲盒名称
    private String name;
    private List<LuckyBoxCardItemVO> list;
}
