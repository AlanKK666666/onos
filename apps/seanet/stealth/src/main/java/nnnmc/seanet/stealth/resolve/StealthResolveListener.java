package nnnmc.seanet.stealth.resolve;

import nnnmc.seanet.stealth.api.StealthConfigService;
import nnnmc.seanet.stealth.api.StealthResolveService;
import org.onlab.packet.IpAddress;
import org.onosproject.net.socket.SocketListener;

import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import org.onosproject.task.ScheduleTask;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.stealth.consts.StealthPropertyConst;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
/**
 * 监听解析回来的消息
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class StealthResolveListener implements SocketListener {

    public final Logger log = LoggerFactory.getLogger(getClass());

    private final StealthConfigService stealthConfigService;
    private final Map<String, Set<IpAddress>> queryCaches = new ConcurrentHashMap<>();;
    private final Map<String, Lock> seaIdCreateMutex = new ConcurrentHashMap<>();
    public final static Map<Integer, StealthResolveContext> REQ_CACHES = new ConcurrentHashMap<>();

    private static StealthResolveListener instance;
    private final TaskExecuteService taskExecuteService;
    private final StealthResolveService stealthResolveService;

    private StealthResolveListener(
            StealthConfigService stealthConfigService,
            TaskExecuteService taskExecuteService,
            StealthResolveService stealthResolveService
    ){
        this.stealthConfigService = stealthConfigService;
        this.taskExecuteService = taskExecuteService;
        this.stealthResolveService = stealthResolveService;
    }

    public synchronized static StealthResolveListener getInstance(
            StealthConfigService stealthConfigService,
            TaskExecuteService taskExecuteService,
            StealthResolveService stealthResolveService

    ) {
        if (instance == null){
            instance = new StealthResolveListener(
                    stealthConfigService,
                    taskExecuteService,
                    stealthResolveService
            );
        }
        return instance;
    }

    public void clean(){
       REQ_CACHES.clear();
    }


    /**
     * 处理udp服务端返回的数据
     *
     * @param bindPort  本地端口
     * @param address   对端地址
     * @param port      对端端口
     * @param buffer    数据包
     */
    @Override
    public void process(int bindPort, InetAddress address, int port, ByteBuffer buffer){
        byte[] data = new byte[buffer.remaining()];
        buffer.get(data);
        log.info("--->receive resolve socket process packet bindPort:{} address :{} port:{} data: {}",
                bindPort,
                address,
                port,
                data
                );
        // 过滤掉不是本地,按理说不会有这种情况，如果有的话是socket服务那边的问题
        if (bindPort != StealthPropertyConst.SOCKET_PORT || port != stealthConfigService.getSeaepPort()){
            log.error("receive resolve socket response  process bindPort:{} port:{} but expect bindPort:{} port:{} ",
                    bindPort,
                    port,
                    StealthPropertyConst.SOCKET_PORT,
                   stealthConfigService.getSeaepPort());
            return;
        }
        // 为了在乱序情况下能接收全部数据，延迟最后的数据
        if (!StealthResolveMsgHelper.hasMore(data)){
            taskExecuteService.schedule(
                    new InnerHandleProcess(data),
                    500,
                    TimeUnit.MILLISECONDS
            );
        }else {
            taskExecuteService.schedule(
                    new InnerHandleProcess(data)
            );
        }

    }

    class InnerHandleProcess implements Runnable{
        private final byte[] data;
        InnerHandleProcess(byte[] data){
            this.data = data;
        }
        @Override
        public void run() {
            handleProcess(data);
        }
    }


    private void handleProcess(byte[] data){
        // 获取回来的数据,判断是不是解析查询
        int reqId = StealthResolveMsgHelper.getRespReqId(data);
        byte status = StealthResolveMsgHelper.responseStatus(data);
        // 每次请求的响应时间不能超过间隔，否者失败
        // 这里的单位是毫秒
        StealthResolveContext context = REQ_CACHES.get(reqId);
        if (context !=null){
            // 超时了
            if ((context.timeOut() > stealthConfigService.getSeaepTryIntv())){
                log.warn("resolve response timeout, send time :{} receive time:{} timeout:{}",
                        context.getStartTime(),
                        System.currentTimeMillis(),
                        stealthConfigService.getSeaepTryIntv()
                );
                return ;
            }
        }else {
            log.warn("not get reqId:{} cache", reqId);
            return;
        }
        if (status != StealthResolveMsgHelper.ResolveStatusOk && status != StealthResolveMsgHelper.ResolveStatusNotExist){
            log.error("resolve response type:{} reqId:{} status:{}  expect:{} fail.",
                    data[0], reqId, status, StealthResolveMsgHelper.ResolveStatusOk);
            return;
        }
        ScheduleTask  scheduleTask= context.getScheduleTask();
        if (scheduleTask != null){
            scheduleTask.cancel();
        }
        byte respType = data[0];
        if (
                respType == StealthResolveMsgHelper.ResolveTypeRegResp ||
                respType == StealthResolveMsgHelper.ResolveEnhance1TypeRegResp ||
                respType == StealthResolveMsgHelper.ResolveTypeUnRegResp ||
                respType == StealthResolveMsgHelper.ResolveEnhance1TypeUnRegResp
        ){
            stealthResolveService.handleResp(context);
            REQ_CACHES.remove(reqId);
            return;
        }
        if (
                respType != StealthResolveMsgHelper.ResolveTypeQueryResp &&
                respType != StealthResolveMsgHelper.ResolveEnhance1TypeQueryResp
        ){
            log.error("receive resolve response unknown type: {}", data[0]);
            return;
        }
        String seaId = context.getSeaId();
        // 获取解析数据
        Set<IpAddress> ips;
        try {
            ips = StealthResolveMsgHelper.parseIpAddress(data);
        }catch (Exception e){
            log.error("get ip address by data:{} err:{}",data,e);
            return;
        }
        log.info("receive resolve reqId:{} na number {}.",reqId, ips.size());
        log.debug("receive ips:{}", ips.toString());
        // 多seaId 多响应的时候加锁
        Lock mutex = getLock(seaId);
        mutex.lock();
        try {
            // 把数据存起来
            Set<IpAddress> ipAddresses =queryCaches.get(seaId);
            if (ipAddresses==null){
                ipAddresses = new HashSet<>();
            }
            ipAddresses.addAll(ips);
            queryCaches.put(seaId,ipAddresses);
            if (!StealthResolveMsgHelper.hasMore(data)){
                // 检查是否有没有注册的，
                log.info("seaId：:{} reqId:{} callback ips:{} size:{}",seaId, reqId,ipAddresses,ipAddresses.size());
                context.setIps(ipAddresses);
                stealthResolveService.handleResp(context);
                queryCaches.remove(seaId);
                REQ_CACHES.remove(reqId);
            }
        } finally {
            mutex.unlock();
        }
    }

    private Lock getLock(String seaId) {
        return seaIdCreateMutex.computeIfAbsent(seaId, k -> new ReentrantLock());
    }

}

