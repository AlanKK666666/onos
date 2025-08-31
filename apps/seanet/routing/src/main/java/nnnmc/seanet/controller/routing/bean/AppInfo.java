package nnnmc.seanet.controller.routing.bean;

import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;

/**
 * @author puhaiyang
 * @since 2022/11/24 16:22
 * AppInfo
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
