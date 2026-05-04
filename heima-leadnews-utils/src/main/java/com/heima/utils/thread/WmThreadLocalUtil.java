package com.heima.utils.thread;

import com.heima.model.wemedia.pojos.WmUser;

public class WmThreadLocalUtil {
    private static final ThreadLocal<WmUser> wmThreadLocal = new ThreadLocal<>();

    public static void setUser(WmUser wmUser) {
        wmThreadLocal.set(wmUser);
    }

    public static WmUser getUser() {
        return wmThreadLocal.get();
    }

    public static void clear() {
        wmThreadLocal.remove();
    }
}
