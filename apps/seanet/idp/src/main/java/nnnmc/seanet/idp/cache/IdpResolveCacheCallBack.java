package nnnmc.seanet.idp.cache;

import nnnmc.seanet.idp.api.IdpFlowService;
import org.onlab.packet.IpAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.function.BiConsumer;


/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class IdpResolveCacheCallBack  implements BiConsumer<String, Set<IpAddress>> {

    public final Logger log = LoggerFactory.getLogger(IdpResolveCacheCallBack.class);

    private final IdpFlowService idpFlowService;

    public IdpResolveCacheCallBack(
            IdpFlowService idpFlowService
    ){
        this.idpFlowService = idpFlowService;
    }


    @Override
    public void accept(String seaId,Set<IpAddress> ipAddressSet) {
        IdpResolveResultObject obj = IdpResolveCacheRefreshTask.RESOLVE_RESULT_SET.get(seaId);
        if (obj != null){
            if (0 == ipAddressSet.size()){
                log.info("query return seaId:{} ip size is zero delete flow.", seaId);
                // 移除缓存
                IdpResolveCacheRefreshTask.RESOLVE_RESULT_SET.remove(seaId);
            }else {
                IpAddress historyIpaddress = obj.getIpAddress();
                if (!ipAddressSet.contains(historyIpaddress)){
                    // 这里删除对应的表项
                    IpAddress ipAddress = ipAddressSet.stream().findFirst().get();
                    log.info("query return seaId:{}  ips:{} not contains history ip :{} flush flow to ip:{}", seaId, ipAddressSet, historyIpaddress,ipAddress);
                    obj.flush(ipAddress);
                    idpFlowService.flushFlow(seaId,obj);
                }
            }
        }else {
            if (ipAddressSet.size()>0){
                IpAddress ipAddress = ipAddressSet.stream().findFirst().get();
                IdpResolveCacheRefreshTask.RESOLVE_RESULT_SET.put(seaId,new IdpResolveResultObject(seaId,ipAddress));
            }
        }

    }
}
