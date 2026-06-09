package com.chan.jegotripsmsimport.sms;

import com.chan.jegotripsmsimport.realm.MessageRecord;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

final class SmsImportBatchPlanner {
    private final SmsRowMapper mapper;

    SmsImportBatchPlanner(SmsRowMapper mapper) {
        this.mapper = mapper;
    }

    SmsImportPlan plan(List<MessageRecord> records, int batchSize) {
        return plan(records, batchSize, new HashSet<>());
    }

    SmsImportPlan plan(List<MessageRecord> records, int batchSize, Set<SmsRowKey> existingKeys) {
        if (batchSize <= 0) {
            throw new IllegalArgumentException("batchSize must be positive");
        }
        Set<SmsRowKey> seen = new HashSet<>(existingKeys);
        List<SmsRow[]> batches = new ArrayList<>();
        List<SmsRow> current = new ArrayList<>(batchSize);
        int skipped = 0;
        for (MessageRecord record : records) {
            Optional<SmsRow> row = mapper.map(record);
            if (!row.isPresent()) {
                skipped++;
                continue;
            }
            SmsRow smsRow = row.get();
            SmsRowKey key = SmsRowKey.from(smsRow);
            if (!seen.add(key)) {
                skipped++;
                continue;
            }
            current.add(smsRow);
            if (current.size() == batchSize) {
                batches.add(toArray(current));
                current.clear();
            }
        }
        if (!current.isEmpty()) {
            batches.add(toArray(current));
        }
        return new SmsImportPlan(batches, skipped);
    }

    private static SmsRow[] toArray(List<SmsRow> values) {
        return values.toArray(new SmsRow[0]);
    }
}
