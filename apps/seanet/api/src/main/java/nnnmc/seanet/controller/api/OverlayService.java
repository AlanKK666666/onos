package nnnmc.seanet.controller.api;

import org.onosproject.net.Link;

import java.util.Optional;
import java.util.Set;

public interface OverlayService {
	//overlay node
	public String overlayNodeAdd(String deviceId, String overlayId);
	public String overlayNodeDel(String deviceId, String overlayId);
	public String overlayNodeList();

	//overlay link
	public String overlayLinkAdd(String overlayId1, String overlayNa1, String overlayId2, String overlayNa2, int topologyId);
	String overlayLinkAdd(String overlayId1, String overlayNa1, String overlayId2, String overlayNa2, int topologyId, double cost);
	public String overlayLinkDel(String overlayId1, String overlayNa1, String overlayId2, String overlayNa2, int topologyId);
	public String overlayLinkList();
	Optional<Double> getOverlayLinkCost(Link link, int topoId);

	//overlay na
	public String overlayNaAdd(String underlayIp, String overlayNa);
	public String overlayNaDel(String underlayIp, String overlayNa);
	public String overlayNaList();

	//overlay rib
	public String overlayRibAdd(String overlayId, String dstNa, String nextHop, String preference, int topologyId);

	String overlayRibAdd(String overlayId, String dstNa, String nextHop, String preference, int topoId, String source);

	public String overlayRibDel(String overlayId, String dstNa, String nestHop , int topologyId );

	String overlayRibDel(String overlayId, String dstNa, String nextHop, int topoId, String source);

	public String overlayRibList(String overlayId);

	/**
	 * 根据overlayId或者topod查询路由信息
	 *
	 * @param overlayId	overlay节点Id可不填
	 * @param topoId	拓扑ID
	 * @return	路由信息
	 */
	public String overlayRibList(String overlayId, String topoId);

	//config
	public String showConfig();

	/**
	 * compute overlay dynamic rib for all topo.
	 */
	void computeDynamicOverlayRib();

	/**
	 * compute overlay dynamic rib for the specified topo.
	 */
	void computeDynamicOverlayRib(int topoId);

	//topo
	public String getOverlayTopo(int topoId);
	public Set<Integer> getTopologyIds(String deviceId);
	public String topoNodeChange(String overlayId, int topoId, boolean add);
}

