package nnnmc.seanet.controller.api;

import org.onosproject.event.AbstractEvent;
import org.onosproject.net.DeviceId;

public class DeviceStatusEvent extends AbstractEvent<DeviceStatusEvent.Type, DeviceId> {

    public enum Type {
        READY,
        NOT_READY
    }
    

    public DeviceStatusEvent(Type type, DeviceId subject) {
    	super(type, subject);
    }

}
