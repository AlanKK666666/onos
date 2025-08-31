package nnnmc.seanet.controller.multipath.util;

import nnnmc.seanet.controller.multipath.beans.AppContext;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;

import java.util.Objects;

/**
 * @author fany
 * @since 2024/03/14
 **/
public class AppContextUtil {
    private AppContextUtil() {
    }

    private static final AppContext APP_INFO = new AppContext();

    public static void setAppId(ApplicationId appId, NodeId nodeId) {
        APP_INFO.setAppId(appId);
        APP_INFO.setNodeId(nodeId);
    }

    public static ApplicationId getAppId() {
        return APP_INFO.getAppId();
    }

    public static boolean isSameNode(NodeId nodeId) {
        return Objects.equals(APP_INFO.getNodeId(), nodeId);
    }
}
