package nnnmc.seanet.common.bean;

import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;

/**
 * <pre>
 *     AppInfo
 * </pre>
 *
 * @author puhaiyang
 * @date 2023/11/21 19:38
 * @since SeaCentralCtl 1.4.0
 */
public class AppInfo {
    private ApplicationId appId;
    private NodeId nodeId;

    public ApplicationId getAppId() {
        return appId;
    }

    public void setAppId(ApplicationId appId) {
        this.appId = appId;
    }

    public NodeId getNodeId() {
        return nodeId;
    }

    public void setNodeId(NodeId nodeId) {
        this.nodeId = nodeId;
    }
}
