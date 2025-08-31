package nnnmc.seanet.controller.pofperf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.onosproject.floodlightpof.protocol.OFFlowMod;
import org.onosproject.floodlightpof.protocol.OFInstructionBlockMod;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.OFMultipartRequest;
import org.onosproject.floodlightpof.protocol.OFPacketOut;
import org.onosproject.floodlightpof.protocol.table.OFTableMod;

public class PofSwitch extends NetObject {
	public final static int PORT_NUM = 8;

	private static AtomicInteger idGen = new AtomicInteger(1000);

	public static void main(String[] args) {
		PofSwitch s=new PofSwitch(1,2);
		System.out.println(s.portList);
	}
	
	public PofSwitch() {
		this(idGen.getAndIncrement(), PORT_NUM);
	}

	public PofSwitch(int id, int portNum) {
		super.setId(id);
		for (int i = 0; i < portNum; i++) {
			portList.add(new PofSwitchPort(this, i));
		}
	}

	protected List<PofSwitchPort> portList = new ArrayList<PofSwitchPort>();

	public PofSwitchPort getPort(int i) {
		return portList.get(i);
	}

	public void sendPacket(PofSwitchPort port, byte[] pkt) {
		port.sendPacketDown(pkt);
	}

	public int getState() {
		return PofSwitchState.INIT;
	}

	public void packetReceived(PofSwitchPort port, byte[] pkt) {
	}

	public void messageReceived(List<OFMessage> msglist) {

	}

	public void notifyPacketOut(OFPacketOut msg) {
	}

	public void notifyFlowMod(OFFlowMod msg) {
	}

	public void notifyInstructionBlockMod(OFInstructionBlockMod msg) {
	}

	public void notifyTableMod(OFTableMod msg) {
	}

	public void multipartReply(OFMultipartRequest msg) {
	}

	public void notifyActive() {
	}

	public void start() {

	}

	public void stop() {

	}

	public void packetInPacket(byte[] pkt, short portId, short tableId) {

	}

	public void setLitterNodeIp() {

	}

	public float getPacketLossRate() {
		return 0;
	}

	/**
	 * 获取port的出口负载（kbps）
	 *
	 * @return 出口负载值（Kbps）
	 */
	public long getEgressLoad(int portId) {
		return 0;
	}
}
