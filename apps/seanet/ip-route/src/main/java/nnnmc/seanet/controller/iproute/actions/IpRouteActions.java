package nnnmc.seanet.controller.iproute.actions;

import nnnmc.seanet.controller.iproute.bean.IpRoute;
import org.onlab.packet.IpPrefix;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.host.InterfaceIpAddress;

import java.util.List;

/**
 * @author puhaiyang
 * @since 2023/11/14 15:04
 * IpRouteActions
 */
public interface IpRouteActions {
    /**
     * 下发邻居表项
     *
     * @param ipRoute ipRoute
     */
    void applyNeighbourFlowRule(IpRoute ipRoute);

    /**
     * 向host/lpm表下发表项
     *
     * @param ipRoute ipRoute
     */
    void applyGotoNeighbourTableIndexFlowMod(IpRoute ipRoute);

    /**
     * 向lpm表下发drop的表项
     *
     * @param ipRoute ipRoute
     */
    void applyLpmDropFlowRule(IpRoute ipRoute);

    /**
     * 删除HOST表的表项
     *
     * @param deviceId deviceId
     * @param ipRoute  ipRoute
     */
    void applyWithdrawHost(DeviceId deviceId, IpRoute ipRoute);

    /**
     * 删除lpm表的表项
     *
     * @param deviceId deviceId
     * @param ipRoute  ipRoute
     */
    void applyWithdrawLpm(DeviceId deviceId, IpRoute ipRoute);

    /**
     * 删除邻接表的表项
     *
     * @param deviceId deviceId
     * @param ipRoute  ipRoute
     */
    void applyWithdrawNeighbor(DeviceId deviceId, IpRoute ipRoute);

    /**
     * 对未下发过的表项进行下发
     *
     * @param flowRuleList flowRuleList
     */
    void applyFlowRuleIfNecessary(List<FlowRule> flowRuleList);

    /**
     * 下发删除直连路由表项
     * @param deviceId deviceId
     * @param intfIp   intfIp
     * @param install  install
     */
    @Deprecated
    void applyWithdrawDirectRouteLpm(DeviceId deviceId, InterfaceIpAddress intfIp, boolean install);


    /**
     * 下发删除直连路由表项
     *
     * @param deviceId deviceId
     * @param ipPrefix ipPrefix
     * @param install  install
     */
    void applyWithdrawDirectRouteLpm(DeviceId deviceId, IpPrefix ipPrefix, boolean install);
}
