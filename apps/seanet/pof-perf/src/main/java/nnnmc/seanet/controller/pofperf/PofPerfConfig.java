package nnnmc.seanet.controller.pofperf;

public class PofPerfConfig {
	private int threads=2;
	/**
	 * Controller IP
	 */
	private String ip="127.0.0.1";
	/**
	 * Controller Port
	 */
	private int port=6643;
	/**
	 * single,h     h: number of hosts per switch
	 * linear,s,h   s: number of switches, h: number of hosts per switch 
	 * ring,s,h
	 * grid,r,c,h   r: rows, c: columns
	 * tree,d,f,h   d: depth, f: fanout 
	 * leaf-spine
	 *
	 */	 
    private String topo="linear,2,1";
    
	private boolean enablePacketIn=false;
	
	private boolean enableRecordForLLDP = false;
	
	public boolean isEnableRecordForLLDP() {
		return enableRecordForLLDP;
	}

	public void setEnableRecordForLLDP(boolean enableRecordForLLDP) {
		this.enableRecordForLLDP = enableRecordForLLDP;
	}

	public int getThreads() {
		return threads;
	}

	public void setThreads(int threads) {
		this.threads = threads;
	}

	public boolean isEnablePacketIn() {
		return enablePacketIn;
	}
	public void setEnablePacketIn(boolean enablePacketIn) {
		this.enablePacketIn = enablePacketIn;
	}
	public String getIp() {
		return ip;
	}
	public void setIp(String ip) {
		this.ip = ip;
	}
	public int getPort() {
		return port;
	}
	public void setPort(int port) {
		this.port = port;
	}
	public String getTopo() {
		return topo;
	}
	public void setTopo(String topo) {
		this.topo = topo;
	}
	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("PofPerfConfig [threads=");
		builder.append(threads);
		builder.append(", enablePacketIn=");
		builder.append(enablePacketIn);
		builder.append(", ip=");
		builder.append(ip);
		builder.append(", port=");
		builder.append(port);
		builder.append(", topo=");
		builder.append(topo);
		builder.append("]");
		return builder.toString();
	}
	
}
