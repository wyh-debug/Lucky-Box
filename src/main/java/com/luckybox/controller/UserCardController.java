package com.luckybox.controller;

import com.luckybox.pojo.dto.Result;
import com.luckybox.service.IUserCardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user-card")
@RequiredArgsConstructor
public class UserCardController {
    private final IUserCardService userCardService;

}
