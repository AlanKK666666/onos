package org.onosproject.net.netconf.rpc;

/**
 * error type defined by <a href="https://rfc2cn.com/rfc6241.html">rfc6241</a>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 */
public enum ErrorType {

	/**
	 * layer: Secure Transport
	 */
	TRANSPORT("transport"),
	/**
	 * layer: Messages
	 */
	RPC("rpc"),
	/**
	 * layer: Operations
	 */
	PROTOCOL("protocol"),
	/**
	 * layer: Content
	 */
	APPLICATION("application");

	private String type;

	ErrorType(String type) {
		this.type = type;
	}

	public String getType() {
		return this.type;
	}

	/**
	 * get error type enum by type string
	 *
	 * @param type	error type string
	 * @return error type enum
	 */
	public static ErrorType getErrorType(String type) {
		for (ErrorType errorType : values()) {
			if (errorType.type.equals(type)) {
				return errorType;
			}
		}
		throw new IllegalArgumentException("no error type defined in class: " + ErrorType.class.getName());
	}
}
