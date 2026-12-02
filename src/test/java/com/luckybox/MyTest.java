package com.luckybox;

import com.luckybox.constant.RedisConstants;
import com.luckybox.mapper.ProductSkuMapper;
import com.luckybox.pojo.entity.ProductSku;
import com.luckybox.pojo.entity.User;
import com.luckybox.service.IAuthService;
import com.luckybox.service.IProductSkuService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@SpringBootTest
public class MyTest {
    @Resource
    private IAuthService authService;
    @Resource
    private BCryptPasswordEncoder bCryptPasswordEncoder;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private IProductSkuService productSkuService;
    @Test
    void createAdmin() {
        User user = new User();
        user.setNickname("admin");
        user.setPhone("15789788978");
        user.setRole("ADMIN");
        user.setPassword(bCryptPasswordEncoder.encode("wyh1234"));
        authService.save(user);
    }
    @Test
    void cs() {
        //key时间戳

        LocalDateTime n = LocalDateTime.now();
        String format = n.format(DateTimeFormatter.ofPattern("yyyy:MM:dd"));
        String f = String.valueOf(n.getNano());
        String ff = format + ":" + f;
        System.out.println(format);
        System.out.println(ff);
    }
    //加载库存
    @Test
    void stockCache() {
        List<ProductSku> list = productSkuService.list();
        for(ProductSku p : list) {
            stringRedisTemplate.opsForValue().set(RedisConstants.LOCK_PRODUCT_STOCK + p.getId(), String.valueOf(p.getStock()));

        }

    }
}
