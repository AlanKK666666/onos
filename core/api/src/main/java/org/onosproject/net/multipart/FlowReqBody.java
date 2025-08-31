package org.onosproject.net.multipart;

public class FlowReqBody {
    private short tableId = (short)0xffff;

    private short flag = (short)0;

    private long cookie = 0xffffffffffffffffL;
    private long cookieMask = 0xffffffffffffffffL;

    public FlowReqBody(){}

    public FlowReqBody(short tableId, short flag, long cookie, long cookieMask) {
        this.tableId = tableId;
        this.flag = flag;
        this.cookie = cookie;
        this.cookieMask = cookieMask;
    }


    public short getTableId() {
        return tableId;
    }

    public void setTableId(short tableId) {
        this.tableId = tableId;
    }

    public short getFlag() {
        return flag;
    }

    public void setFlag(short flag) {
        this.flag = flag;
    }

    public long getCookie() {
        return cookie;
    }

    public void setCookie(long cookie) {
        this.cookie = cookie;
    }

    public long getCookieMask() {
        return cookieMask;
    }

    public void setCookieMask(long cookieMask) {
        this.cookieMask = cookieMask;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        FlowReqBody that = (FlowReqBody) o;

        if (tableId != that.tableId) {
            return false;
        }

        if (flag != that.flag) {
            return false;
        }

        if (cookie != that.cookie) {
            return false;
        }
        return cookieMask == that.cookieMask;
    }


    @Override
    public int hashCode() {
        final int prime = 421;
        int result = 1;
        result = prime * result + tableId;
        result = prime * result + flag;
        result = prime * result + (int) (cookie ^ (cookie >>> 32));
        result = prime * result + (int) (cookieMask ^ (cookieMask >>> 32));
        return result;
    }

    @Override
    public String toString() {
        return "FlowReqBody{" +
                "tableId=" + tableId +
                ", flag=" + flag +
                ", cookie=" + cookie +
                ", cookieMask=" + cookieMask +
                '}';
    }
}
