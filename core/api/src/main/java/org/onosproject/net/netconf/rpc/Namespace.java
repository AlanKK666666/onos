package org.onosproject.net.netconf.rpc;

/**
 * <pre>
 *  NETCONF 协议namespace定义
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public final class Namespace {

    /**
     * The NETCONF protocol XML namespace, as defined by <a href="https://www.rfc-editor.org/rfc/rfc6241">RFC6241</a>.
     */
    public static final String BASE = "urn:ietf:params:xml:ns:netconf:base:1.0";

    /**
     * The namespace used by the
     * <a href="https://www.rfc-editor.org/rfc/rfc6243">With-defaults Capability for NETCONF</a> extension.
     */
    public static final String DEFAULT = "urn:ietf:params:xml:ns:netconf:default:1.0";
    /**
     * The namespace used by the <a href="https://www.rfc-editor.org/rfc/rfc5277">NETCONF Event Notifications</a>
     * extension.
     */
    public static final String NOTIFICATION = "urn:ietf:params:xml:ns:netconf:notification:1.0";

    /**
     * seanet订阅pof设备的namespace
     */
    public static final String POF_DEVICE = "http://seanet.com/netconf/device/pof-device";

    /**
     * seanet订阅集束IP的namespace
     */
    public static final String CLUSTER_IP = "http://seanet.com/netconf/device/cluster-ip";

    /**
     * seanet订阅小节点带宽信息namesapce
     */
    public static final String LN_BADNWIDTH = "http://seanet.com/netconf/device/ln-bandwidth";

}
