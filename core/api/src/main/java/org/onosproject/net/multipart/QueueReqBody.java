package org.onosproject.net.multipart;

public class QueueReqBody {
    private int portNumber = 0xffffffff;

    private int queueId = 0xffffffff;

    public QueueReqBody(){}

    public QueueReqBody(int portNumber, int queueId) {
        this.portNumber = portNumber;
        this.queueId = queueId;
    }

    public int getPortNumber() {
        return portNumber;
    }

    public void setPortNumber(int portNumber) {
        this.portNumber = portNumber;
    }

    public int getQueueId() {
        return queueId;
    }

    public void setQueueId(int queueId) {
        this.queueId = queueId;
    }

    @Override
    public String toString() {
        return "QueueReqBody{" +
                "portNumber=" + portNumber +
                ", queueId=" + queueId +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        QueueReqBody that = (QueueReqBody) o;

        if (portNumber != that.portNumber) {
            return false;
        }
        return queueId == that.queueId;
    }

    @Override
    public int hashCode() {
        int result = portNumber;
        result = 31 * result + queueId;
        return result;
    }
}
