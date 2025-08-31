package org.onosproject.net.netconf.rpc;

/**
 * Possible error-tag content allowed values according to
 * <a href="https://rfc2cn.com/rfc6241.html">RFC6241 Appendix-A</>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 */
public enum ErrorTag {

	IN_USE("in-use"),
	INVALID_VALUE("invalid-value"),
	TOO_BIG("too-big"),
	MISSING_ATTRIBUTE("missing-attribute"),
	BAD_ATTRIBUTE("bad-attribute"),
	UNKNOWN_ATTRIBUTE("unknown-attribute"),
	MISSING_ELEMENT("missing-element"),
	BAD_ELEMENT("bad-element"),
	UNKNOWN_ELEMENT("unknown-element"),
	UNKNOWN_NAMESPACE("unknown-namespace"),
	ACCESS_DENIED("access-denied"),
	LOCK_DENIED("lock-denied"),
	RESOURCE_DENIED("resource-denied"),
	ROLLBACK_FAILED("rollback-failed"),
	DATA_EXISTS("data-exists"),
	DATA_MISSING("data-missing"),
	OPERATION_NOT_SUPPORTED("operation-not-supported"),
	OPERATION_FAILED("operation-failed"),
	PARTIAL_OPERATION("partial-operation"),
	MALFORMED_MESSAGE("malformed-message"); // introduced in base:1.1

	private String	tag;

	ErrorTag(String tag) {
		this.tag = tag;
	}

	public String getTag() {
		return tag;
	}

	@Override
	public String toString() {
		return tag;
	}

	public static ErrorTag getErrorTagByValue(String value) {
		for (ErrorTag errorTag : values()) {
			if (errorTag.getTag().equals(value)) {
				return errorTag;
			}
		}
		throw new IllegalArgumentException("No error tag defined in class " + ErrorTag.class.getName() + "." + value);
	}
}
