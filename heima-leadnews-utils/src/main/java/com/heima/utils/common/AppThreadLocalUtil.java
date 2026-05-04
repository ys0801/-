package com.heima.utils.common;

import com.heima.model.user.pojos.ApUser;

public class AppThreadLocalUtil {
    private static final ThreadLocal<ApUser> APP_USER_THREAD_LOCAL = new ThreadLocal<>();

    public static void setUser(ApUser user) {
        APP_USER_THREAD_LOCAL.set(user);
    }

    public static ApUser getUser() {
        return APP_USER_THREAD_LOCAL.get();
    }

    public static void clear() {
        APP_USER_THREAD_LOCAL.remove();
    }
}
