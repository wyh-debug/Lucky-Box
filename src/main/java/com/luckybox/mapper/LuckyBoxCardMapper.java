package com.luckybox.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.luckybox.pojo.entity.LuckyBoxCard;
import com.luckybox.pojo.vo.LuckyBoxCardItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface LuckyBoxCardMapper extends BaseMapper<LuckyBoxCard> {
    @Select("select exists(select 1 from lucky_box_card where lucky_box_id = #{id})")
    boolean existBox(@Param("id") Long id);

    @Select("select exists(select 1 from lucky_box_card where card_id = #{id})")
    boolean existCard(@Param("id") Long id);

    int deduct(@Param("id") Long id, @Param("count") int count);

    int batchDisable(@Param("list") List<Long> ids);

    LuckyBoxCardItemVO getVO(@Param("id") Long id);

    List<LuckyBoxCardItemVO> geBatchVO();
}
