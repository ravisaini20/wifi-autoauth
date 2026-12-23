package app.gauth.wifi;

/** Active-hours arithmetic. Times are minutes after midnight. */
public final class Schedule {
    /** A window such as 22:00 to 06:00 runs over midnight. Equal times mean all day. */
    public static boolean inside(int now, int start, int end) {
        if (start == end) return true;
        return start < end ? now >= start && now < end : now >= start || now < end;
    }

    public static int minutesUntil(int now, int target) {
        return (target - now + 1440) % 1440;
    }
}
