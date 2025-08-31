package nnnmc.seanet.stealth.api;

import nnnmc.seanet.stealth.resolve.StealthResolveContext;
import org.onlab.packet.IpAddress;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public interface StealthResolveService {
    /**
     *  处理解析回来的数据
     * @param context 解析数据的上下文
     */
    void handleResp(StealthResolveContext context);

//    /**
//     * 注册ip
//     * @param seaId 注册的seaId
//     * @param ipAddress 注册的ip
//     */
//    void regIp(String seaId, IpAddress ipAddress);
//
//    /**
//     * 注销ip
//     * @param seaId 注册的seaId
//     * @param ipAddress 注册的ip
//     */
//    void unRegIp(String seaId, IpAddress ipAddress);

}
