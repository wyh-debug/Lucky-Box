package com.luckybox.constant;

public class RedisConstants {
    public static final String LOGIN_CODE_KEY = "login:code:";
    public static final Long LOGIN_CODE_TTL = 2L;
    public static final String LOGIN_TOKEN_KEY = "login:token:";
    public static final Long LOGIN_TOKEN_TTL = 36000L;
    public static final String CACHE_PRODUCT_KEY = "cache:product:";
    public static final Long CACHE_PRODUCT_TTL = 36000L;
    public static final Long CACHE_PRODUCT_EXP = 1440L;
    public static final String PRODUCT_LOCK_KEY = "product:lock:";
    public static final String PRODUCT_SKU_KEY = "product:sku:";
    public static final Long PRODUCT_SKU_TTL = 36000L;
    public static final Long PRODUCT_SKU_EXP = 1440L;
    public static final String PRODUCT_SALE_KEY = "product:sale:";
    public static final String LOCK_ORDER_KEY = "lock:order:";
    public static final String CACHE_BOX_KEY = "cache:box:";
    public static final Long CACHE_BOX_TTL = 36000L;
    public static final Long CACHE_BOX_EXP = 1440L;
    public static final String BOX_LOCK_KEY = "box:lock:";
    public static final String BOX_ID_LOCK_KEY = "boxId:lock:";
    public static final String CACHE_CARD_KEY = "cache:card:";
    public static final Long CACHE_CARD_TTL = 36000L;
    public static final String LOCK_CARD_KEY = "lock:card:";
    public static final String LOCK_PRODUCT_STOCK = "lock:product:stock:";
    public static final String LOCK_BOX_PRODUCT_STOCK = "lock:box:product:stock:";
}
