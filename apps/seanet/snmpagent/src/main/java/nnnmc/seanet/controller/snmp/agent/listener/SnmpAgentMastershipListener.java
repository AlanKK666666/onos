package nnnmc.seanet.controller.snmp.agent.listener;

import nnnmc.seanet.controller.snmp.agent.service.SnmpService;
import nnnmc.seanet.controller.snmp.agent.util.SeanetOid;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipEvent;
import org.onosproject.mastership.MastershipListener;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;

import java.util.Objects;

/**
 * 节点master改变
 *
 * @date 2023年3月20日
 * @author luliangwei
 */
public class SnmpAgentMastershipListener implements MastershipListener {

    /**
     * snmp服务
     */
    private final SnmpService snmpService;

    private final MastershipService mastershipService;

    private final NodeId local;

    /**
     * 构造
     *
     * @param deviceListener    .
     * @param snmpService
     * @param mastershipService .
     * @param local             .
     */
    public SnmpAgentMastershipListener(SnmpService snmpService,
                                       MastershipService mastershipService,
                                       NodeId local) {
        this.snmpService = snmpService;
        this.mastershipService = mastershipService;
        this.local = local;
    }


    @Override
    public void event(MastershipEvent event) {
        DeviceId deviceId = event.subject();

        switch (event.type()) {
            case MASTER_CHANGED:
            {
                NodeId master = mastershipService.getMasterFor(deviceId);
                if(deviceId.toString().startsWith("pof")) {
                    if (Objects.equals(local, master)) {
                        snmpService.trap(SeanetOid.MASTER_CHANGED, deviceId.toString());
                    }
                }
            }
            break;
            default:
                break;
        }
    }
}
