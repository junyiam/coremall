package com.juny.coremall.auth.infrastructure.id;


/**
 *
 * Created by jun.Y on 2026/12/13
 */
public class ClockBackwardsException extends RuntimeException {
    public ClockBackwardsException(String message) {
        super(message);
    }
}
