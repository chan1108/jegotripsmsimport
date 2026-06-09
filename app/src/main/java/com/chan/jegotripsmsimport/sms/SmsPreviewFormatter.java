package com.chan.jegotripsmsimport.sms;

import com.chan.jegotripsmsimport.realm.MessageRecord;
import java.util.ArrayList;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class SmsPreviewFormatter {
    private final SmsRowMapper mapper = new SmsRowMapper();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);

    public SmsPreview format(List<MessageRecord> records, int limit) {
        int importable = 0;
        int skipped = 0;
        StringBuilder builder = new StringBuilder();
        builder.append("已解密总数：").append(records.size()).append('\n');

        StringBuilder rows = new StringBuilder();
        List<SmsPreview.Item> items = new ArrayList<>();
        int shown = 0;
        for (int i = 0; i < records.size(); i++) {
            MessageRecord record = records.get(i);
            Optional<SmsRow> row = mapper.map(record);
            boolean isImportable = row.isPresent();
            if (isImportable) {
                importable++;
            } else {
                skipped++;
            }
            if (shown < limit) {
                appendRecord(rows, shown + 1, record, row, isImportable);
                items.add(new SmsPreview.Item(
                        shown + 1,
                        row.map(smsRow -> valueOrDash(smsRow.address)).orElse(valueOrDash(record.userId)),
                        valueOrEmpty(record.displayName),
                        valueOrDash(record.text),
                        record.time > 0 ? dateFormat.format(new Date(record.time)) : "-",
                        record.read,
                        isImportable));
                shown++;
            }
        }

        builder.append("可导入：").append(importable).append('\n');
        builder.append("已跳过：").append(skipped).append('\n');
        builder.append("仅显示前 ").append(Math.min(limit, records.size()))
                .append(" 条，共 ").append(records.size()).append(" 条。")
                .append("\n\n");
        builder.append(rows);
        return new SmsPreview(records.size(), importable, skipped, builder.toString(), items);
    }

    private void appendRecord(
            StringBuilder builder,
            int index,
            MessageRecord record,
            Optional<SmsRow> row,
            boolean importable) {
        builder.append(index).append(". ")
                .append(row
                        .map(smsRow -> SmsAddressNormalizer.displayMapping(record.userId, smsRow.address))
                        .orElse(valueOrDash(record.userId)));
        if (record.displayName != null && !record.displayName.trim().isEmpty()) {
            builder.append(" (").append(record.displayName.trim()).append(")");
        }
        builder.append('\n');
        builder.append("时间：").append(record.time > 0 ? dateFormat.format(new Date(record.time)) : "-")
                .append("  已读：").append(record.read ? "是" : "否")
                .append("  可导入：").append(importable ? "是" : "否")
                .append('\n');
        builder.append(valueOrDash(record.text)).append("\n\n");
    }

    private static String valueOrDash(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "-";
        }
        return value.trim();
    }

    private static String valueOrEmpty(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "";
        }
        return value.trim();
    }
}
