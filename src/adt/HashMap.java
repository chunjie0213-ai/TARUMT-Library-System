package adt;
/**
 * @author Joshua Lau Hao Jie， Ng Chi Hao, Tan Chun Jie, Tan Zheng Yang
 * Description: Custom HashMap implementation using chaining for collision handling.
 */

public class HashMap<K, V> { // Custom hash map for O(1) key lookups
    private static final int CAPACITY = 16; // Fixed number of buckets (slots)
    private Node<K, V>[] buckets; // Array of bucket heads (each is a linked chain)

    @SuppressWarnings("unchecked")
    public HashMap() {
        buckets = new Node[CAPACITY]; // Initialize 16 empty buckets
    }

    private int getBucket(K key) {
        return Math.abs(key.hashCode() % CAPACITY); // Hash the key to find which bucket it belongs to
    }

    public void put(Node<K, V> node) {
        int i = getBucket(node.key); // Find the correct bucket index for this node's key
        node.nextInBucket = buckets[i]; // Point new node to whatever was previously at that bucket
        buckets[i] = node; // Insert new node at the front of the bucket chain
    }

    public Node<K, V> get(K key) {
        int i = getBucket(key); // Find which bucket this key maps to
        Node<K, V> curr = buckets[i]; // Start at the head of that bucket's chain
        while (curr != null) { // Walk through the chain
            if (curr.key.equals(key))
                return curr; // Return node if key matches
            curr = curr.nextInBucket; // Move to the next node in the chain
        }
        return null; // Key not found
    }

    public boolean remove(K key) {
        int i = getBucket(key); // Find the bucket
        Node<K, V> curr = buckets[i], prev = null; // Start traversal; prev tracks the node behind curr
        while (curr != null) {
            if (curr.key.equals(key)) { // Found the node to remove
                if (prev == null)
                    buckets[i] = curr.nextInBucket; // It was the head; shift head forward
                else
                    prev.nextInBucket = curr.nextInBucket; // Bypass curr in the chain
                return true; // Removal successful
            }
            prev = curr; // Move prev forward
            curr = curr.nextInBucket; // Move curr forward
        }
        return false; // Key not found; nothing removed
    }

    public boolean containsKey(K key) {
        return get(key) != null; // Key exists if get() finds a node
    }
    
    
}