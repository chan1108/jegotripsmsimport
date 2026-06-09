package com.chan.jegotripsmsimport.sms;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Telephony;
import com.chan.jegotripsmsimport.ImportException;
import com.chan.jegotripsmsimport.realm.MessageRecord;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SmsProviderWriter {
    private static final int BULK_INSERT_BATCH_SIZE = 250;

    private final SmsRowMapper mapper = new SmsRowMapper();
    private final SmsImportBatchPlanner planner = new SmsImportBatchPlanner(mapper);

    public SmsImportResult importRows(Context context, List<MessageRecord> records) throws ImportException {
        if (!DefaultSmsAppHelper.isDefaultSmsApp(context)) {
            throw new ImportException("导入前需要先把无忧行短信导入设为默认短信应用。");
        }
        ContentResolver resolver = context.getContentResolver();
        SmsImportPlan plan = planner.plan(records, BULK_INSERT_BATCH_SIZE, loadExistingKeys(resolver));
        int imported = 0;
        int skipped = plan.skipped;
        int failed = 0;
        for (SmsRow[] batch : plan.batches) {
            ContentValues[] values = toValuesArray(batch);
            try {
                int inserted = resolver.bulkInsert(Telephony.Sms.CONTENT_URI, values);
                if (inserted <= 0) {
                    SmsImportResult fallback = insertOneByOne(resolver, values);
                    imported += fallback.imported;
                    failed += fallback.failed;
                } else {
                    imported += Math.min(inserted, batch.length);
                    failed += Math.max(0, batch.length - inserted);
                }
            } catch (RuntimeException e) {
                SmsImportResult fallback = insertOneByOne(resolver, values);
                imported += fallback.imported;
                failed += fallback.failed;
            }
        }
        return new SmsImportResult(imported, skipped, failed);
    }

    private static Set<SmsRowKey> loadExistingKeys(ContentResolver resolver) {
        Set<SmsRowKey> keys = new HashSet<>();
        String[] projection = {
                Telephony.Sms.ADDRESS,
                Telephony.Sms.DATE,
                Telephony.Sms.BODY,
                Telephony.Sms.TYPE
        };
        try (Cursor cursor = resolver.query(Telephony.Sms.CONTENT_URI, projection, null, null, null)) {
            if (cursor == null) {
                return keys;
            }
            int addressIndex = cursor.getColumnIndex(Telephony.Sms.ADDRESS);
            int dateIndex = cursor.getColumnIndex(Telephony.Sms.DATE);
            int bodyIndex = cursor.getColumnIndex(Telephony.Sms.BODY);
            int typeIndex = cursor.getColumnIndex(Telephony.Sms.TYPE);
            if (addressIndex < 0 || dateIndex < 0 || bodyIndex < 0 || typeIndex < 0) {
                return keys;
            }
            while (cursor.moveToNext()) {
                keys.add(SmsRowKey.from(
                        cursor.getString(addressIndex),
                        cursor.getLong(dateIndex),
                        cursor.getString(bodyIndex),
                        cursor.getInt(typeIndex)));
            }
        } catch (RuntimeException ignored) {
            return keys;
        }
        return keys;
    }

    private static ContentValues[] toValuesArray(SmsRow[] rows) {
        ContentValues[] values = new ContentValues[rows.length];
        for (int i = 0; i < rows.length; i++) {
            values[i] = toValues(rows[i]);
        }
        return values;
    }

    private static ContentValues toValues(SmsRow row) {
        ContentValues values = new ContentValues();
        values.put(Telephony.Sms.ADDRESS, row.address);
        values.put(Telephony.Sms.BODY, row.body);
        values.put(Telephony.Sms.DATE, row.date);
        values.put(Telephony.Sms.READ, row.read);
        values.put(Telephony.Sms.TYPE, row.type);
        values.put(Telephony.Sms.SEEN, row.read);
        return values;
    }

    private static SmsImportResult insertOneByOne(ContentResolver resolver, ContentValues[] batch) {
        int imported = 0;
        int failed = 0;
        for (ContentValues values : batch) {
            try {
                Uri inserted = resolver.insert(Telephony.Sms.CONTENT_URI, values);
                if (inserted == null) {
                    failed++;
                } else {
                    imported++;
                }
            } catch (RuntimeException e) {
                failed++;
            }
        }
        return new SmsImportResult(imported, 0, failed);
    }
}
