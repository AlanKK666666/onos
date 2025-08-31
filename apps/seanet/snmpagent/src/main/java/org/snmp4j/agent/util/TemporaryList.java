package org.snmp4j.agent.util;

import java.util.Iterator;
import java.util.LinkedList;

/**
 * The <code>TemporaryList</code> implements a list whose items are
 * automatically removed after a predefined timeout. When an item is
 * removed by timeout, listener can be called to handle the remove.
 *
 * @author Frank Fock
 */
public class TemporaryList {

  public static final int DEFAULT_ITEM_TIMEOUT = 5000;

  // default timeout for entries in 1/1000 seconds.
  private int timeout = DEFAULT_ITEM_TIMEOUT;
  private LinkedList list = new LinkedList();

  public TemporaryList() {
  }

  public synchronized void add(Object o) {
    long now = System.currentTimeMillis();
    if ((list.size() > 0) &&
        (((TemporaryListItem)list.getFirst()).atMaturity(now))) {
      list.removeFirst();
    }
    if ((list.size() > 0) &&
        (((TemporaryListItem)list.getLast()).atMaturity(now))) {
      list.removeLast();
    }
    list.add(0, new TemporaryListItem(o));
  }

  public synchronized boolean remove(Object o) {
    long now = System.currentTimeMillis();
    for (Iterator it = list.iterator(); it.hasNext(); ) {
      TemporaryListItem item = (TemporaryListItem)it.next();
      if (item.equals(o)) {
        it.remove();
        return true;
      }
      else if (item.atMaturity(now)) {
        it.remove();
      }
    }
    return false;
  }

  public void setTimeout(int timeout) {
    this.timeout = timeout;
  }

  public int getTimeout() {
    return timeout;
  }

  public Iterator iterator() {
    return new TemporaryListIterator();
  }

  public int size() {
    return list.size();
  }


  public synchronized void clear() {
    list.clear();
  }


  class TemporaryListItem {
    private Object item;
    private long timeOfMaturity;

    public TemporaryListItem(Object item) {
      this.item = item;
      this.timeOfMaturity = System.currentTimeMillis();
    }

    public long getTimeOfMaturity() {
      return timeOfMaturity;
    }

    public Object getItem() {
      return item;
    }

    public boolean equals(Object obj) {
      return item.equals(obj);
    }

    public int hashCode() {
      return item.hashCode();
    }

    public boolean atMaturity(long referenceTime) {
      return (referenceTime > timeOfMaturity);
    }
  }

  class TemporaryListIterator implements Iterator {

    private Iterator iterator;

    public TemporaryListIterator() {
      iterator = list.iterator();
    }

    public boolean hasNext() {
      return iterator.hasNext();
    }

    public Object next() {
      return ((TemporaryListItem)iterator.next()).getItem();
    }

    public void remove() {
      iterator.remove();
    }

  }
}
