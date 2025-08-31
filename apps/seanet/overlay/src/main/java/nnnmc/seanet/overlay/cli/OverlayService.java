package nnnmc.seanet.overlay.cli;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Link;

import java.util.Optional;
import java.util.Set;

public interface OverlayService {
    /**
     * overlay node
     */
    public String overlayNodeAdd(int topoId, String deviceId);
    public String overlayNodeDel(int topoId, String deviceId);
    public String overlayNodeDel(int topoId);
    public String overlayNodeList();
    public String overlayNodeList(int topoId);

    /**
     * overlay link
     */
    public String overlayLinkAdd(String deviceId1, String ip1, String deviceId2, String ip2, int topologyId, double cost);
    public String overlayLinkDel(String deviceId1, String ip1, String deviceId2, String ip2, int topologyId);
    public String overlayLinkDel(int topologyId);
    public String overlayLinkList();
    public String overlayLinkList(int topologyId);


    /**
     * overlay rib
     */

    public String overlayRibAdd(String deviceId, String dstNa, String nextHop, int topologyId);


    public String overlayRibDel(String deviceId, String dstNa, String nextHop , int topologyId );

    String overlayRibDel(int topoId);

    public String overlayRibList();

    public String overlayRibList(int topoId);

    public String overlayPathCheck(int topoId, String id1, String na1, String id2, String na2);

    /**
     * other
     */

    public boolean isLoadingCfg();
    public boolean updateWithCfg(ObjectNode config);
    public boolean updateWithCfg();
}
