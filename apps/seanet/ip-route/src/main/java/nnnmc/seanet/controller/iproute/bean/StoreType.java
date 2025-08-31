package nnnmc.seanet.controller.iproute.bean;

/**
 * <pre>
 *     StoreType
 * </pre>
 *
 * @author puhaiyang
 * @date 2023/11/21 15:13
 * @since SeaCentralCtl 1.4.0
 */
public enum StoreType {
    /**
     * 相等
     */
    EQUALS(0),
    /**
     * 新增
     */
    INSERT(1),
    /**
     * 更新
     */
    UPDATED(2),
    /**
     * 删除
     */
    DELETED(3);
    private int type;

    StoreType(int type) {
        this.type = type;
    }

    public int getType() {
        return type;
    }
}
