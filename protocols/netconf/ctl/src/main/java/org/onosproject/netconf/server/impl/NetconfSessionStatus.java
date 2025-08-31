package org.onosproject.netconf.server.impl;

/**
 * netconf server session 状态
 *
 * @author luliangwei
 */
public enum NetconfSessionStatus {

	/**
	 * init status
	 */
	INIT(0),
	/**
	 * hello message received status
	 */
	HELLO_RECEIVED(1),
	/**
	 * closing session
	 */
	CLOSING_SESSION(99),
	/**
	 * session closed
	 */
	SESSION_CLOSED(100);

	private int status;

	NetconfSessionStatus(int status) {
		this.status = status;
	}

	public int getStatus(){
		return status;
	}



}
