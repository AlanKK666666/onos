package nnnmc.seanet.idp.api;

import nnnmc.seanet.idp.cache.IdpResolveResultObject;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @data 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public interface IdpFlowService {
    void applyFlow(DeviceId deviceId, IdpResolveResultObject idpResolveResultObject);
    void flushFlow(String seaId, IdpResolveResultObject idpResolveResultObject);
}
