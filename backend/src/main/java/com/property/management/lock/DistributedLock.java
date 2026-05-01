package com.property.management.lock;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public interface DistributedLock {

    boolean tryLock(String key, long waitTime, long leaseTime, TimeUnit unit) throws InterruptedException;

    void lock(String key, long leaseTime, TimeUnit unit);

    void unlock(String key);

    boolean isLocked(String key);

    <T> T executeWithLock(String key, long waitTime, long leaseTime, TimeUnit unit, 
                           Supplier<T> supplier, String errorMessage);

    void executeWithLock(String key, long waitTime, long leaseTime, TimeUnit unit, 
                          Runnable runnable, String errorMessage);
}
