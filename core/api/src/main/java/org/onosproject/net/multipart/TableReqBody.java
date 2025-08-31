package org.onosproject.net.multipart;

public class TableReqBody {
    private short tableId = (short)0xffff;

    private short flag = (short)0;


    public TableReqBody(){}

    public TableReqBody(short tableId, short flag, long cookie, long cookieMask) {
        this.tableId = tableId;
        this.flag = flag;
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


    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        TableReqBody that = (TableReqBody) o;

        if (tableId != that.tableId) {
            return false;
        }

        if (flag != that.flag) {
            return false;
        }

        return true;
    }
    

    @Override
    public int hashCode() {
        final int prime = 421;
        int result = 1;
        result = prime * result + tableId;
        result = prime * result + flag;
        return result;
    }

    @Override
    public String toString() {
        return "TableReqBody{" +
                "tableId=" + tableId +
                ", flag=" + flag +
                '}';
    }
}
