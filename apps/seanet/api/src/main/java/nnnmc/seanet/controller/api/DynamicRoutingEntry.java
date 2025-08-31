package nnnmc.seanet.controller.api;

public class DynamicRoutingEntry implements Comparable<DynamicRoutingEntry> {
	
	private final String port;
	private final String option1;
	private final String option2;
	private final String option3;
	
	public DynamicRoutingEntry(String port, String option1, String option2, String option3) {
		this.port = port;
		this.option1 = option1;
		this.option2 = option2;
		this.option3 = option3;
	}
	
	public String getPort() {
		return port;
	}

	public String getOption1() {
		return option1;
	}

	public String getOption2() {
		return option2;
	}
	public String getOption3() {
		return option3;
	}

	@Override
	public int compareTo(DynamicRoutingEntry arg0) {
		// TODO Auto-generated method stub
		return 0;
	}

}
