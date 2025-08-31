package nnnmc.seanet.idp.cache;


import nnnmc.seanet.idp.consts.PropertyConst;
import org.onlab.packet.IpAddress;
import java.time.LocalDateTime;
import java.util.Map;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowTableIndexService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;


/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class IdpResolveResultObject {
    private final Logger log = LoggerFactory.getLogger(getClass());
    /**
     * 从解析查询回来的ip
     */
    private IpAddress ipAddress;
    /**
     * 用于判断是否执行本次更新操作
     */
    private LocalDateTime cacheTime;
    /**
     * 最新的命中时间,长时间没有命中则会删除
     */
    private LocalDateTime hitTime;
    /**
     * 命中次数
     */
    private AtomicInteger counter = new AtomicInteger(0);
    /**
     * seaId 不应该变化
     */
    private final String seaId;
    private final Map<DeviceId,Integer> TABLE30_INDEX_MAP = new ConcurrentHashMap();
    public  IdpResolveResultObject(String seaId, IpAddress ipAddress){
        this.ipAddress = ipAddress;
        this.seaId = seaId;
        this.cacheTime = LocalDateTime.now();
        this.hitTime = LocalDateTime.now();

    }

    public void flush(IpAddress ipAddress){
        this.cacheTime = LocalDateTime.now();
        this.ipAddress=ipAddress;
    }
    public void flush(){
        this.cacheTime = LocalDateTime.now();
    }

    public void hit(){
        counter.incrementAndGet();
        this.hitTime = LocalDateTime.now();
        this.flush();
    }

    public String getSeaId() {
        return seaId;
    }

    public IpAddress getIpAddress() {
        return ipAddress;

    }

    public void reSetCounter() {
        this.counter = new AtomicInteger(0);
    }
    public int getCounter(){
        return this.counter.get();
    }

    public LocalDateTime getCacheTime() {
        return cacheTime;
    }

    public LocalDateTime getHitTime() {
        return hitTime;
    }

    public synchronized Integer getIndex(DeviceId deviceId, FlowTableIndexService flowTableIndexService){
        if (TABLE30_INDEX_MAP.containsKey(deviceId)){
            return TABLE30_INDEX_MAP.get(deviceId);
        }
        int index = (int)flowTableIndexService.getNextAvaliableIndex(deviceId, PropertyConst.IP_CHANGE_TABLE_ID,PropertyConst.TABLE30_IDP_INDEX_OFFSET,PropertyConst.TABLE30_IDP_INDEX_OFFSET_MAX);
        TABLE30_INDEX_MAP.put(deviceId, index);
        log.info("device:{} seaId:{} get index:{}",deviceId,seaId,index);
        return index;
    }
}
