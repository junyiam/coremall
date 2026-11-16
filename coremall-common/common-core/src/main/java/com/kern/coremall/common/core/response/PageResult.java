package com.kern.coremall.common.core.response;


import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 *
 * Created by kern on 2026/11/16
 */
@Getter
@RequiredArgsConstructor
public class PageResult<T> implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final List<T> records;
    private final long total;
    private final long pageNo;
    private final long pageSize;
    private final long pages;


    public static <T> PageResult<T> empty(long pageNo, long pageSize) {
        return new PageResult<>(Collections.emptyList(), 0L, pageNo, pageSize, 0L);
    }
}
