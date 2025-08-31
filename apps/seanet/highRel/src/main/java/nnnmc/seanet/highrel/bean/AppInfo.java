package nnnmc.seanet.highrel.bean;

import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;

/**
 * @author fany
 * @since 2023/11/21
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
