package eventmangementsystem.util;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Generic key/value pair used by many class-diagram signatures
 * (diagram: «dataType» KeyValuePair&lt;K, V&gt;, realises java.io.Serializable).
 *
 * SHARED CLASS - replaces the empty, non-generic NetBeans stub. Every team
 * member's code depends on this exact shape, so agree it with the team before
 * changing it.
 *
 * The static helpers below let an ArrayList&lt;KeyValuePair&lt;K, V&gt;&gt;
 * be used where the team previously used a Map (agreed UML convention: no
 * Map fields). They keep keys unique and keep insertion order, so callers do
 * not each repeat their own search loop. They are NOT thread-safe: a caller
 * that shares a list between threads must synchronize on the list.
 */
public class KeyValuePair<K, V> implements Serializable {

    private static final long serialVersionUID = 1L;

    private final K key;
    private V value;

    public KeyValuePair(K key, V value) {
        this.key = key;
        this.value = value;
    }

    public K getKey() {
        return key;
    }

    public V getValue() {
        return value;
    }

    public void setValue(V value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return key + "=" + value;
    }

    // ----- list helpers (replace Map.get / put / remove / containsKey) -----

    /** The pair with this key, or null. */
    /**
     * The pair with this key, or null. Null-safe: a null list or null
     * entries are skipped. Accepts any List so that the many classes that
     * had their own copy of this search can share this one (refactoring:
     * removed 7 duplicated look-up loops).
     */
    public static <K, V> KeyValuePair<K, V> find(
            List<KeyValuePair<K, V>> pairs, K key) {
        if (pairs == null) {
            return null;
        }
        for (KeyValuePair<K, V> pair : pairs) {
            if (pair != null && (pair.key == null ? key == null : pair.key.equals(key))) {
                return pair;
            }
        }
        return null;
    }

    /** The value stored under the key, or null if there is none. */
    public static <K, V> V valueOf(List<KeyValuePair<K, V>> pairs, K key) {
        KeyValuePair<K, V> pair = find(pairs, key);
        return pair == null ? null : pair.value;
    }

    /** The text stored under the key, or "" if there is none (for display). */
    public static <K> String textOf(List<KeyValuePair<K, String>> pairs, K key) {
        String value = valueOf(pairs, key);
        return value == null ? "" : value;
    }

    public static <K, V> boolean containsKey(
            ArrayList<KeyValuePair<K, V>> pairs, K key) {
        return find(pairs, key) != null;
    }

    /**
     * Replaces the value of an existing key in place (its position does not
     * change) or appends a new pair, so a key is never stored twice
     * (like LinkedHashMap.put).
     */
    public static <K, V> void put(
            ArrayList<KeyValuePair<K, V>> pairs, K key, V value) {
        KeyValuePair<K, V> pair = find(pairs, key);
        if (pair == null) {
            pairs.add(new KeyValuePair<>(key, value));
        } else {
            pair.value = value;
        }
    }

    /** Removes the pair with this key; returns its old value or null. */
    public static <K, V> V remove(ArrayList<KeyValuePair<K, V>> pairs, K key) {
        KeyValuePair<K, V> pair = find(pairs, key);
        if (pair == null) {
            return null;
        }
        pairs.remove(pair);
        return pair.value;
    }

    /** All keys in insertion order (copy, safe to iterate while removing). */
    public static <K, V> ArrayList<K> keys(ArrayList<KeyValuePair<K, V>> pairs) {
        ArrayList<K> keys = new ArrayList<>();
        for (KeyValuePair<K, V> pair : pairs) {
            keys.add(pair.key);
        }
        return keys;
    }
}
