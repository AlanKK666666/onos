package nnnmc.seanet.controller.snmp.agent.bean;

import static nnnmc.seanet.controller.snmp.agent.OsgiPropertyConstants.LITTLE_NODE_FIX_ENTRY_NUM_DEFAULT;
import static nnnmc.seanet.controller.snmp.agent.OsgiPropertyConstants.FLOW_COUNT_INTERVAL_DEFAULT;

/**
 * @author fany
 * @since 2023/12/29
 **/
public class AppConfig {
    private static int littleNodeFixEntryNum = LITTLE_NODE_FIX_ENTRY_NUM_DEFAULT;
    private static int flowCountInterval = FLOW_COUNT_INTERVAL_DEFAULT;

    public static int getLittleNodeFixEntryNum() {
        return littleNodeFixEntryNum;
    }

    public static void setLittleNodeFixEntryNum(int littleNodeFixEntryNum) {
        AppConfig.littleNodeFixEntryNum = littleNodeFixEntryNum;
    }

    public static int getFlowCountInterval() {
        return flowCountInterval;
    }

    public static void setFlowCountInterval(int flowCountInterval) {
        AppConfig.flowCountInterval = flowCountInterval;
    }

}
