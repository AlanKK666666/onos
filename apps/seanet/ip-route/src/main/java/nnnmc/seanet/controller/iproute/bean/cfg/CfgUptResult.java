package nnnmc.seanet.controller.iproute.bean.cfg;

import java.util.ArrayList;
import java.util.List;

/**
 * @author puhaiyang
 * @since 2024/2/4 13:23
 * CfgUptResult
 */
public class CfgUptResult<T, V> {
    private List<T> addList = new ArrayList<>();
    private List<T> updateList = new ArrayList<>();
    private List<V> deleteList = new ArrayList<>();

    public CfgUptResult() {
    }

    public List<T> getAddList() {
        return addList;
    }

    public void setAddList(List<T> addList) {
        this.addList = addList;
    }

    public List<T> getUpdateList() {
        return updateList;
    }

    public void setUpdateList(List<T> updateList) {
        this.updateList = updateList;
    }

    public List<V> getDeleteList() {
        return deleteList;
    }

    public void setDeleteList(List<V> deleteList) {
        this.deleteList = deleteList;
    }
}
