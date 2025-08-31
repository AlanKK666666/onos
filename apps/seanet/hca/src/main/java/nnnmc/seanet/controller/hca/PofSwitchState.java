package nnnmc.seanet.controller.hca;


public class PofSwitchState {
	public static final int INIT=0;
	public static final int WAIT_HELLO_REPLY=1;
	public static final int WAIT_FEATURES_REQUEST=2;
	public static final int WAIT_SET_CONFIG=3;
	public static final int WAIT_GET_CONFIG_REQUEST=4;
	public static final int WAIT_MASTER=5;
	public static final int ACTIVE=6;
	public static final int ERROR=7;
}
