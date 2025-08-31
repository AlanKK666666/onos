package nnnmc.seanet.controller.multipath.beans;

import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;

/**
 * @author fany
 * @since 2024/03/14
 **/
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
