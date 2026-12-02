package com.luckybox.controller;

import com.luckybox.pojo.dto.Result;
import com.luckybox.pojo.entity.LuckyBoxCard;
import com.luckybox.service.ILuckyBoxCardService;
import lombok.RequiredArgsConstructor;
import org.redisson.api.redisnode.RedisSlave;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import java.util.List;

@RestController
@RequestMapping("/box-card")
@RequiredArgsConstructor
public class LuckyBoxCardController {
    private final ILuckyBoxCardService luckyBoxCardService;

    /**
     * 单独添加
     * @param luckyBoxCard
     * @return
     */
    @PostMapping
    public Result create(@RequestBody LuckyBoxCard luckyBoxCard) {
        return luckyBoxCardService.create(luckyBoxCard);
    }

    /**
     * 给1个盲盒添加
     * @param list
     * @return
     */
    @PostMapping("/batch")
    public Result createBatch(@RequestBody List<LuckyBoxCard> list) {
        return luckyBoxCardService.createBatch(list);
    }

    /**
     *单独删除盲盒卡片
     * @param id
     */
    @DeleteMapping("/{id}")
    public Result remove(@PathVariable("id") Long id) {
        return luckyBoxCardService.delete(id);
    }

    @DeleteMapping("/batch")
    public Result batchRemove(List<Long> ids) {
        return luckyBoxCardService.batchDelete(ids);
    }

    @GetMapping("/{id}")
    public Result get(@PathVariable("id") Long id) {
        return luckyBoxCardService.get(id);
    }
    /**
     * 查询所有，分页
     * @return
     */
    @GetMapping("/page")
    public Result getList() {
        return luckyBoxCardService.getList();
    }
}
