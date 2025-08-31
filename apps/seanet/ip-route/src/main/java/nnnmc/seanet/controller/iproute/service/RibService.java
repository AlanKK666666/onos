package nnnmc.seanet.controller.iproute.service;

import nnnmc.seanet.controller.iproute.bean.RibEntry;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.intf.Interface;

import java.util.Optional;
import java.util.Set;

/**
 * <pre>
 *     RibService
 * </pre>
 *
 * @author puhaiyang
 * @date 2023/11/21 18:05
 * @since SeaCentralCtl 1.4.0
 */
public interface RibService {
    /**
     * initListener,init mongodb stream watch
     */
    void initListener();

    /**
     * adminList
     *
     * @return Set<RibEntry>
     */
    Set<RibEntry> list(DeviceId deviceId);

    /**
     * adminAdd
     *
     * @param entry entry
     */
    void add(RibEntry entry);

    /**
     * addWithCheck
     *
     * @return true/false
     */
    boolean addWithCheck(String uri, String prefixString, String nextHopString) throws IllegalArgumentException;

    /**
     * adminDel
     *
     * @param entry entry
     */
    void del(RibEntry entry);

    Optional<RibEntry> longestPrefixMatch(DeviceId deviceId, IpAddress hostIpAddress);

    /**
     * 下发、删除直连路由记录
     *
     * @param deviceId deviceId
     * @param intf     intf
     * @param install  true:add false:del
     */
    void addDelDirectRoute(DeviceId deviceId, Interface intf, boolean install);

    /**
     * find
     *
     * @param ribEntry ribEntry
     * @return Optional<RibEntry>
     */
    Optional<RibEntry> find(RibEntry ribEntry);

    /**
     * clear all ribEntry
     */
    void clear();
}
