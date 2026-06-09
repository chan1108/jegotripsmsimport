package com.chan.jegotripsmsimport.sms;

import java.util.List;

final class SmsImportPlan {
    final List<SmsRow[]> batches;
    final int skipped;

    SmsImportPlan(List<SmsRow[]> batches, int skipped) {
        this.batches = batches;
        this.skipped = skipped;
    }
}
