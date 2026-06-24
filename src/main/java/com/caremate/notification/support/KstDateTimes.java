package com.caremate.notification.support;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** MD 18.5 DATETIME → ISO-8601 + KST offset 직렬화 보조. */
public final class KstDateTimes {

    private static final ZoneOffset KST = ZoneOffset.ofHours(9);

    private KstDateTimes() {}

    public static OffsetDateTime toKst(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.atOffset(KST);
    }
}
