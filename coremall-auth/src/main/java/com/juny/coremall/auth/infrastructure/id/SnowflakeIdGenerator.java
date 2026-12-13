package com.juny.coremall.auth.infrastructure.id;


import java.util.concurrent.locks.LockSupport;

/**
 * 雪花算法
 * Created by jun.Y on 2026/12/13
 */
public final class SnowflakeIdGenerator {

    private static final long EPOCH = 1704067200000L;
    private static final long WORKER_ID_BITS = 10L;
    private static final long SEQUENCE_BITS = 12L;
    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);
    private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;
    private static final long TIMESTAMP_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;
    private static final long MAX_BACKWARD_WAIT_MS = 5L;
    private static final long MAX_TIMESTAMP_DELTA = 1L << 41;

    private final long workerId;
    private long lastTimestamp = -1L;
    private long sequence = 0L;

    public SnowflakeIdGenerator(long workerId) {
        if (workerId < 0 || workerId > MAX_WORKER_ID) {
            throw new IllegalArgumentException(
                    "workerId must be in [0, " + MAX_WORKER_ID + "], got " + workerId);
        }
        this.workerId = workerId;
    }

    public synchronized long nextId() {
        long now = System.currentTimeMillis();

        if (now - EPOCH >= MAX_TIMESTAMP_DELTA) {
            throw new IllegalStateException("snowflake epoch exhausted");
        }

        if (now < lastTimestamp) {
            long offset = lastTimestamp - now;
            if (offset <= MAX_BACKWARD_WAIT_MS) {
                LockSupport.parkNanos(offset * 1_000_000L);
                now = System.currentTimeMillis();
            }
            if (now < lastTimestamp) {
                throw new ClockBackwardsException(
                        "clock moved backwards by " + offset + "ms");
            }
        }

        if (now == lastTimestamp) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                now = waitNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = now;
        return ((now - EPOCH) << TIMESTAMP_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    private long waitNextMillis(long lastTimestamp) {
        long now = System.currentTimeMillis();
        while (now <= lastTimestamp) {
            now = System.currentTimeMillis();
        }
        return now;
    }
}