package com.juny.coremall.user.infrastructure.id;


/**
 * 雪花算法检测到系统时钟回拨时抛出。
 * Created by jun.Y on 2026/12/15
 */
public class ClockBackwardsException extends RuntimeException {
    public ClockBackwardsException(String message) {
        super(message);
    }
}
