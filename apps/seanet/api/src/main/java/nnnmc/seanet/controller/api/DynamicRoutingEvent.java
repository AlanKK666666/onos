package nnnmc.seanet.controller.api;

import org.onosproject.event.AbstractEvent;

/**
 * Describes an event about a dynamic routing.
 */
public class DynamicRoutingEvent extends AbstractEvent<DynamicRoutingEvent.Type, DynamicRoutingPacket> {

	public enum Type {
        PACKET_SENT,
        PACKET_RECEIVED,
    }

	public DynamicRoutingEvent(Type type, DynamicRoutingPacket subject) {
		super(type, subject);
	}
	
}
