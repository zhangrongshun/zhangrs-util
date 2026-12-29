package io.github.zhangrongshun.util.system;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdkVersionUtilTest {

    @Test
    void parsesMajorVersion() {
        assertEquals(8, JdkVersionUtil.parseMajorVersion("1.8.0_292"));
        assertEquals(8, JdkVersionUtil.parseMajorVersion("1.8.0"));
        assertEquals(9, JdkVersionUtil.parseMajorVersion("9.0.4"));
        assertEquals(11, JdkVersionUtil.parseMajorVersion("11.0.12"));
        assertEquals(17, JdkVersionUtil.parseMajorVersion("17"));
        assertEquals(25, JdkVersionUtil.parseMajorVersion("25.0.5.0.3"));
    }

    @Test
    void runtimeVersionIsConsistent() {
        int major = JdkVersionUtil.getMajorVersion();
        assertTrue(major >= 8);
        assertEquals(major >= 9, JdkVersionUtil.isJdk9OrLater());
    }
}
