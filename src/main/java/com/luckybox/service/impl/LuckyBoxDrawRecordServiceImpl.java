package com.luckybox.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.luckybox.constant.RedisConstants;
import com.luckybox.constant.SystemConstants;
import com.luckybox.mapper.*;
import com.luckybox.pojo.dto.CardDTO;
import com.luckybox.pojo.dto.ProductSnapshotDTO;
import com.luckybox.pojo.dto.Result;
import com.luckybox.pojo.entity.*;
import com.luckybox.service.ILuckyBoxDrawRecordService;
import com.luckybox.service.IProductOrderService;
import com.luckybox.utils.CacheClient;
import com.luckybox.utils.UserHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.TimeUnit;


@Service
@RequiredArgsConstructor
@Slf4j
public class LuckyBoxDrawRecordServiceImpl extends ServiceImpl<LuckyBoxDrawRecordMapper, LuckyBoxDrawRecord> implements ILuckyBoxDrawRecordService {
    private final LuckyBoxProductMapper luckyBoxProductMapper;
    private final CacheClient cacheClient;
    private final ProductSkuMapper productSkuMapper;
    private final ProductMapper productMapper;
    private final IProductOrderService productOrderService;
    private final LuckyBoxMapper luckyBoxMapper;
    private final LuckyBoxCardMapper luckyBoxCardMapper;
    private final CardMapper cardMapper;
    private final LuckyBoxDrawRecordMapper luckyBoxDrawRecordMapper;
    private final UserCardMapper userCardMapper;

    /**
     * 记录id
     *
     * @param id
     */
    @Override
    @Transactional
    public Result create(Long id) throws Exception {
//        盲盒抽奖
//        查询盲盒规则（status = 0）
        LuckyBoxDrawRecord luckyBoxDrawRecord = this.getOne(new LambdaQueryWrapper<LuckyBoxDrawRecord>().eq(LuckyBoxDrawRecord::getId, id).eq(LuckyBoxDrawRecord::getStatus, SystemConstants.ENABLE));
        if (luckyBoxDrawRecord == null) {
            return Result.fail("无抽奖");
        }
        LuckyBox luckyBox = luckyBoxMapper.selectBox(luckyBoxDrawRecord.getLuckyBoxId());
        if(Objects.equals(luckyBox.getStatus(), SystemConstants.DISABLE)) {
            return Result.fail("该盲盒无法抽奖");
        }
        if (Objects.equals(luckyBox.getStatus(), SystemConstants.DISABLE)) {
            return Result.fail("该盲盒已下架");
        }
        //不管是不是卡片，都要进行商品抽奖
        LuckyBoxCard cardWinner = null;
        if (luckyBox.getBoxType() == SystemConstants.BOX_TYPE_CARD) {
            List<LuckyBoxCard> luckyBoxCards = luckyBoxCardMapper.selectList(new LambdaQueryWrapper<LuckyBoxCard>().eq(LuckyBoxCard::getLuckyBoxId, luckyBoxDrawRecord.getLuckyBoxId()).eq(LuckyBoxCard::getStatus, SystemConstants.ENABLE));
            if (luckyBoxCards.isEmpty()) {
                return Result.fail("无法抽奖，请申请退款");
            }
            //过滤保底
            List<LuckyBoxCard> luckyBoxCardsFilter = luckyBoxCards.stream().filter(i -> i.getStock() == null).toList();
            BigDecimal cardTotal = luckyBoxCardsFilter.stream().map(LuckyBoxCard::getProbabilityOverride).reduce(BigDecimal.ZERO, BigDecimal::add);
            if(cardTotal.compareTo(BigDecimal.ONE) != 0) {
                luckyBoxMapper.update(new LambdaUpdateWrapper<LuckyBox>().eq(LuckyBox::getId, luckyBox.getId()).set(LuckyBox::getStatus, SystemConstants.DISABLE));
                return Result.fail("盲盒无法抽奖");
            }
            BigDecimal cardRandom = RandomUtil.randomBigDecimal(BigDecimal.ZERO, BigDecimal.ONE);
            BigDecimal cardCalculation = BigDecimal.ZERO;

            for(LuckyBoxCard l : luckyBoxCardsFilter) {
                cardCalculation = cardCalculation.add(l.getProbabilityOverride());
                if(cardRandom.compareTo(cardCalculation) < 0) {
                    cardWinner = l;
                    break;
                }
            }
            LuckyBoxCard defaultCard =  luckyBoxCards.stream().filter(i -> i.getStock() == null).toList().getFirst();
            if(cardWinner == null) {
                //用保底卡片
                cardWinner = defaultCard;
            }
            //抽中cardWinner减库存
            int deduct = luckyBoxCardMapper.deduct(cardWinner.getId(), 1);
            if(deduct <= 0) {
                //无库存，用保底卡片
                cardWinner = defaultCard;
            }
            CardDTO card = cacheClient.cacheNullValue(
              RedisConstants.CACHE_CARD_KEY,  cardWinner.getCardId(), CardDTO.class,
                    RedisConstants.CACHE_CARD_TTL, TimeUnit.MINUTES, cardMapper::getCard
            );

            if(card == null) {
                return Result.fail("卡片不存在");
            }
            List<Map<String, Object>> cardsDraw = new ArrayList<>();
            cardsDraw.add(BeanUtil.beanToMap(card));
            //记录添加快照
            luckyBoxDrawRecord.setCardsDrawn(cardsDraw);
            //抽中卡片，存入个人用户，
            UserCard userCard = new UserCard();
            userCard.setCardId(cardWinner.getCardId());
            userCard.setUserId(UserHolder.getUser().getId());
            userCard.setCount(1);
            userCardMapper.insert(userCard);

        }
        List<LuckyBoxProduct> luckyBoxProducts = luckyBoxProductMapper.selectList(new LambdaQueryWrapper<LuckyBoxProduct>().eq(LuckyBoxProduct::getLuckyBoxId, luckyBoxDrawRecord.getLuckyBoxId()).eq(LuckyBoxProduct::getStatus, SystemConstants.ENABLE));
        if (luckyBoxProducts.isEmpty()) {
            return Result.fail("无法抽奖，请申请退款");
        }

        //概率不能变
        BigDecimal total = luckyBoxProducts.stream().map(LuckyBoxProduct::getProbability).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(BigDecimal.ONE) != 0) {
            luckyBoxMapper.update(new LambdaUpdateWrapper<LuckyBox>().set(LuckyBox::getStatus, SystemConstants.DISABLE).eq(LuckyBox::getId, luckyBoxDrawRecord.getLuckyBoxId()));
            return Result.fail("盲盒无法抽奖");
        }


        BigDecimal calculation = BigDecimal.ZERO;
        BigDecimal random = RandomUtil.randomBigDecimal(BigDecimal.ZERO, BigDecimal.ONE);
        LuckyBoxProduct winner = null;
        for (LuckyBoxProduct l : luckyBoxProducts) {
            calculation = calculation.add(l.getProbability());
            if (random.compareTo(calculation) < 0) {
                winner = l;
                break;
            }
        }
        if (winner == null) {
            winner = luckyBoxProducts.stream().filter(i -> i.getStock() == null).toList().getFirst();
        }
        ProductSku productSku = productSkuMapper.selectById(winner.getProductSkuId());
        if (productSku == null) {
            return Result.fail("商品不存在");
        }
        if (winner.getStock() != null) {
            // 这里的 ID 必须是 winner.getId()，不是 productSku.getId()！
            boolean affected = luckyBoxProductMapper.deductStock(winner.getId(), 1);
            if (!affected) {
                // 并发下被抢空，尝试降级给保底
                List<LuckyBoxProduct> fallbacks = luckyBoxProducts.stream().filter(i -> i.getStock() == null).toList();
                //  切换给保底
                winner = fallbacks.getFirst();
            }
        }
//防止数据不一致，再次查询数据库
        productSku = productSkuMapper.selectById(winner.getProductSkuId());

//        生成快照
//        缓存获取product
        Product product = cacheClient.handleCacheBreakDown(RedisConstants.CACHE_PRODUCT_KEY, productSku.getProductId(), Product.class, productMapper::selectById);
        log.info(product.toString());
        ProductSnapshotDTO productSnapshotDTO = BeanUtil.copyProperties(productSku, ProductSnapshotDTO.class);
        productSnapshotDTO.setName(product.getName());
        productSnapshotDTO.setBrand(product.getBrand());
        productSnapshotDTO.setAttributes(product.getAttributes());
        productSnapshotDTO.setQualityType(product.getQualityType());
        log.info(productSnapshotDTO.toString());
        Map<String, Object> stringObjectMap = BeanUtil.beanToMap(productSnapshotDTO);
        log.info(stringObjectMap.toString());
        luckyBoxDrawRecord.setWinningProductSkuId(winner.getProductSkuId());
        luckyBoxDrawRecord.setWinningProductSnapshot(stringObjectMap);
        luckyBoxDrawRecord.setStatus(SystemConstants.DISABLE);

        //关联发货单，创建一下订单
        Long orderId = productOrderService.addOrder(luckyBoxDrawRecord.getId(), winner.getProductSkuId(), luckyBoxDrawRecord.getAddressId(), 1);

        luckyBoxDrawRecord.setProductOrderId(orderId);
        luckyBoxDrawRecordMapper.updateById(luckyBoxDrawRecord);
        boolean suc2 = this.updateById(luckyBoxDrawRecord);
        if (!suc2) {
            return Result.fail("添加失败");
        }
        return Result.ok(orderId);
    }


}
