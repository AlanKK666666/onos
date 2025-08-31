package nnnmc.seanet.multicast.utils;

import nnnmc.seanet.common.util.DeviceUtil;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.MastershipRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public class ClusterHelper {
    private static final Logger log = LoggerFactory.getLogger(ClusterHelper.class);
    protected static MastershipService mastershipService;
    protected static ClusterService clusterService;


    public static void init(MastershipService mastershipService, ClusterService clusterService) {
        ClusterHelper.mastershipService = mastershipService;
        ClusterHelper.clusterService = clusterService;
    }

    /**
     * 判断当前控制器节点是否是master
     *
     * @param deviceId 要判断的deviceId
     * @return true：是pof设备，且（设备在线、角色是master）
     */
    public static boolean checkPofAndMaster(DeviceId deviceId) {
        boolean checkPof = DeviceUtil.isPof(deviceId);
        boolean localMaster = isRoleMaster(deviceId);

        return checkPof && localMaster;
    }

    /**
     * 判断当前控制器节点是否是master，如果角色是NONE则判断控制器是否是leader。
     *
     * @param deviceId 要判断的deviceId
     * @return true：是pof设备，且（设备在线、角色是master）或（设备下线、角色是none、当前控制器是leader）<br/>
     * false：不是pof设备，或（设备在线、角色是standby），或（设备下线、当前控制器不是leader）
     */
    public static boolean isMasterOrLeader(DeviceId deviceId) {
        boolean checkPof = DeviceUtil.isPof(deviceId);
        if (!checkPof) {
            return false;
        }
        MastershipRole localRole = mastershipService.getLocalRole(deviceId);
        if (Objects.equals(MastershipRole.STANDBY, localRole)) {
            return false;
        }
        if (Objects.equals(MastershipRole.MASTER, localRole)) {
            return true;
        }
        // role是none，则判断当前控制器是否是leader
        if (Objects.isNull(localRole) || Objects.equals(MastershipRole.NONE, localRole)) {
            return isLeader();
        }
        return false;
    }

    public static boolean isRoleMaster(DeviceId deviceId) {
        if (Objects.isNull(mastershipService)) {
            log.warn("not init mastershipService");
            return false;
        }
        return mastershipService.isLocalMaster(deviceId);
    }

    public static boolean isLeader() {
        if (Objects.isNull(clusterService)) {
            log.warn("not init clusterService");
            return false;
        }
        return clusterService.isLocalLeader();
    }

    public static boolean offline(DeviceId deviceId) {
        NodeId masterNode = mastershipService.getMasterFor(deviceId);
        return Objects.isNull(masterNode);
    }

    public static boolean isSingleNode() {
        return clusterService.isSingleNode();
    }
}
