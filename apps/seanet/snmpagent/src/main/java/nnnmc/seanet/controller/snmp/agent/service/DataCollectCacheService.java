package nnnmc.seanet.controller.snmp.agent.service;

import nnnmc.seanet.controller.snmp.agent.bean.AppConfig;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.pof.FlowRuleType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.StreamSupport;

/**
 * 数据收集缓存服务
 *
 * @date 2023年3月20日
 * @author luliangwei
 */
public class DataCollectCacheService {
    private final static Logger LOGGER = LoggerFactory.getLogger(DataCollectCacheService.class);

    private final DeviceService deviceService;
    private final FlowRuleService flowRuleService;

    //用于计算packetIn速率（pps）
    private static AtomicLong packetInCount = new AtomicLong(0);
    private static AtomicLong packetInCurTime = new AtomicLong(System.currentTimeMillis());
    private static AtomicLong packetInLastTime = new AtomicLong(System.currentTimeMillis());

    //用于计算packetOut速率（pps）
    private static AtomicLong packetOutCount = new AtomicLong(0);
    private static AtomicLong packetOutCurTime = new AtomicLong(System.currentTimeMillis());
    private static AtomicLong packetOutLastTime = new AtomicLong(System.currentTimeMillis());

    //用于计算flowMod速率（pps）
    private static AtomicLong flowModCount = new AtomicLong(0);
    private static AtomicLong flowModCurTime = new AtomicLong(System.currentTimeMillis());
    private static AtomicLong flowModLastTime = new AtomicLong(System.currentTimeMillis());

    /**
     * 统计下发的flow rule总数: <设备ID，设备上的flowRule数量>
     */
    private static Map<DeviceId, Long> flowRuleCountCache = new ConcurrentHashMap<>();

    /**
     * 缓存flow table总数：<设备ID，设备上的table总数>
     */
    private static Map<DeviceId, Long> flowTableCountCache = new ConcurrentHashMap<>();

    public DataCollectCacheService(DeviceService deviceService, FlowRuleService flowRuleService) {
        this.deviceService = deviceService;
        this.flowRuleService = flowRuleService;
    }

    /**
     * 收到FLOW_MOD事件，执行一次添加操作
     * @param curTime      当前时间
     */
    public void addFlowModCount(long curTime) {
        flowModCount.incrementAndGet();
        flowModCurTime.set(curTime);
    }

    /**
     * 重置flowModCount计数信息，用于计算flowMod速率
     */
    public void resetFlowModCount() {
        flowModCount.set(0);
        flowModLastTime.set(flowModCurTime.get());
    }

    /**
     * 收到packetIn，计数+1
     *
     * @param curTime   当前时间
     */
    public void addPacketInCount(long curTime) {
        packetInCount.incrementAndGet();
        packetInCurTime.set(curTime);
    }

    /**
     * 重置packetInCount计数器，用于计算packetIn速率
     */
    public void resetPacketInCount() {
        packetInCount.set(0);
        packetInLastTime.set(packetInCurTime.get());
    }

    /**
     * 收到packetOut，计数+1
     * @param curTime   当前时间
     */
    public void addPacketOutCount(long curTime) {
        packetOutCount.incrementAndGet();
        packetOutCurTime.set(curTime);
    }

    public void resetPacketOutCount() {
        packetOutCount.set(0);
        packetOutLastTime.set(packetOutCurTime.get());
    }

    /**
     * flow rule收到添加删除事件，重新查询后更新缓存计数
     *
     * @param deviceId  设备ID
     */
    public void changeFlowRuleCount(DeviceId deviceId) {
        flowRuleCountCache.compute(deviceId, (id, count)->{
            long ret = StreamSupport.stream(flowRuleService.getFlowEntries(deviceId).spliterator(), false)
                    .filter(entry -> entry.type() == FlowRuleType.FLOW_MOD).count();

            if (deviceService.getDevice(deviceId).nodeType().equals(Device.NodeType.LITTLE_NODE)) {
                return AppConfig.getLittleNodeFixEntryNum() + ret;
            } else {
                return ret;
            }
        });
        LOGGER.debug("flow rule num is: {}, deviceId({})", Objects.isNull(flowRuleCountCache.get(deviceId)) ? 0 : flowRuleCountCache.get(deviceId), deviceId);
    }

    /**
     * flow rule收到移除事件，缓存计数-1
     * @param deviceId  设备ID
     */
    public void decrementFlowModTotal(DeviceId deviceId) {
        flowRuleCountCache.computeIfPresent(deviceId, (id, count)-> count - 1);
        LOGGER.debug("flow rule num is: {} after sub, deviceId({})", Objects.isNull(flowRuleCountCache.get(deviceId)) ? 0 : flowRuleCountCache.get(deviceId), deviceId);
    }

    /**
     * 收到添加删除表事件，重新查询后更新缓存计数
     *
     * @param deviceId
     */
    public void changeFlowTableCount(DeviceId deviceId) {
        flowTableCountCache.compute(deviceId, (id, count) ->
                StreamSupport.stream(flowRuleService.getFlowEntries(id).spliterator(), false)
                .filter(entry -> entry.type() == FlowRuleType.TABLE_MOD).count());
        LOGGER.debug("flow table num is: {}, deviceId({})", Objects.isNull(flowTableCountCache.get(deviceId)) ? 0 : flowTableCountCache.get(deviceId), deviceId);
    }

    /**
     * 下发流表，count+1
     *
     * @param deviceId  设备
     */
    public void incrementFlowTableCount(DeviceId deviceId) {
        flowTableCountCache.compute(deviceId, (id, count) -> {
            if (Objects.isNull(count)) {
                return 1L;
            } else {
                return count + 1;
            }
        });
    }

    /**
     * 删除流表，count-1
     *
     * @param deviceId  设备ID
     */
    public void decrementFlowTableCount(DeviceId deviceId) {
        flowTableCountCache.computeIfPresent(deviceId, (id, count) -> count - 1);
    }

    /**
     * 获取设备的流表数
     *
     * @param deviceId  设备ID
     * @return  流表数
     */
    public int getFlowTableCount(DeviceId deviceId) {
        Long count = flowTableCountCache.get(deviceId);
        if (Objects.nonNull(count)) {
            return count.intValue();
        } else {
            return 0;
        }
    }


    /**
     * 获取下发的flow rule数量
     *
     * @return  count
     */
    public long getFlowRuleCount(DeviceId deviceId) {
        Long count = flowRuleCountCache.get(deviceId);
        return Objects.isNull(count) ? 0 : count.longValue();
    }

    /**
     * 设备上线后重置计数器，重新计数
     *
     * @param deviceId  设备ID
     */
    public void resetTableCount(DeviceId deviceId) {
        flowTableCountCache.computeIfPresent(deviceId, (id, count) -> 0L);
    }

    /**
     * 设备上线后重新计数，重置计数器
     *
     * @param deviceId  设备ID
     */
    public void restFlowRuleCount(DeviceId deviceId) {
        flowRuleCountCache.computeIfPresent(deviceId, (id ,count)-> {
            if (deviceService.getDevice(deviceId).nodeType().equals(Device.NodeType.LITTLE_NODE)) {
                return (long) AppConfig.getLittleNodeFixEntryNum();
            } else {
                return 0L;
            }
        });
    }

    /**
     * 获取packetIn速率
     *
     * @return  packetIn pps
     */
    public int getPacketInRate() {
        int rate = 0;
        try {
            if(packetInCurTime.get() == packetInLastTime.get()) {
                return 0;
            }
            rate = (int)((packetInCount.get()*1000L)/(packetInCurTime.get()-packetInLastTime.get()));
            resetPacketInCount();
        }catch(Exception e) {
            LOGGER.error(e.getMessage(),e);
        }
        return rate;
    }

    /**
     * 获取packetOut速率
     *
     * @return  packetOut pps
     */
    public int getPacketOutRate() {
        int rate = 0;
        try {
            if(packetOutCurTime.get() == packetOutLastTime.get()) {
                return 0;
            }
            rate = (int)((packetOutCount.get()*1000L)/(packetOutCurTime.get()-packetOutLastTime.get()));
            resetPacketOutCount();
        }catch(Exception e) {
            LOGGER.error(e.getMessage(),e);
        }
        return rate;
    }

    /**
     * 获取flow mod速率
     *
     * @return  flowMod pps
     */
    public int getFlowModRate() {
        int rate = 0;
        try {
            if(flowModCurTime.get() == flowModLastTime.get()) {
                return 0;
            }
            rate = (int)((flowModCount.get()*1000L)/(flowModCurTime.get()-flowModLastTime.get()));
            resetFlowModCount();
        }catch(Exception e) {
            LOGGER.error(e.getMessage(),e);
        }
        return rate;
    }
}
