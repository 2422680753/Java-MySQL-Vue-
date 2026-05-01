package com.property.management.lock;

import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Component
public class RedissonDistributedLock implements DistributedLock {

    @Autowired
    private RedissonClient redissonClient;

    private static final String LOCK_PREFIX = "lock:";

    @Override
    public boolean tryLock(String key, long waitTime, long leaseTime, TimeUnit unit) throws InterruptedException {
        RLock lock = redissonClient.getLock(LOCK_PREFIX + key);
        return lock.tryLock(waitTime, leaseTime, unit);
    }

    @Override
    public void lock(String key, long leaseTime, TimeUnit unit) {
        RLock lock = redissonClient.getLock(LOCK_PREFIX + key);
        lock.lock(leaseTime, unit);
    }

    @Override
    public void unlock(String key) {
        RLock lock = redissonClient.getLock(LOCK_PREFIX + key);
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }

    @Override
    public boolean isLocked(String key) {
        RLock lock = redissonClient.getLock(LOCK_PREFIX + key);
        return lock.isLocked();
    }

    @Override
    public <T> T executeWithLock(String key, long waitTime, long leaseTime, TimeUnit unit,
                                   Supplier<T> supplier, String errorMessage) {
        boolean acquired = false;
        try {
            acquired = tryLock(key, waitTime, leaseTime, unit);
            if (!acquired) {
                throw new LockAcquisitionException(errorMessage != null ? errorMessage : "获取分布式锁失败，请稍后重试");
            }
            return supplier.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LockAcquisitionException("获取锁被中断: " + key);
        } finally {
            if (acquired) {
                unlock(key);
            }
        }
    }

    @Override
    public void executeWithLock(String key, long waitTime, long leaseTime, TimeUnit unit,
                                Runnable runnable, String errorMessage) {
        executeWithLock(key, waitTime, leaseTime, unit, () -> {
            runnable.run();
            return null;
        }, errorMessage);
    }

    public static String getLockKey(Object... parts) {
        return String.join(":", parts);
    }
}
