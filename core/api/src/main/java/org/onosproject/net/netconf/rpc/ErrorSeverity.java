package org.onosproject.net.netconf.rpc;

/**
 * rpc 错误级别定义，参考rfc-6421
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 */
public enum ErrorSeverity {

	ERROR("error"),

	WARNING("warning");

	private String	value;

	ErrorSeverity(String value) {
		this.value = value;
	}

	public String getValue(){
		return value;
	}

	@Override
	public String toString() {
		return value;
	}

	public static ErrorSeverity getErrorSeverityByValue(String value) {
		for (ErrorSeverity errorSeverity : values()) {
			if (errorSeverity.value.equals(value)) {
				return errorSeverity;
			}
		}
		throw new IllegalArgumentException("No enum const class " + ErrorSeverity.class.getName() + "." + value);
	}
}
