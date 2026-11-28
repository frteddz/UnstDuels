package net.unstpvp.duels.util;

@FunctionalInterface
public interface CheckedSupplier<T> {
    T get() throws Exception;
}
