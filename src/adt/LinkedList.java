package adt;
/**
 * @author Joshua Lau Hao Jie， Ng Chi Hao, Tan Chun Jie, Tan Zheng Yang
 * Description: Custom doubly-linked list implementation for maintaining insertion order.
 */

public class LinkedList<K, V> {
    Node<K, V> head, tail;

    public void addLast(Node<K, V> node) {
        if (tail == null) {
            head = tail = node;
        } else {
            tail.nextOrder = node;
            node.prevOrder = tail;
            tail = node;
        }
    }

    public void remove(Node<K, V> node) {
        if (node.prevOrder != null)
            node.prevOrder.nextOrder = node.nextOrder;
        else
            head = node.nextOrder;
        if (node.nextOrder != null)
            node.nextOrder.prevOrder = node.prevOrder;
        else
            tail = node.prevOrder;
        node.prevOrder = node.nextOrder = null;
    }

    public Node<K, V> getHead() {
        return head;
    }
}