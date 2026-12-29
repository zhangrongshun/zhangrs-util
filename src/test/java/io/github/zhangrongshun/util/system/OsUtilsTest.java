package io.github.zhangrongshun.util.system;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OsUtilsTest {

    @Test
    void classifyKnownOs() {
        assertEquals(OsUtils.OsType.WINDOWS, OsUtils.classify("Windows 10"));
        assertEquals(OsUtils.OsType.WINDOWS, OsUtils.classify("Windows Server 2019"));
        assertEquals(OsUtils.OsType.MAC, OsUtils.classify("Mac OS X"));
        assertEquals(OsUtils.OsType.MAC, OsUtils.classify("Darwin"));
        assertEquals(OsUtils.OsType.LINUX, OsUtils.classify("Linux"));
        assertEquals(OsUtils.OsType.UNIX, OsUtils.classify("SunOS"));
        assertEquals(OsUtils.OsType.UNIX, OsUtils.classify("AIX"));
        assertEquals(OsUtils.OsType.UNIX, OsUtils.classify("HP-UX"));
        assertEquals(OsUtils.OsType.UNKNOWN, OsUtils.classify("FreeBSD"));
        assertEquals(OsUtils.OsType.UNKNOWN, OsUtils.classify("unknown-os"));
    }

    @Test
    void currentMatchesActualOs() {
        assertEquals(OsUtils.classify(OsUtils.osName()), OsUtils.current());
        assertEquals(OsUtils.current() == OsUtils.OsType.WINDOWS, OsUtils.isWindows());
        assertEquals(OsUtils.current() == OsUtils.OsType.LINUX, OsUtils.isLinux());
        assertEquals(OsUtils.current() == OsUtils.OsType.MAC, OsUtils.isMac());
    }

    @Test
    void platformProps() {
        assertNotNull(OsUtils.osName());
        assertNotNull(OsUtils.osArch());
        assertNotNull(OsUtils.lineSeparator());
        assertFalse(OsUtils.pathSeparatorChar() == 0);
    }

    @Test
    void classifyRejectsNull() {
        assertThrows(NullPointerException.class, () -> OsUtils.classify(null));
    }
}
