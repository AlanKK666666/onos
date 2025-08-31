package org.onosproject.net.multipart;

import org.onosproject.net.provider.Provider;

public interface MultipartProvider extends Provider {
    /**
     * send multipart request
     * @return xid
     */
    int sendMultipartReq(MultipartReqInfo multipartReqInfo);
}
