package adt;
/**
 * @author Joshua Lau Hao Jie， Ng Chi Hao, Tan Chun Jie, Tan Zheng Yang
 * Description: Interface defining the standard operations for an Abstract Data Type (Map).
 */

public interface ADTInterface<K, V> {
    void add(K key, V value);

    V get(K key);

    boolean remove(K key);

    boolean update(K key, V newValue);

    boolean contains(K key);

    int size();

    boolean isEmpty();

    Iterable<V> getAll();

    void clear();
}