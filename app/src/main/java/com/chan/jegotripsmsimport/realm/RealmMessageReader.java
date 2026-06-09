package com.chan.jegotripsmsimport.realm;

import android.content.Context;
import android.net.Uri;
import com.chan.jegotripsmsimport.ImportException;
import io.realm.DynamicRealm;
import io.realm.DynamicRealmObject;
import io.realm.Realm;
import io.realm.RealmConfiguration;
import io.realm.RealmResults;
import io.realm.Sort;
import io.realm.exceptions.RealmError;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public final class RealmMessageReader {
    private static final String REALM_CACHE_NAME = "selected-import.realm";

    public List<MessageRecord> read(Context context, Uri sourceUri, String userId) throws ImportException {
        File copiedRealm = copyToCache(context, sourceUri);
        DynamicRealm realm = null;
        try {
            Realm.init(context.getApplicationContext());
            RealmConfiguration config = new RealmConfiguration.Builder()
                    .directory(copiedRealm.getParentFile())
                    .name(copiedRealm.getName())
                    .encryptionKey(RealmKeyDeriver.deriveKey(userId))
                    .build();
            realm = DynamicRealm.getInstance(config);
            if (!realm.getSchema().contains("MessageLog")) {
                throw new ImportException("Realm 数据库中没有 MessageLog 表");
            }
            RealmResults<DynamicRealmObject> results = realm.where("MessageLog")
                    .sort("time", Sort.ASCENDING)
                    .findAll();
            List<MessageRecord> records = new ArrayList<>(results.size());
            for (DynamicRealmObject row : results) {
                records.add(new MessageRecord(
                        getLong(row, "_id"),
                        getString(row, "messageId"),
                        getString(row, "messageType"),
                        getString(row, "text"),
                        getString(row, "userId"),
                        getString(row, "displayName"),
                        getLong(row, "time"),
                        getBoolean(row, "read")));
            }
            return records;
        } catch (ImportException e) {
            throw e;
        } catch (RealmError e) {
            throw new ImportException(realmErrorMessage(e), e);
        } catch (LinkageError e) {
            throw new ImportException(realmNativeMessage(e), e);
        } catch (RuntimeException e) {
            throw new ImportException(realmRuntimeMessage(e), e);
        } finally {
            if (realm != null) {
                realm.close();
            }
        }
    }

    private static File copyToCache(Context context, Uri sourceUri) throws ImportException {
        File target = new File(context.getCacheDir(), REALM_CACHE_NAME);
        try (InputStream input = context.getContentResolver().openInputStream(sourceUri);
             FileOutputStream output = new FileOutputStream(target, false)) {
            if (input == null) {
                throw new ImportException("无法打开已选择的 Realm 文件");
            }
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return target;
        } catch (IOException e) {
            throw new ImportException("无法复制已选择的 Realm 文件", e);
        }
    }

    private static String getString(DynamicRealmObject row, String field) {
        return row.isNull(field) ? null : row.getString(field);
    }

    private static long getLong(DynamicRealmObject row, String field) {
        return row.isNull(field) ? 0L : row.getLong(field);
    }

    private static boolean getBoolean(DynamicRealmObject row, String field) {
        return !row.isNull(field) && row.getBoolean(field);
    }

    private static String realmErrorMessage(RealmError error) {
        String message = messageOf(error);
        if (message.contains("unsupported version")) {
            return "无法打开这个 Realm 文件：当前 Realm 引擎不支持该数据库文件版本。"
                    + "这通常不是用户 ID 或解密密钥错误，而是 Realm 文件格式版本、Realm 库版本和设备页大小之间的兼容性问题。"
                    + "如果当前是在 16KB 页大小的模拟器上，请改用 4KB 页大小的模拟器或真实手机读取这个旧 Realm 文件。"
                    + "原始错误：" + message;
        }
        return "Realm 引擎无法打开该文件。原始错误：" + message;
    }

    private static String realmRuntimeMessage(RuntimeException error) {
        String message = messageOf(error);
        if (message.contains("unsupported version") || message.contains("format version")) {
            return "无法打开这个 Realm 文件：当前 Realm 引擎不支持该数据库文件版本。"
                    + "这不是用户 ID 或解密密钥错误。该文件是 Realm 格式版本 24，当前 APP 内置的 Realm 读取引擎无法读取。"
                    + "需要改用能读取该文件版本的 Realm 引擎，或先在真实手机/Mac 上导出为普通数据后再导入。"
                    + "原始错误：" + message;
        }
        return "无法打开或读取加密 Realm。请检查文件和用户 ID。原始错误：" + message;
    }

    private static String realmNativeMessage(LinkageError error) {
        return "无法加载 Realm 原生库。当前设备或模拟器的内存页大小可能与这个旧版 Realm 引擎不兼容。"
                + "如果是在 16KB 页大小的模拟器上，请改用 4KB 页大小的模拟器或真实手机导入。"
                + "原始错误：" + messageOf(error);
    }

    private static String messageOf(Throwable throwable) {
        String message = throwable.getMessage();
        if (message == null || message.length() == 0) {
            return throwable.getClass().getSimpleName();
        }
        return message;
    }
}
