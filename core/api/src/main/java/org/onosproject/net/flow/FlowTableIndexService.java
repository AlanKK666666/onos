package org.onosproject.net.flow;

import org.onosproject.net.DeviceId;

import java.util.List;

/**
 * <pre>
 * 线性表Index服务接口(线性表分配index)
 *
 * 线性表的表项构造时，在构造表项时，需要将Index值作为cookie传入，以便回收Index。
 * 如：
 *      FlowRule flowrule = new PofFlowRuleBuilder()
 *                .withCookie(index)
 *                .formApp(appId)
 *                .forDevice(deviceId)
 *                .forTable(tableId)
 *                .xxx()    //略
 *                .build()
 * Index回收方式：
 *      监听FLOW_REMOVED事件，根据移除的deviceId， tableId，以及Index回收。
 * <pre/>
 * @author luliangwei
 * @date 2023/11/13
 * @since SeaCentralCtl 1.4.0
 **/
public interface FlowTableIndexService {

    /**
     * 根据传入的number大小，返回number个可用的Index值
     *
     * @param deviceId      设备ID
     * @param tableId       EM表ID
     * @param number        需要获取的Index个数
     * @return  number个index值
     * @throws IllegalArgumentException 当number<=0时抛出该异常
     */
    List<Long> getAvaliableIndexs(DeviceId deviceId, int tableId, int number);

    /**
     * 获取当前设备，当前em表上，下一个可用的index值
     *
     * @param deviceId      设备ID
     * @param tableId       em表ID
     * @return  index值
     */
    long getNextAvaliableIndex(DeviceId deviceId, int tableId);

        /**
     * 根据传入的number大小和取值范围，返回number个可用的Index值
     *
     * @param deviceId      设备ID
     * @param tableId       EM表ID
     * @param number        需要获取的Index个数
     * @return  number个index值
     * @throws IllegalArgumentException 当number<=0时抛出该异常
     */
    List<Long> getAvaliableIndexs(DeviceId deviceId, int tableId, int number, int minValue, int maxValue);

    /**
     * 获取当前设备，当前em表上，取值范围内,下一个可用的index值
     *
     * @param deviceId      设备ID
     * @param tableId       em表ID
     * @return  index值
     */
    long getNextAvaliableIndex(DeviceId deviceId, int tableId, int minValue, int maxValue);
}
