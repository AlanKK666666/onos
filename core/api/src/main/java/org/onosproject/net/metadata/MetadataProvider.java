package org.onosproject.net.metadata;

import org.onosproject.net.DeviceId;
import org.onosproject.net.provider.Provider;

public interface MetadataProvider extends Provider {
    void applyMetadata(DeviceId deviceId, int offset, byte[] metadata);
}
