package org.onosproject.net.netconf.rpc;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * netconf capability define
 */
public class Capability implements java.io.Serializable {
	/**
	 * serial id
	 */
	private static final long serialVersionUID = 2906619409518387155L;

	// RFC6241-8
	public static final Capability BASE = new Capability("urn:ietf:params:netconf:base:1.0");
	public static final Capability BASE11 = new Capability("urn:ietf:params:netconf:base:1.1");
	public static final Capability WRITABLE_RUNNING = new Capability("urn:ietf:params:netconf:capability:writable-running:1.0");
	public static final Capability CANDIDATE = new Capability("urn:ietf:params:netconf:capability:candidate:1.0");
	public static final Capability CONFIRMED_COMMIT = new Capability("urn:ietf:params:netconf:capability:confirmed-commit:1.0");
	public static final Capability ROLLBACK_ON_ERROR = new Capability("urn:ietf:params:netconf:capability:rollback-on-error:1.0");
	public static final Capability VALIDATE = new Capability("urn:ietf:params:netconf:capability:validate:1.0");
	public static final Capability DISTINCT_STARTUP = new Capability("urn:ietf:params:netconf:capability:startup:1.0");
	public static final Capability URL = new Capability("urn:ietf:params:netconf:capability:url:1.0");
	public static final Capability XPATH = new Capability("urn:ietf:params:netconf:capability:xpath:1.0");
	public static final Capability NOTIFICATION = new Capability("urn:ietf:params:netconf:capability:notification:1.0");
	public static final Capability INTERLEAVE = new Capability("urn:ietf:params:netconf:capability:interleave:1.0");
	public static final Capability SEANET = new Capability("http://www.seanet.com/netconf/capability/base/1.0");

	static final List<Capability> knownCapabilities = new ArrayList<>();
	static List<Capability> supportedCapabilities = new ArrayList<>();

	/**
	 * netconf capability name
	 */
	private String name;

	static {
		knownCapabilities.add(BASE);
		knownCapabilities.add(BASE11);

		knownCapabilities.add(WRITABLE_RUNNING);
		knownCapabilities.add(CANDIDATE);
		knownCapabilities.add(CONFIRMED_COMMIT);
		knownCapabilities.add(ROLLBACK_ON_ERROR);
		knownCapabilities.add(VALIDATE);
		knownCapabilities.add(DISTINCT_STARTUP);
		knownCapabilities.add(URL);
		knownCapabilities.add(XPATH);
		knownCapabilities.add(NOTIFICATION);
		knownCapabilities.add(INTERLEAVE);

		supportedCapabilities.add(BASE);
		supportedCapabilities.add(BASE11);
		supportedCapabilities.add(NOTIFICATION);
		supportedCapabilities.add(SEANET);
	}

	protected Capability(String name) {
		this.name = name;
	}

	public String toString() {
		return name;
	}

	public static List<Capability> getSupportedCapabilities() {
		return supportedCapabilities;
	}

	public static List<Capability> getKnownCapabilities() {
		return knownCapabilities;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		Capability that = (Capability) o;
		return Objects.equals(name, that.name);
	}

	@Override
	public int hashCode() {
		return Objects.hash(name);
	}
}
