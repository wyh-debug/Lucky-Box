package com.luckybox.listener;

import cn.hutool.json.JSONUtil;
import com.luckybox.constant.MqConstants;
import com.luckybox.constant.RedisConstants;
import com.luckybox.constant.SystemConstants;
import com.luckybox.mapper.*;
import com.luckybox.pojo.dto.OrderMessage;
import com.luckybox.pojo.entity.BaseOrder;
import com.luckybox.pojo.entity.ProductOrder;
import com.luckybox.utils.UserHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderListener {
    private final ProductSkuMapper productSkuMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final AddressMapper addressMapper;
    private final BaseOrderMapper baseOrderMapper;
    private final ProductOrderMapper productOrderMapper;
    private final LuckyBoxProductMapper luckyBoxProductMapper;
    /**
     * 调用数据库，创建订单
     * @param msg
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MqConstants.ORDER_PRODUCT_INSERT_QUEUE, durable = "true"),
            exchange = @Exchange(value = MqConstants.ORDER_TOPIC_EXCHANGE, type = ExchangeTypes.TOPIC),
            key = MqConstants.ORDER_PRODUCT_INSERT_KEY
    ))
    @Transactional
    public void handleOrderProductCreate(OrderMessage msg) {

        //数据库，库存减
        boolean suc = productSkuMapper.deductStock(msg.getSkuId(), msg.getCount());
        BaseOrder existOrder = baseOrderMapper.selectById(msg.getOrderId());
        if(existOrder != null) {
            log.info("订单号重复");
            return;
        }
        //失败redis回调
        if(!suc) {
            stringRedisTemplate.opsForValue().increment(RedisConstants.LOCK_PRODUCT_STOCK + msg.getSkuId());
            log.error("库存扣减失败，订单号: {}", msg.getOrderId());


            // ⭐ 核心：这里不能 return，也不能 insert！必须直接抛出异常让事务回滚，
            // 并且如果是死信队列策略，这里抛异常后消息会进死信，不会死循环。
            throw new RuntimeException("库存不足，订单创建失败");
        }
        //创建订单
        BaseOrder baseOrder = new BaseOrder();
        baseOrder.setId(msg.getOrderId());
        baseOrder.setAddress(JSONUtil.toJsonStr(addressMapper.selectById(msg.getAddressId())));
        baseOrder.setCreatorId(msg.getUserId());
        baseOrder.setUpdateId(msg.getUserId());
        baseOrder.setRemark(msg.getRemark() == null ? "" : msg.getRemark());
        baseOrder.setType(SystemConstants.ORDER_TYPE_PRODUCT);
        baseOrder.setStatus(0);
        baseOrderMapper.insert(baseOrder);
        //创建子订单
        ProductOrder productOrder = new ProductOrder();
        productOrder.setId(msg.getOrderId());
        productOrder.setProductSkuId(msg.getSkuId());
        productOrder.setCount(msg.getCount());
        productOrderMapper.insert(productOrder);
    }

}
