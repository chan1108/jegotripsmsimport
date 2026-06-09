package com.chan.jegotripsmsimport.realm;

public final class RealmFileSelection {
    public final boolean valid;
    public final String displayName;
    public final String userId;
    public final String message;

    private RealmFileSelection(boolean valid, String displayName, String userId, String message) {
        this.valid = valid;
        this.displayName = displayName;
        this.userId = userId;
        this.message = message;
    }

    public static RealmFileSelection fromDisplayName(String displayName) {
        try {
            String userId = RealmKeyDeriver.userIdFromFileName(displayName);
            return new RealmFileSelection(true, displayName, userId, "文件已就绪。用户 ID：" + userId);
        } catch (IllegalArgumentException e) {
            return new RealmFileSelection(false, displayName, "", e.getMessage());
        }
    }
}
