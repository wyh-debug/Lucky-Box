package com.luckybox.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.luckybox.constant.SystemConstants;
import com.luckybox.mapper.CardMapper;
import com.luckybox.mapper.LuckyBoxCardMapper;
import com.luckybox.mapper.LuckyBoxMapper;
import com.luckybox.pojo.dto.Result;
import com.luckybox.pojo.entity.Card;
import com.luckybox.pojo.entity.LuckyBox;
import com.luckybox.pojo.entity.LuckyBoxCard;
import com.luckybox.pojo.vo.LuckyBoxCardItemVO;
import com.luckybox.service.ILuckyBoxCardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LuckyBoxCardServiceImpl extends ServiceImpl<LuckyBoxCardMapper, LuckyBoxCard> implements ILuckyBoxCardService {
    private final LuckyBoxMapper luckyBoxMapper;
    private final CardMapper cardMapper;
    private final LuckyBoxCardMapper luckyBoxCardMapper;

    @Override
    @Transactional
    public Result create(LuckyBoxCard luckyBoxCard) {
        if(luckyBoxCard.getProbabilityOverride().compareTo(BigDecimal.ONE) > 0) {
            return Result.fail("概率大于1，添加失败");
        }
        LuckyBox luckyBox = luckyBoxMapper.selectById(luckyBoxCard.getLuckyBoxId());
        if(luckyBox == null) {
            return Result.fail("不含盲盒");
        }
        Card card = cardMapper.selectById(luckyBoxCard.getCardId());
        if(card == null) {
            return Result.fail("不含卡片");
        }
        if(card.getStock() != null && luckyBoxCard.getStock() == null) {
            return Result.fail("库存不足");
        }
        //判断卡片是否有足够的库存
        if(card.getStock() != null) {
            int infect = cardMapper.deduct(luckyBoxCard.getCardId(), luckyBoxCard.getStock());
            if(infect == 0) {
                return Result.fail("库存不足");
            }
        }

        if(luckyBoxCard.getProbabilityOverride() == null) {
            luckyBoxCard.setProbabilityOverride(card.getProbability());
        }
        this.updateById(luckyBoxCard);
        //获取当前魔盒的所有卡片规则,检查是否有保底card，没有禁用盲盒
        List<LuckyBoxCard> list = this.list(new LambdaQueryWrapper<LuckyBoxCard>()
                .eq(LuckyBoxCard::getLuckyBoxId, luckyBoxCard.getLuckyBoxId())
                .eq(LuckyBoxCard::getStatus, SystemConstants.ENABLE));
        boolean hasDefault = list.stream().anyMatch(i -> i.getStock() == null);
        //没有保底商品，禁用盲盒
        if(!hasDefault) {
            luckyBoxMapper.update(new LambdaUpdateWrapper<LuckyBox>().set(LuckyBox::getStatus, SystemConstants.DISABLE));
        }
        //除去保底商品
        BigDecimal total = list.stream().filter(i -> i.getStock() != null)
                .map(LuckyBoxCard::getProbabilityOverride).reduce(BigDecimal.ZERO, BigDecimal::add);
        if(total.add(luckyBoxCard.getProbabilityOverride()).compareTo(BigDecimal.ONE) > 0) {
            return Result.fail("概率过大，添加失败");
        }
        if(total.add(luckyBoxCard.getProbabilityOverride()).compareTo(BigDecimal.ONE) < 0) {
            //小于0禁用，不能抽奖
            luckyBox.setStatus(SystemConstants.DISABLE);
            luckyBoxMapper.updateById(luckyBox);
        }
        this.save(luckyBoxCard);
        return Result.ok();
    }

    @Transactional
    @Override
    public Result createBatch(List<LuckyBoxCard> list) {
        LuckyBox luckyBox = luckyBoxMapper.selectById(list.getFirst().getLuckyBoxId());
        if(luckyBox == null) {
            return Result.fail("盲盒不存在");
        }
        Set<Long> cardIds = list.stream().map(LuckyBoxCard::getCardId).collect(Collectors.toSet());
        List<Card> cards = cardMapper.selectBatchIds(cardIds);
        if(cards.size() < cardIds.size()) {
            return Result.fail("卡片不存在");
        }
        boolean hasDefault1 = cards.stream().anyMatch(i -> i.getStock() == null);

        //判断是否有默认，没有禁用盲盒
        List<LuckyBoxCard> ori = this.list(new LambdaQueryWrapper<LuckyBoxCard>()
                .eq(LuckyBoxCard::getLuckyBoxId, luckyBox.getId())
                .eq(LuckyBoxCard::getStatus, SystemConstants.ENABLE));
        boolean hasDefault2 = ori.stream().anyMatch(i -> i.getStock() == null);
        if(!hasDefault1 && !hasDefault2) {
            luckyBoxMapper.update(new LambdaUpdateWrapper<LuckyBox>().set(LuckyBox::getStatus, SystemConstants.DISABLE).eq(LuckyBox::getId, luckyBox.getId()));
        }
        //找到添加的所有无限card
        Map<Long, Card> cardMap = cards.stream().filter(i -> i.getStock() == null).collect(Collectors.toMap(Card::getId, Function.identity()));

        //判断卡片是有库存,如果card是无限的直接过滤不需要更新数据库
        List<LuckyBoxCard> luckyBoxCardsSql = list.stream().filter(i -> !cardMap.containsKey(i.getCardId())).toList();

        //不是无限库存，但是当了默认卡片
        for(LuckyBoxCard i : luckyBoxCardsSql) {
            if(i.getStock() == null) {
                return Result.fail("库存不足");
            }
        }

        //修改数据库
        cardMapper.batchDeduct(luckyBoxCardsSql);

        Map<Long, Card> cardById = cards.stream().collect(Collectors.toMap(Card::getId, Function.identity()));
        //重新设置概率，无限库存不需要争概率
        list.forEach(i -> {
            i.setProbabilityOverride(i.getProbabilityOverride() == null ? cardById.get(i.getCardId()).getProbability() : i.getProbabilityOverride());
        });
         //新添加的total
        BigDecimal addTotal = list.stream().filter(i -> i.getStock() != null).map(LuckyBoxCard::getProbabilityOverride).reduce(BigDecimal.ZERO, BigDecimal::add);
        //原本的
        List<LuckyBoxCard> oriLuckyBoxCards = this.list(new LambdaQueryWrapper<LuckyBoxCard>().eq(LuckyBoxCard::getLuckyBoxId, luckyBox.getId()));
        BigDecimal total = oriLuckyBoxCards.stream().filter(i -> i.getStock() != null).map(LuckyBoxCard::getProbabilityOverride).reduce(addTotal, BigDecimal::add);
        if(total.compareTo(BigDecimal.ONE) > 0) {
            return Result.fail("概率过大");
        }
        if(total.compareTo(BigDecimal.ONE) < 0) {
            //不满1无法抽奖，禁用盲盒
            luckyBox.setStatus(SystemConstants.DISABLE);
            luckyBoxMapper.updateById(luckyBox);
        }
        this.saveBatch(list);
        return Result.ok();
    }

    /**
     * 假删除，禁用
     * @param id
     * @return
     */

    @Override
    @Transactional
    public Result delete(Long id) {
        LuckyBoxCard boxCard = this.getById(id);
        if(boxCard == null) {
            return Result.fail("不存在，无法删除");
        }
        boxCard.setStatus(SystemConstants.DISABLE);
        luckyBoxMapper.update(new LambdaUpdateWrapper<LuckyBox>().eq(LuckyBox::getId, boxCard.getLuckyBoxId()).set(LuckyBox::getStatus, SystemConstants.DISABLE));
        this.updateById(boxCard);
        return Result.ok();
    }

    @Override
    @Transactional
    public Result batchDelete(List<Long> ids) {
        int count = luckyBoxCardMapper.batchDisable(ids);
        if(count != ids.size()) {
            return Result.fail("删除失败");
        }
        return Result.ok();
    }

    @Override
    public Result get(Long id) {
        LuckyBoxCardItemVO vo = luckyBoxCardMapper.getVO(id);
        return Result.ok(vo);
    }

    @Override
    public Result getList() {
        luckyBoxCardMapper.geBatchVO();
        return null;
    }


}
