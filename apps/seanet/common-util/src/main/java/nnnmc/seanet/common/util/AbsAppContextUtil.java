package nnnmc.seanet.common.util;

import nnnmc.seanet.common.bean.AppInfo;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;

import java.util.Objects;

/**
 * @author puhaiyang
 * @since 2022/11/24 16:23
 * AppHolder
 */
@Deprecated
public abstract class AbsAppContextUtil {

    private AppInfo appInfo = null;


    public synchronized void setAppId(ApplicationId appId, NodeId nodeId) {
        if (appInfo == null) {
            appInfo = new AppInfo();
        }

        appInfo.setAppId(appId);
        appInfo.setNodeId(nodeId);
    }

    public ApplicationId getAppId() {
        if (appInfo != null) {
            return appInfo.getAppId();
        }
        return null;
    }

    public String appName() {
        ApplicationId appId = getAppId();
        if (appId != null) {
            return appId.name();
        } else {
            return "unknown app";
        }
    }

    /**
     * @param nodeId nodeId
     * @return boolean <br>
     * Deprecated
     * instead of @see org.onosproject.mastership.MastershipService#isLocalMaster(DeviceId)
     */
    @Deprecated
    public boolean isSameNode(NodeId nodeId) {
        return Objects.equals(appInfo.getNodeId(), nodeId);
    }
}
