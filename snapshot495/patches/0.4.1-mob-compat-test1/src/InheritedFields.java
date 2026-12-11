package dev.thatredox.chunkynative.util;

import java.lang.reflect.Field;

/** Preserve nearest declaration semantics, while permitting Scene subclasses. */
final class InheritedFields {
    private InheritedFields() {}
    static Field find(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try { return c.getDeclaredField(name); }
            catch (NoSuchFieldException ignored) { /* search inherited declarations */ }
        }
        throw new NoSuchFieldException(name);
    }
}
