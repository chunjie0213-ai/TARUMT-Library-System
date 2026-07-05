package adt;
/**
 * @author Joshua Lau Hao Jie， Ng Chi Hao, Tan Chun Jie, Tan Zheng Yang
 * Description: Node class for custom data structures, containing key, value, and next pointers.
 */

public class Node<K, V> {
    K key;
    V value;
    Node<K, V> nextInBucket;   // next node in the same hash bucket (for HashMap chaining)
    Node<K, V> nextOrder;      // next node in insertion order (for LinkedHashMap iteration)
    Node<K, V> prevOrder;      // prev node in insertion order (for LinkedHashMap removal)

    public Node(K key, V value) {
        this.key = key;
        this.value = value;
    }
}