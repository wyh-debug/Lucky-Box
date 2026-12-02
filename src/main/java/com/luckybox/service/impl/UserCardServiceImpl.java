package com.luckybox.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.luckybox.mapper.UserCardMapper;
import com.luckybox.pojo.entity.UserCard;
import com.luckybox.service.IUserCardService;
import org.springframework.stereotype.Service;

@Service
public class UserCardServiceImpl extends ServiceImpl<UserCardMapper, UserCard> implements IUserCardService {
}
