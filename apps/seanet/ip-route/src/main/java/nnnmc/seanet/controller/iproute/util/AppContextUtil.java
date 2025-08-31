package nnnmc.seanet.controller.iproute.util;

import nnnmc.seanet.common.bean.AppInfo;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;

/**
 * @author puhaiyang
 * @since 2022/11/24 16:23
 * AppHolder
 */
public class AppContextUtil {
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

    public static String appName() {
        ApplicationId appId = getAppId();
        if (appId != null) {
            return appId.name();
        } else {
            return "unknown app";
        }
    }
}
