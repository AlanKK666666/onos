package nnnmc.seanet.idp.resolve;


import nnnmc.seanet.idp.consts.PropertyConst;
import nnnmc.seanet.idp.api.IdpConfigService;
import nnnmc.seanet.idp.utils.ResolveMsgHelper;
import org.onlab.packet.IpAddress;
import org.onosproject.net.socket.SocketListener;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;


/**
 *
 * 定时处理解析任务
 *
 * @author liqiang
 * @date 2023/11/22
 *
 **/
public class IdpResolveListener  implements SocketListener {

    public static final Logger log = LoggerFactory.getLogger(IdpResolveListener.class);

    private final IdpConfigService idpConfigServer;
    private final TaskExecuteService taskExecuteService;
    /**
     * 缓存请求的上下文
     */
    public static final Map<Integer, IdpResolveContext> QUERY_TASK = new ConcurrentHashMap<>();
    /**
     * 缓存回来的结果，如果分多次返回的话就需要缓存一下
     */
    private static final Map<String, Set<IpAddress>> RESULT_CACHE = new ConcurrentHashMap<>();;

    public  IdpResolveListener(
            IdpConfigService idpConfigServer,
            TaskExecuteService taskExecuteService
    ){

        this.idpConfigServer = idpConfigServer;
        this.taskExecuteService = taskExecuteService;
    }


    @Override
    public void process(int bindPort, InetAddress address, int port, ByteBuffer buffer){
        // 读取数据
        byte[] data = new byte[buffer.remaining()];
        buffer.get(data);

        log.debug("receive socket process packet bindPort:{} address :{} port:{} data: {}",
                bindPort,
                address,
                port,
                data
        );
        // 过滤掉不是本地,按理说不会有这种情况，如果有的话是socket服务那边的问题
        if (bindPort != PropertyConst.IDP_SOCKET_PORT ||  !idpConfigServer.getSeaepPort().equals(port)){
            log.error("resolve response socket process bindPort:{} port:{} but expect bindPort:{} port:{} ",
                    bindPort,
                    port,
                    PropertyConst.IDP_SOCKET_PORT,
                    idpConfigServer.getSeaepPort());
            return;
        }
        log.info("resolve response socket receive --> {}", data);
        // 获取回来的数据,判断是不是解析查询
        int reqId = ResolveMsgHelper.getRespReqId(data);
        byte status = ResolveMsgHelper.responseStatus(data);
        if (status != ResolveMsgHelper.ResolveStatusOk){
            log.error("resolve response reqId:{}  status error expect:{} fact:{}",
                    reqId,
                    ResolveMsgHelper.ResolveStatusOk,
                    status
            );
            return;
        }
        // 只有查询类型
        if  (data[0] != ResolveMsgHelper.ResolveTypeQueryResp && data[0] != ResolveMsgHelper.ResolveEnhance1TypeQueryResp){
            log.error("resolve response reqId:{} type err expect:{} or:{} but receive:{} ",
                    reqId,
                    ResolveMsgHelper.ResolveTypeQueryResp,
                    ResolveMsgHelper.ResolveEnhance1TypeQueryResp,
                    data[0]);
            return;
        }
        IdpResolveContext context = QUERY_TASK.get(reqId);
        if (context == null){
            log.error("reqId:{} context is null.", reqId);
            return;
        }
        taskExecuteService.schedule(new IdpResolveHandleProcess(context, data));
    }
    static class IdpResolveHandleProcess implements  Runnable{
        private final IdpResolveContext context;
        private final byte[] data;

        IdpResolveHandleProcess(IdpResolveContext context, byte[] data){
            this.data =data;
            this.context =context;
        }
        @Override
        public void run() {
            handleProcess();
        }


        private void handleProcess(){
            Set<IpAddress> ips = ResolveMsgHelper.parseIpAddress(data);
            Set<IpAddress> historyIps = RESULT_CACHE.get(context.getSeaId());
            if (historyIps ==null){
                historyIps = new HashSet<>();
            }
            historyIps.addAll(ips);
            if(ips.size() ==0){
                log.warn("reqId:{} seaId:{} resolver response ip is zero data:{}",context.getReqId(),context.getSeaId(),data);
            }
            log.debug("task reqId :{} get ips:{}", context.getReqId(), ips);
            RESULT_CACHE.put(context.getSeaId(), historyIps);
            boolean hasMore = ResolveMsgHelper.hasMore(data);
            if (!hasMore){
                context.accept(historyIps);
                QUERY_TASK.remove(context.getReqId());
                RESULT_CACHE.remove(context.getSeaId());
            }
        }
    }
}

