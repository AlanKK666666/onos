package nnnmc.seanet.stealth.device;

import org.onlab.packet.IpAddress;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class StealthInterfaceEventTask implements Runnable{
    public final Logger log = LoggerFactory.getLogger(getClass());
    private  final MastershipService mastershipService;
    private final NodeId local;
    private final InterfaceEvent event;

    StealthInterfaceEventTask(
            MastershipService mastershipService,
            NodeId local,
            InterfaceEvent event
    ){
        this.mastershipService =mastershipService;
        this.local =local;
        this.event=event;
    }

    @Override
    public void run() {
        DeviceId deviceId = event.subject().connectPoint().deviceId();
        NodeId master = mastershipService.getMasterFor(deviceId);
        if (Objects.equals(local, master)) {
            if(!deviceId.toString().startsWith("pof")) {
                return;
            }
        }
        InterfaceEvent.Type eventType= event.type();
        log.debug("InterfaceEvent : deviceId={}, event.type()={}",deviceId,eventType);

        switch (eventType) {
            case INTERFACE_ADDED:
            {
                log.debug("INTERFACE_ADDED device:{} ",deviceId);
                Interface anInterface=event.subject();
                List<InterfaceIpAddress> ipAddresses = anInterface.ipAddressesList();
                if (ipAddresses.size()>0){
                    log.debug("INTERFACE_ADDED for device:{} addresses:{}",deviceId, ipAddresses);
                }
            }
            break;
            case INTERFACE_UPDATED:
            {
                log.debug("INTERFACE_UPDATED device:{} ",deviceId);
                Interface oldIntf=event.prevSubject();
                Interface newIntf=event.subject();
                // 判断更新是否影响了解析
                List<InterfaceIpAddress> oldIpAddresses = oldIntf.ipAddressesList();
                List<InterfaceIpAddress> newIpAddresses = newIntf.ipAddressesList();
                IpAddress oldIpAddress = null;
                if (!oldIpAddresses.isEmpty()){
                    oldIpAddress =  oldIpAddresses.get(0).ipAddress();
                }
                IpAddress newIpAddress = null;
                if (!newIpAddresses.isEmpty()){
                    newIpAddress =  newIpAddresses.get(0).ipAddress();
                }
                if (oldIpAddress == newIpAddress){
                    log.debug("INTERFACE_UPDATED for device :{} old:{} equal new:{} do nothing maybe update mac.", deviceId, oldIpAddresses, newIpAddress);
                }else {
                    log.debug("INTERFACE_UPDATED for device :{} old:{} new:{}", deviceId, oldIpAddresses, newIpAddress);
                }
            }
            break;
            case INTERFACE_REMOVED:
            {
                log.debug("INTERFACE_REMOVED device:{} ",deviceId);
                Interface oldInterface=event.subject();
                List<InterfaceIpAddress> oldIpAddresses = oldInterface.ipAddressesList();
                if (!oldIpAddresses.isEmpty()){
                    IpAddress oldIp = oldIpAddresses.get(0).ipAddress();
                    log.debug("INTERFACE_REMOVED device:{} address:{}",deviceId, oldIp);
                }
            }
            break;
            default:
                log.debug("event:{} device:{} run in default",eventType,deviceId);
                break;
        }
    }
}
