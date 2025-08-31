package nnnmc.seanet.highrel.util;

import nnnmc.seanet.highrel.bean.AppInfo;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;

import java.util.Objects;

/**
 * @author fany
 * @since 2023/11/24
 */
public class AppContextUtil {
    private AppContextUtil() {
    }

    private static AppInfo appInfo = null;

    public static synchronized void setAppId(ApplicationId appId, NodeId nodeId) {
        if (appInfo == null) {
            appInfo = new AppInfo();
        }

        appInfo.setAppId(appId);
        appInfo.setNodeId(nodeId);
    }

    public static ApplicationId getAppId() {
        if (appInfo != null) {
            return appInfo.getAppId();
        }
        return null;
    }

    public static boolean isSameNode(NodeId nodeId) {
        return Objects.equals(appInfo.getNodeId(), nodeId);
    }
}
