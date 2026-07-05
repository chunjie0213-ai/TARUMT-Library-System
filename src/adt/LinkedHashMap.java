package adt;
/**
 * @author Joshua Lau Hao Jie， Ng Chi Hao, Tan Chun Jie, Tan Zheng Yang
 * Description: Custom LinkedHashMap implementation providing O(1) lookups and predictable iteration order.
 */

public class LinkedHashMap<K, V> implements ADTInterface<K, V> {

    private HashMap<K, V> map;
    private LinkedList<K, V> order;
    private int size;

    public LinkedHashMap() {
        map = new HashMap<>();
        order = new LinkedList<>();
    }

    @Override
    public void add(K key, V value) {
        if (!map.containsKey(key)) {
            Node<K, V> node = new Node<>(key, value);
            map.put(node);
            order.addLast(node);
            size++;
        }
    }

    @Override
    public V get(K key) {
        Node<K, V> node = map.get(key);
        return (node != null) ? node.value : null;
    }

    @Override
    public boolean remove(K key) {
        Node<K, V> node = map.get(key);
        if (node != null) {
            map.remove(key);
            order.remove(node);
            size--;
            return true;
        }
        return false;
    }

    @Override
    public boolean update(K key, V newValue) {
        Node<K, V> node = map.get(key);
        if (node != null) {
            node.value = newValue;
            return true;
        }
        return false;
    }

    @Override
    public boolean contains(K key) {
        return map.containsKey(key);
    } // highlight yellow

    @Override
    public int size() {
        return size;
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public Iterable<V> getAll() {
        Object[] result = new Object[size];
        Node<K, V> curr = order.getHead();
        int i = 0;
        while (curr != null) {
            result[i++] = curr.value;
            curr = curr.nextOrder;
        }
        return () -> new java.util.Iterator<V>() {
            int idx = 0;

            public boolean hasNext() {
                return idx < size;
            }

            @SuppressWarnings("unchecked")
            public V next() {
                return (V) result[idx++];
            }
        };
    }

    @Override
    public void clear() {
        map = new HashMap<>();
        order = new LinkedList<>();
        size = 0;
    }
}