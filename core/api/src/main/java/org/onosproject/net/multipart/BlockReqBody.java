package org.onosproject.net.multipart;

public class BlockReqBody {

    private short flag = (short)0;

    private long cookie = 0xffffffffffffffffL;
    private long cookieMask = 0xffffffffffffffffL;

    public BlockReqBody(){}

    public BlockReqBody( short flag, long cookie, long cookieMask) {
        this.flag = flag;
        this.cookie = cookie;
        this.cookieMask = cookieMask;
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

        BlockReqBody that = (BlockReqBody) o;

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
        result = prime * result + flag;
        result = prime * result + (int) (cookie ^ (cookie >>> 32));
        result = prime * result + (int) (cookieMask ^ (cookieMask >>> 32));
        return result;
    }

    @Override
    public String toString() {
        return "BlockReqBody{" +
                "flag=" + flag +
                ", cookie=" + cookie +
                ", cookieMask=" + cookieMask +
                '}';
    }
}
