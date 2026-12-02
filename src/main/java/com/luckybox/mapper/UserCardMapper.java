package com.luckybox.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.luckybox.pojo.entity.UserCard;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserCardMapper extends BaseMapper<UserCard> {
    @Select("select exists(select 1 from user_card where card_id = #{id})")
    boolean existCard(@Param("id") Long id);
}
