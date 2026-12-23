package org.embeddedt.embeddium.impl.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.Set;

/**
 * Obsidian Edition: Celeritas is written for Java 17; Minecraft 1.6.4 runs on Java 8. These are Java 8 versions of the
 * newer library calls Celeritas makes (List.of, List.copyOf, ServiceLoader.findFirst and so on), with the same
 * behaviour: the collections can't be changed, and null elements are refused.
 */
public final class Java8 {
    private Java8() {
    }

    @SafeVarargs
    public static <T> List<T> listOf(T... items) {
        for (T item : items) {
            if (item == null) throw new NullPointerException();
        }
        return items.length == 0 ? Collections.<T>emptyList() : Collections.unmodifiableList(new ArrayList<T>(Arrays.asList(items)));
    }

    @SafeVarargs
    public static <T> Set<T> setOf(T... items) {
        Set<T> set = new LinkedHashSet<T>();
        for (T item : items) {
            if (item == null) throw new NullPointerException();
            if (!set.add(item)) throw new IllegalArgumentException("duplicate element: " + item);
        }
        return Collections.unmodifiableSet(set);
    }

    public static <T> List<T> listCopyOf(Collection<? extends T> items) {
        for (T item : items) {
            if (item == null) throw new NullPointerException();
        }
        return Collections.unmodifiableList(new ArrayList<T>(items));
    }

    public static <T> Set<T> setCopyOf(Collection<? extends T> items) {
        for (T item : items) {
            if (item == null) throw new NullPointerException();
        }
        return Collections.unmodifiableSet(new LinkedHashSet<T>(items));
    }

    public static <K, V> Map<K, V> mapCopyOf(Map<? extends K, ? extends V> map) {
        for (Map.Entry<? extends K, ? extends V> entry : map.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) throw new NullPointerException();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<K, V>(map));
    }

    public static byte[] readAllBytes(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    public static <S> Optional<S> findFirst(ServiceLoader<S> loader) {
        Iterator<S> it = loader.iterator();
        return it.hasNext() ? Optional.of(it.next()) : Optional.<S>empty();
    }

    /** ByteBuffer.slice(index, length) from Java 13: a view of those bytes, in native order like the original. */
    public static ByteBuffer slice(ByteBuffer buffer, int index, int length) {
        ByteBuffer copy = buffer.duplicate();
        copy.limit(index + length);
        copy.position(index);
        return copy.slice().order(buffer.order());
    }
}
