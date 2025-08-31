package org.onosproject.net.metadata;

import org.onosproject.net.DeviceId;

public interface MetadataService {
    void applyMetadata(DeviceId deviceId, int offset, byte[] metadata);
}
