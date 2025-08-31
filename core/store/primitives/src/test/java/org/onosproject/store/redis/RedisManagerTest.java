package org.onosproject.store.redis;

import org.junit.Test;
import org.redisson.Redisson;
import org.redisson.api.RMap;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;

public class RedisManagerTest {

    @Test
    public void test(){
        Config config = new Config();
        config.useSingleServer().setAddress("redis://192.168.150.92:6379");
        RedissonClient redissonClient = Redisson.create(config);
        System.out.println(redissonClient.toString());
        RMap<Object, Object> rMap = redissonClient.getMap("abc");
        rMap.put("abcd","1234");
    }
}
