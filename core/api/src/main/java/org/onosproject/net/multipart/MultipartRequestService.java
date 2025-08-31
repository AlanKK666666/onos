package org.onosproject.net.multipart;

/**
 * service for multipart request
 */
public interface MultipartRequestService {
    /**
     * send multipart request.
     * @return xid of message
     */
    int sendMultipartReq(MultipartReqInfo multipartReqInfo);
}
