package nnnmc.seanet.controller.randomrate.impl;

import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.HashMap;
import java.util.Map;

import org.onosproject.net.config.ConfigFactory;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.config.Config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Iterator;
import java.util.Set;

import nnnmc.seanet.controller.randomrate.RateEntry;

/**
 * 多路径配置类
 */
public class RateConfig  extends Config<ApplicationId> {

    private static final String URI = "uri";
    private static final String RATE = "rate";
    private static final String ISRFLAG = "isRflag";

    /**
     * 日志
     */
    private static final Logger log = LoggerFactory.getLogger(RateConfig.class);

    public static final int RATE_DEFAULT = 0;

    /**
     * 逗号<code>,</code>
     */
    public static final String COMMA = ",";

    /**
     * 等号<code>=</code>
     */
    public static final String EQUAL = "=";


    public synchronized Map<DeviceId,RateEntry> getAll() {
        Map<DeviceId,RateEntry> rates = new HashMap<>();
        array.forEach(rateEntry -> {
            try {
                DeviceId deviceId= DeviceId.deviceId(rateEntry.path(URI).asText());
                String rate = rateEntry.path(RATE).asText();
                boolean isRflag =  rateEntry.path(ISRFLAG).asBoolean();
                RateEntry rateEntry1 = new RateEntry(Integer.parseInt(rate),isRflag);
                rates.put(deviceId,rateEntry1);

            } catch (IllegalArgumentException e) {
                log.error(e.getMessage(), e);
            }
        });
        return rates;
    }


    /**
     * 设置丢包率，会持久化
     *
     * @param deviceId      设备ID
     * @param topoWeight    丢包率设置，格式：50，代表50%丢包率
     */
    public synchronized void add(DeviceId deviceId, String rate, boolean isRflag) {
        if((rate==null)||deviceId==null){
            return;
        }

        del(deviceId, rate);

        ObjectNode node = array.addObject();

        node.put(URI, deviceId.toString());
        node.put(RATE, rate);
        node.put(ISRFLAG, isRflag);
    }

    /**
     * 获取丢包率，如果没配置过，则返回默认值
     *
     * @return  丢包率，如果不存在返回0
     */
//    public static int getAll() {
//        Versioned<int> val = deviceRateMap.get(deviceId);
//        if (Objects.nonNull(val)) {
//            return val.value();
//        }
//        return RATE_DEFAULT;
//    }

    public synchronized void del(DeviceId deviceId, String rate) {
        Iterator<JsonNode> it = array.iterator();
        while (it.hasNext()) {
            JsonNode node = it.next();
            if (node.path(URI).asText().equals(deviceId.toString())) {
                it.remove();
                break;
            }
        }
    }

}
