package nnnmc.seanet.multicast.bean;

import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;

public class AppContext {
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
