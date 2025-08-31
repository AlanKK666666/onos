package nnnmc.seanet.mobility3.hashmap;

import java.util.ArrayList;
import java.util.List;

public class HashMapEntry {
    byte[] key; //key
    int key_len; //key的长度
    ArrayList<HashMapData> entry_list;//每个key 对应的存储单元保存的链表
    int in_use; //当前表项是否已被使用
    int entry_size; //当前key已经存储的data数据数量
    public HashMapEntry(){
        in_use = 0;
        entry_size = 0;
    }
    @Override
    public String toString() {
        return "HashMapEntry [in_use=" + in_use + ", entry_size=" + entry_size + ", entry_list.size=" + entry_list.size() + "]";
    }

    public ArrayList<HashMapData> getEntryList()
    {
        return entry_list;
    }

    public int getInUse()
    {
        return in_use;
    }

}
