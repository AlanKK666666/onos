package nnnmc.seanet.stealth.resolve;

import org.onlab.packet.IpAddress;
import org.onosproject.net.socket.SocketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;


/**
 *
 * 应用的注册和取消注册以及查询
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class StealthResolveServerHelper {

    public static final Logger log = LoggerFactory.getLogger(StealthResolveServerHelper.class);

    /**
     * 发送注销请求
     *
     * @param socketService socket服务
     * @param eid  需要注销的eid
     * @param na  eid对应的na
     * @param server    注销服务器的地址
     * @param port   注销服务器的端口
     * @return true-发送成功；false-发送失败
     */
    public static boolean sendUnRegReq(
            int localBindPort,
            SocketService socketService,
            String eid,
            IpAddress na,
            IpAddress server,
            int port,
            int seaepLevel){
        int reqId = StealthResolveMsgHelper.newReqId();
        return sendUnRegReq(localBindPort, socketService,  eid,  na,  server,  port, reqId, seaepLevel);
    }

    public static boolean sendUnRegReq(
            int localBindPort,
            SocketService socketService,
            String eid,
            IpAddress na,
            IpAddress server,
            int port,
            int reqId,
            int seaepLevel
            ){

        byte[] data = StealthResolveMsgHelper.getUnRegData(
                reqId,
                eid,
                na,
                seaepLevel);
        boolean result = socketService.send(
                localBindPort,
                server.toInetAddress(),
                port,
                ByteBuffer.wrap(data));

        log.info("send resolve unRegister id:{} eid: {} na:{} data:{} result :{}",reqId, eid, na, data,result);
        return result;
    }

    public static  boolean sendRegReq(
            int localBindPort,
            SocketService socketService,
            String eid,
            IpAddress na,
            IpAddress server,
            int port
            ){
        int reqId = StealthResolveMsgHelper.newReqId();
        return sendRegReq(localBindPort, socketService,  eid,  na,  server,  port, reqId, 0xff);
    }

    /**
     * 发送注册请求
     *
     * @param socketService socket服务
     * @param eid  需要注册的eid
     * @param na  eid对应的na
     * @param server    注销服务器的地址
     * @param port   注销服务器的端口
     * @return true-发送成功；false-发送失败
     */
    public static  boolean sendRegReq(
            int localBindPort,
            SocketService socketService,
            String eid,
            IpAddress na,
            IpAddress server,
            int port,
            int reqId,
            int seaepLevel){
        return sendRegReq(localBindPort, socketService,  eid,  na,  server,  port, reqId, 0xff, seaepLevel);
    }

    public static  boolean sendRegReq(
            int localBindPort,
            SocketService socketService,
            String eid,
            IpAddress na,
            IpAddress server,
            int port,
            int reqId,
            int ttl,
            int seaepLevel
    ){

        byte[] data = StealthResolveMsgHelper.getRegData(
                reqId,
                eid,
                na,
                ttl,
                seaepLevel);
        boolean result = socketService.send(
                localBindPort,
                server.toInetAddress(),
                port,
                ByteBuffer.wrap(data));


        log.info("send resolve register id:{} eid:{} na:{} data:{} result :{}",reqId, eid, na,data, result);
        return result;

    }

    /**
     * 发送查询请求
     *
     * @param socketService socket服务
     * @param eid  需要查询的eid
     * @param server    注销服务器的地址
     * @param port   注销服务器的端口
     * @return true-发送成功；false-发送失败
     */
    public static boolean sendQueryReq(
            int localBindPort,
            SocketService socketService,
            String eid,
            IpAddress server,
            int port,
            int seaepLvel){
        int reqId = StealthResolveMsgHelper.newReqId();
        return sendQueryReq(localBindPort, socketService,  eid,  server,  port, reqId, seaepLvel);
    }

    /**
     * 发送查询请求
     *
     * @param socketService socket服务
     * @param eid  需要查询的eid
     * @param server    注销服务器的地址
     * @param port   注销服务器的端口
     * @param reqId  请求id
     * @return true-发送成功；false-发送失败
     */
    public static boolean sendQueryReq(
            int localBindPort,
            SocketService socketService,
            String eid,
            IpAddress server,
            int port,
            int reqId,
            int seaepLevel){
        byte[] data = StealthResolveMsgHelper.getQueryData(
                reqId,
                eid,
                seaepLevel);
        boolean result = socketService.send(
                localBindPort,
                server.toInetAddress(),
                port,
                ByteBuffer.wrap(data));
        log.info("send resolve query id :{} eid:{} data:{} result :{}",reqId, eid,data, result);

        return result;
    }

}
