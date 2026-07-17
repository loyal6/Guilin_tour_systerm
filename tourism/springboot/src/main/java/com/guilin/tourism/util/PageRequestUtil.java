package com.guilin.tourism.util;

import com.guilin.tourism.exception.BusinessException;

public final class PageRequestUtil {
    public static final int MAX_SIZE = 100;

    private PageRequestUtil() {}

    public static void validate(Integer page, Integer size) {
        if (page == null || page < 1) throw new BusinessException(400, "页码必须大于0");
        if (size == null || size < 1 || size > MAX_SIZE)
            throw new BusinessException(400, "每页数量必须在1到" + MAX_SIZE + "之间");
    }
}
