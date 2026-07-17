package com.guilin.tourism.util;

import com.guilin.tourism.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InputSanitizerTest {
    @Test
    void acceptsNormalChineseContent() {
        assertEquals("桂林山水甲天下", InputSanitizer.plainText("桂林山水甲天下", "评价", 100));
    }

    @Test
    void rejectsCommonXssPayloads() {
        assertThrows(BusinessException.class,
                () -> InputSanitizer.richText("<script>alert(1)</script>", "内容", 100));
        assertThrows(BusinessException.class,
                () -> InputSanitizer.richText("<img src=x onerror=alert(1)>", "内容", 100));
        assertThrows(BusinessException.class,
                () -> InputSanitizer.richText("[link](javascript:alert(1))", "内容", 100));
    }
}
