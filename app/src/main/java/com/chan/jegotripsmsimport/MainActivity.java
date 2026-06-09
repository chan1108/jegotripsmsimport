package com.chan.jegotripsmsimport;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.chan.jegotripsmsimport.realm.MessageRecord;
import com.chan.jegotripsmsimport.realm.RealmFileSelection;
import com.chan.jegotripsmsimport.realm.RealmKeyDeriver;
import com.chan.jegotripsmsimport.realm.RealmMessageReader;
import com.chan.jegotripsmsimport.sms.DefaultSmsAppHelper;
import com.chan.jegotripsmsimport.sms.SmsImportResult;
import com.chan.jegotripsmsimport.sms.SmsPreview;
import com.chan.jegotripsmsimport.sms.SmsPreviewFormatter;
import com.chan.jegotripsmsimport.sms.SmsProviderWriter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int REQUEST_PICK_REALM = 1001;
    private static final int REQUEST_SMS_PERMISSIONS = 1003;
    private static final int COLOR_BACKGROUND = Color.rgb(247, 251, 250);
    private static final int COLOR_INK = Color.rgb(23, 33, 43);
    private static final int COLOR_MUTED = Color.rgb(95, 107, 119);
    private static final int COLOR_LINE = Color.rgb(217, 222, 219);
    private static final int COLOR_BLUE = Color.rgb(31, 111, 235);
    private static final int COLOR_GREEN = Color.rgb(13, 139, 115);
    private static final int COLOR_PINK = Color.rgb(233, 30, 117);
    private static final int COLOR_AMBER = Color.rgb(217, 138, 20);
    private static final int COLOR_PREVIEW = Color.rgb(23, 33, 43);
    private static final int COLOR_DANGER = Color.rgb(195, 72, 91);

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView statusText;
    private TextView selectedFileText;
    private TextView selectedUserText;
    private TextView defaultSmsStatusText;
    private TextView importStepText;
    private LinearLayout previewList;
    private LinearLayout stepOneContent;
    private LinearLayout stepTwoContent;
    private LinearLayout stepThreeContent;
    private TextView stepOneIndicator;
    private TextView stepTwoIndicator;
    private TextView stepThreeIndicator;
    private Button previewButton;
    private Button defaultSmsButton;
    private Button importButton;
    private Uri selectedRealmUri;
    private String selectedRealmName;
    private int expandedStep = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(COLOR_BACKGROUND);
            getWindow().setNavigationBarColor(COLOR_BACKGROUND);
        }
        setContentView(buildContentView());
        updateDefaultSmsStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateDefaultSmsStatus();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PICK_REALM && resultCode == RESULT_OK && data != null) {
            selectedRealmUri = data.getData();
            if (selectedRealmUri != null) {
                try {
                    getContentResolver().takePersistableUriPermission(
                            selectedRealmUri,
                            data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (SecurityException ignored) {
                    // Some document providers grant only transient access for the current process.
                }
            }
            selectedRealmName = displayNameFor(selectedRealmUri);
            RealmFileSelection selection = RealmFileSelection.fromDisplayName(selectedRealmName);
            if (!selection.valid) {
                selectedRealmUri = null;
                selectedRealmName = null;
                selectedFileText.setText(selection.displayName);
                selectedUserText.setText(selection.message);
                renderPreviewPlaceholder("请先选择名为 encrypted_<用户ID>.realm 的文件，再预览短信。");
                statusText.setText(selection.message);
            } else {
                selectedFileText.setText(selection.displayName);
                selectedUserText.setText("用户 ID：" + selection.userId);
                renderPreviewPlaceholder("预览已清空。点击“预览短信”查看解密后的记录。");
                statusText.setText(selection.message);
            }
            updateDefaultSmsStatus();
        }
    }

    private View buildContentView() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(COLOR_BACKGROUND);
        scrollView.setClipToPadding(true);
        applySystemBarPadding(scrollView);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        applyPadding(root, SystemBarPadding.contentRoot(padding));
        scrollView.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout heroCard = cardLayout();
        root.addView(heroCard, matchWidthWithBottom(dp(14)));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        heroCard.addView(topRow, matchWidthWithBottom(dp(16)));

        ImageView appMark = new ImageView(this);
        appMark.setImageResource(R.mipmap.ic_launcher);
        appMark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        appMark.setAdjustViewBounds(false);
        topRow.addView(appMark, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout titleColumn = new LinearLayout(this);
        titleColumn.setOrientation(LinearLayout.VERTICAL);
        titleColumn.setPadding(dp(12), 0, 0, 0);
        topRow.addView(titleColumn, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f));

        TextView title = new TextView(this);
        title.setText("无忧行短信导入");
        title.setTextColor(COLOR_INK);
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setIncludeFontPadding(false);
        titleColumn.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("把无忧行接收到的短信导入安卓本地短信。");
        subtitle.setTextColor(COLOR_MUTED);
        subtitle.setTextSize(13);
        subtitle.setPadding(0, dp(5), 0, 0);
        titleColumn.addView(subtitle);

        defaultSmsStatusText = new TextView(this);
        defaultSmsStatusText.setGravity(Gravity.CENTER);
        defaultSmsStatusText.setTextSize(12);
        defaultSmsStatusText.setTypeface(Typeface.DEFAULT_BOLD);
        defaultSmsStatusText.setPadding(dp(10), dp(7), dp(10), dp(7));
        topRow.addView(defaultSmsStatusText);

        statusText = new TextView(this);
        statusText.setText("请选择 encrypted_<用户ID>.realm 文件开始。");
        statusText.setTextColor(COLOR_INK);
        statusText.setTextSize(15);
        statusText.setLineSpacing(dp(2), 1.0f);
        statusText.setPadding(dp(14), dp(12), dp(14), dp(12));
        statusText.setBackground(rounded(Color.rgb(241, 248, 246), Color.rgb(190, 221, 214), dp(8)));
        heroCard.addView(statusText, matchWidth());

        LinearLayout stepsCard = cardLayout();
        root.addView(stepsCard, matchWidthWithBottom(dp(14)));

        stepsCard.addView(sectionLabel("导入步骤"), matchWidthWithBottom(dp(10)));

        stepOneContent = stepContentLayout();
        TextView fileLabel = sectionLabel("已选文件");
        stepOneContent.addView(fileLabel, matchWidthWithBottom(dp(8)));

        selectedFileText = new TextView(this);
        selectedFileText.setText("尚未选择 Realm 文件");
        selectedFileText.setTextColor(COLOR_INK);
        selectedFileText.setTextSize(17);
        selectedFileText.setTypeface(Typeface.DEFAULT_BOLD);
        selectedFileText.setLineSpacing(dp(2), 1.0f);
        stepOneContent.addView(selectedFileText, matchWidth());

        selectedUserText = new TextView(this);
        selectedUserText.setText("用户 ID 会从 encrypted_<用户ID>.realm 文件名中识别。");
        selectedUserText.setTextColor(COLOR_MUTED);
        selectedUserText.setTextSize(13);
        selectedUserText.setPadding(0, dp(6), 0, dp(14));
        stepOneContent.addView(selectedUserText, matchWidth());

        Button pickButton = new Button(this);
        pickButton.setText("选择无忧行 Realm 文件");
        styleButton(pickButton, COLOR_PINK, false);
        pickButton.setOnClickListener(v -> pickRealmFile());
        stepOneContent.addView(pickButton, matchWidth());

        stepsCard.addView(stepSection(
                1,
                "选择 Realm 文件",
                "文件名必须是 encrypted_<用户ID>.realm。",
                stepOneContent),
                matchWidthWithBottom(dp(9)));

        stepTwoContent = stepContentLayout();
        previewButton = new Button(this);
        previewButton.setText("预览短信");
        previewButton.setEnabled(false);
        styleButton(previewButton, COLOR_INK, true);
        previewButton.setOnClickListener(v -> previewSelectedRealm());
        stepTwoContent.addView(previewButton, matchWidthWithBottom(dp(12)));

        TextView note = new TextView(this);
        note.setText("预览只会解密并显示记录，不会写入系统短信。");
        note.setTextColor(COLOR_MUTED);
        note.setTextSize(13);
        note.setLineSpacing(dp(2), 1.0f);
        stepTwoContent.addView(note, matchWidthWithBottom(dp(12)));

        previewList = new LinearLayout(this);
        previewList.setOrientation(LinearLayout.VERTICAL);
        stepTwoContent.addView(previewList, matchWidth());
        renderPreviewPlaceholder("解密后的短信预览会显示在这里。");

        stepsCard.addView(stepSection(
                2,
                "预览解密短信",
                "写入前先检查前 50 条记录。",
                stepTwoContent),
                matchWidthWithBottom(dp(9)));

        stepThreeContent = stepContentLayout();
        importStepText = new TextView(this);
        importStepText.setText("导入前需要临时把本应用设为默认短信应用。");
        importStepText.setTextColor(COLOR_MUTED);
        importStepText.setTextSize(13);
        importStepText.setLineSpacing(dp(2), 1.0f);
        stepThreeContent.addView(importStepText, matchWidthWithBottom(dp(12)));

        defaultSmsButton = new Button(this);
        defaultSmsButton.setText("设为默认短信应用");
        styleButton(defaultSmsButton, COLOR_AMBER, true);
        defaultSmsButton.setOnClickListener(v -> startActivityForResult(
                DefaultSmsAppHelper.buildDefaultSmsIntent(this),
                DefaultSmsAppHelper.REQUEST_DEFAULT_SMS));
        stepThreeContent.addView(defaultSmsButton, matchWidthWithBottom(dp(8)));

        importButton = new Button(this);
        importButton.setText("导入本机短信");
        styleButton(importButton, COLOR_PINK, false);
        importButton.setOnClickListener(v -> importSelectedRealm());
        stepThreeContent.addView(importButton, matchWidthWithBottom(dp(12)));

        TextView importNote = new TextView(this);
        importNote.setText("导入过程只在本机完成。完成后请到系统设置切回原来的默认短信应用。");
        importNote.setTextColor(COLOR_MUTED);
        importNote.setTextSize(13);
        importNote.setLineSpacing(dp(2), 1.0f);
        stepThreeContent.addView(importNote, matchWidth());

        stepsCard.addView(stepSection(
                3,
                "设为默认并导入",
                "选择 Realm 文件且本应用为默认短信应用后，导入按钮才会可用。",
                stepThreeContent),
                matchWidth());

        updateExpandedStep();

        return scrollView;
    }

    private void applySystemBarPadding(ScrollView scrollView) {
        applyPadding(scrollView, SystemBarPadding.scrollViewport(
                0,
                statusBarHeight(),
                0,
                navigationBarHeight()));
        scrollView.setOnApplyWindowInsetsListener((view, insets) -> {
            applyPadding(view, systemBarPaddingFor(insets));
            return insets;
        });
        scrollView.requestApplyInsets();
    }

    private SystemBarPadding.Padding systemBarPaddingFor(WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Insets systemBars = insets.getInsets(WindowInsets.Type.systemBars());
            return SystemBarPadding.scrollViewport(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom);
        }
        return legacySystemBarPaddingFor(insets);
    }

    @SuppressWarnings("deprecation")
    private SystemBarPadding.Padding legacySystemBarPaddingFor(WindowInsets insets) {
        return SystemBarPadding.scrollViewport(
                insets.getSystemWindowInsetLeft(),
                insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(),
                insets.getSystemWindowInsetBottom());
    }

    private void applyPadding(View view, SystemBarPadding.Padding padding) {
        view.setPadding(padding.left, padding.top, padding.right, padding.bottom);
    }

    private void pickRealmFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_PICK_REALM);
    }

    private void previewSelectedRealm() {
        if (selectedRealmUri == null || selectedRealmName == null) {
            statusText.setText("请先选择 encrypted_<用户ID>.realm 文件。");
            return;
        }
        final String userId;
        try {
            userId = RealmKeyDeriver.userIdFromFileName(selectedRealmName);
        } catch (IllegalArgumentException e) {
            statusText.setText(e.getMessage());
            return;
        }

        previewButton.setEnabled(false);
        importButton.setEnabled(false);
        statusText.setText("正在解密 Realm 文件用于预览...");
        renderPreviewPlaceholder("正在解密 Realm 文件用于预览...");
        executor.execute(() -> {
            try {
                RealmMessageReader reader = new RealmMessageReader();
                List<MessageRecord> records = reader.read(this, selectedRealmUri, userId);
                SmsPreview preview = new SmsPreviewFormatter().format(records, 50);
                mainHandler.post(() -> {
                    renderPreview(preview);
                    statusText.setText("预览已准备好。导入时会写入全部可导入记录，不只前 50 条。");
                    updateDefaultSmsStatus();
                });
            } catch (ImportException e) {
                postPreviewError("解密失败", e.getMessage());
            } finally {
                mainHandler.post(() -> {
                    previewButton.setEnabled(selectedRealmUri != null);
                    updateDefaultSmsStatus();
                });
            }
        });
    }

    private void importSelectedRealm() {
        if (selectedRealmUri == null || selectedRealmName == null) {
            statusText.setText("请先选择 encrypted_<用户ID>.realm 文件。");
            return;
        }
        if (!ensureSmsPermissions()) {
            return;
        }
        if (!DefaultSmsAppHelper.isDefaultSmsApp(this)) {
            statusText.setText("导入前需要先把本应用设为默认短信应用。");
            startActivityForResult(
                    DefaultSmsAppHelper.buildDefaultSmsIntent(this),
                    DefaultSmsAppHelper.REQUEST_DEFAULT_SMS);
            return;
        }

        final String userId;
        try {
            userId = RealmKeyDeriver.userIdFromFileName(selectedRealmName);
        } catch (IllegalArgumentException e) {
            statusText.setText(e.getMessage());
            return;
        }

        importButton.setEnabled(false);
        long startedAt = System.currentTimeMillis();
        statusText.setText("正在从 Realm 导入短信...");
        executor.execute(() -> {
            try {
                RealmMessageReader reader = new RealmMessageReader();
                List<MessageRecord> records = reader.read(this, selectedRealmUri, userId);
                SmsImportResult result = new SmsProviderWriter().importRows(this, records);
                long elapsedMs = System.currentTimeMillis() - startedAt;
                postStatus(result.summary() + "，用时：" + formatElapsed(elapsedMs)
                        + "\n完成后请切回原来的默认短信应用。");
            } catch (ImportException e) {
                postPreviewError("导入失败", e.getMessage());
            } finally {
                mainHandler.post(() -> importButton.setEnabled(true));
            }
        });
    }

    private boolean ensureSmsPermissions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return true;
        }
        String[] permissions = {
                Manifest.permission.READ_SMS,
                Manifest.permission.SEND_SMS,
                Manifest.permission.RECEIVE_SMS,
                Manifest.permission.READ_PHONE_STATE
        };
        for (String permission : permissions) {
            if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(permissions, REQUEST_SMS_PERMISSIONS);
                statusText.setText("请授予短信权限，然后再次点击“导入本机短信”。");
                return false;
            }
        }
        return true;
    }

    private void updateDefaultSmsStatus() {
        boolean isDefault = DefaultSmsAppHelper.isDefaultSmsApp(this);
        defaultSmsButton.setEnabled(!isDefault);
        previewButton.setEnabled(selectedRealmUri != null);
        importButton.setEnabled(isDefault && selectedRealmUri != null);
        String prefix = isDefault ? "默认短信已就绪" : "尚未设为默认短信";
        if (defaultSmsStatusText != null) {
            defaultSmsStatusText.setText(prefix);
            defaultSmsStatusText.setTextColor(isDefault ? COLOR_GREEN : COLOR_AMBER);
            int chipFill = isDefault ? Color.rgb(232, 247, 243) : Color.rgb(255, 248, 232);
            int chipStroke = isDefault ? Color.rgb(169, 223, 210) : Color.rgb(240, 202, 140);
            defaultSmsStatusText.setBackground(rounded(chipFill, chipStroke, dp(999)));
        }
        if (importStepText != null) {
            importStepText.setText(isDefault
                    ? "默认短信应用已就绪。选择 Realm 文件后即可导入。"
                    : "导入前需要临时把本应用设为默认短信应用。");
        }
        if (statusText != null && (statusText.getText() == null || statusText.getText().length() == 0)) {
            statusText.setText(prefix);
        }
    }

    private String displayNameFor(Uri uri) {
        if (uri == null) {
            return "";
        }
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex >= 0) {
                    return cursor.getString(nameIndex);
                }
            }
        }
        String lastSegment = uri.getLastPathSegment();
        return lastSegment == null ? "" : lastSegment;
    }

    private void postStatus(String message) {
        mainHandler.post(() -> statusText.setText(message));
    }

    private String formatElapsed(long elapsedMs) {
        if (elapsedMs < 1000L) {
            return elapsedMs + " 毫秒";
        }
        return String.format(Locale.US, "%.1f 秒", elapsedMs / 1000.0);
    }

    private void postPreviewError(String title, String message) {
        mainHandler.post(() -> {
            statusText.setText(message);
            renderPreviewError(title, message);
        });
    }

    private LinearLayout cardLayout() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(rounded(Color.WHITE, COLOR_LINE, dp(8)));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            card.setElevation(dp(2));
        }
        return card;
    }

    private TextView sectionLabel(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(COLOR_PINK);
        label.setTextSize(11);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        return label;
    }

    private LinearLayout stepContentLayout() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(42), dp(12), 0, 0);
        return content;
    }

    private LinearLayout stepSection(int number, String title, String detail, LinearLayout content) {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setPadding(dp(12), dp(12), dp(12), dp(12));
        section.setBackground(rounded(Color.rgb(250, 252, 251), Color.rgb(228, 233, 231), dp(8)));
        section.setClickable(true);
        section.setOnClickListener(v -> {
            expandedStep = expandedStep == number ? 0 : number;
            updateExpandedStep();
        });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.TOP);
        section.addView(header, matchWidth());

        TextView badge = new TextView(this);
        badge.setText(String.valueOf(number));
        badge.setGravity(Gravity.CENTER);
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(12);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setBackground(rounded(COLOR_INK, Color.TRANSPARENT, dp(999)));
        header.addView(badge, new LinearLayout.LayoutParams(dp(30), dp(30)));

        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.setPadding(dp(10), 0, dp(8), 0);
        header.addView(textColumn, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f));

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextColor(COLOR_INK);
        titleView.setTextSize(14);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setIncludeFontPadding(false);
        textColumn.addView(titleView);

        TextView detailView = new TextView(this);
        detailView.setText(detail);
        detailView.setTextColor(COLOR_MUTED);
        detailView.setTextSize(12);
        detailView.setLineSpacing(dp(2), 1.0f);
        detailView.setPadding(0, dp(4), 0, 0);
        textColumn.addView(detailView);

        TextView indicator = new TextView(this);
        indicator.setGravity(Gravity.CENTER);
        indicator.setTextColor(COLOR_MUTED);
        indicator.setTextSize(22);
        indicator.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(indicator, new LinearLayout.LayoutParams(dp(30), dp(30)));
        setStepIndicator(number, indicator);

        section.addView(content, matchWidth());
        return section;
    }

    private void setStepIndicator(int number, TextView indicator) {
        if (number == 1) {
            stepOneIndicator = indicator;
        } else if (number == 2) {
            stepTwoIndicator = indicator;
        } else if (number == 3) {
            stepThreeIndicator = indicator;
        }
    }

    private void updateExpandedStep() {
        setStepContentVisible(stepOneContent, stepOneIndicator, expandedStep == 1);
        setStepContentVisible(stepTwoContent, stepTwoIndicator, expandedStep == 2);
        setStepContentVisible(stepThreeContent, stepThreeIndicator, expandedStep == 3);
    }

    private void setStepContentVisible(LinearLayout content, TextView indicator, boolean visible) {
        if (content != null) {
            content.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
        if (indicator != null) {
            indicator.setText(visible ? "-" : "+");
        }
    }

    private void renderPreviewPlaceholder(String message) {
        if (previewList == null) {
            return;
        }
        previewList.removeAllViews();
        previewList.addView(previewPlaceholderView(message), matchWidth());
    }

    private TextView previewPlaceholderView(String message) {
        TextView empty = new TextView(this);
        empty.setText(message);
        empty.setTextColor(COLOR_MUTED);
        empty.setTextSize(13);
        empty.setLineSpacing(dp(2), 1.0f);
        empty.setPadding(dp(14), dp(14), dp(14), dp(14));
        empty.setBackground(rounded(Color.rgb(250, 252, 251), Color.rgb(228, 233, 231), dp(8)));
        return empty;
    }

    private void renderPreviewError(String title, String message) {
        if (previewList == null) {
            return;
        }
        previewList.removeAllViews();

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(rounded(Color.rgb(255, 245, 247), Color.rgb(238, 176, 187), dp(8)));

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextColor(COLOR_DANGER);
        titleView.setTextSize(14);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(titleView, matchWidthWithBottom(dp(6)));

        TextView messageView = new TextView(this);
        messageView.setText(message);
        messageView.setTextColor(COLOR_INK);
        messageView.setTextSize(13);
        messageView.setLineSpacing(dp(2), 1.0f);
        card.addView(messageView, matchWidth());

        previewList.addView(card, matchWidth());
    }

    private void renderPreview(SmsPreview preview) {
        previewList.removeAllViews();
        previewList.addView(previewStatsRow(preview), matchWidthWithBottom(dp(10)));
        if (preview.items.isEmpty()) {
            previewList.addView(previewPlaceholderView("没有可预览的短信记录。"), matchWidth());
            return;
        }
        for (SmsPreview.Item item : preview.items) {
            previewList.addView(previewItemCard(item), matchWidthWithBottom(dp(10)));
        }
    }

    private LinearLayout previewStatsRow(SmsPreview preview) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(statChip("总数", String.valueOf(preview.total), COLOR_BLUE), weightedChipParams(0));
        row.addView(statChip("可导入", String.valueOf(preview.importable), COLOR_PINK), weightedChipParams(dp(8)));
        row.addView(statChip("跳过", String.valueOf(preview.skipped), COLOR_AMBER), weightedChipParams(dp(8)));
        return row;
    }

    private LinearLayout previewItemCard(SmsPreview.Item item) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setBackground(rounded(Color.WHITE, item.importable ? Color.rgb(245, 178, 210) : Color.rgb(240, 202, 140), dp(8)));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.TOP);
        card.addView(topRow, matchWidthWithBottom(dp(10)));

        TextView indexBadge = new TextView(this);
        indexBadge.setText(String.valueOf(item.index));
        indexBadge.setGravity(Gravity.CENTER);
        indexBadge.setTextColor(Color.WHITE);
        indexBadge.setTextSize(12);
        indexBadge.setTypeface(Typeface.DEFAULT_BOLD);
        indexBadge.setBackground(rounded(item.importable ? COLOR_PINK : COLOR_AMBER, Color.TRANSPARENT, dp(999)));
        topRow.addView(indexBadge, new LinearLayout.LayoutParams(dp(30), dp(30)));

        LinearLayout titleColumn = new LinearLayout(this);
        titleColumn.setOrientation(LinearLayout.VERTICAL);
        titleColumn.setPadding(dp(10), 0, dp(8), 0);
        topRow.addView(titleColumn, new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f));

        TextView title = new TextView(this);
        title.setText(previewTitle(item));
        title.setTextColor(COLOR_INK);
        title.setTextSize(14);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        titleColumn.addView(title);

        TextView meta = new TextView(this);
        meta.setText(previewMeta(item));
        meta.setTextColor(COLOR_MUTED);
        meta.setTextSize(12);
        meta.setPadding(0, dp(3), 0, 0);
        meta.setSingleLine(true);
        meta.setEllipsize(TextUtils.TruncateAt.END);
        titleColumn.addView(meta);

        TextView status = new TextView(this);
        status.setText(item.importable ? "可导入" : "跳过");
        status.setTextColor(item.importable ? COLOR_PINK : COLOR_AMBER);
        status.setTextSize(11);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(8), dp(5), dp(8), dp(5));
        status.setBackground(rounded(
                item.importable ? Color.rgb(255, 238, 247) : Color.rgb(255, 248, 232),
                item.importable ? Color.rgb(245, 178, 210) : Color.rgb(240, 202, 140),
                dp(999)));
        topRow.addView(status);

        TextView body = new TextView(this);
        body.setText(item.body);
        body.setTextColor(COLOR_INK);
        body.setTextSize(14);
        body.setLineSpacing(dp(3), 1.0f);
        body.setMaxLines(4);
        body.setEllipsize(TextUtils.TruncateAt.END);
        body.setPadding(dp(12), dp(10), dp(12), dp(10));
        body.setBackground(rounded(Color.rgb(247, 251, 250), Color.rgb(228, 233, 231), dp(8)));
        card.addView(body, matchWidth());

        return card;
    }

    private LinearLayout statChip(String label, String value, int color) {
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.VERTICAL);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(8), dp(8), dp(8), dp(8));
        chip.setBackground(rounded(Color.WHITE, color, dp(8)));

        TextView valueText = new TextView(this);
        valueText.setText(value);
        valueText.setTextColor(color);
        valueText.setTextSize(18);
        valueText.setTypeface(Typeface.DEFAULT_BOLD);
        valueText.setGravity(Gravity.CENTER);
        chip.addView(valueText);

        TextView labelText = new TextView(this);
        labelText.setText(label);
        labelText.setTextColor(COLOR_MUTED);
        labelText.setTextSize(10);
        labelText.setGravity(Gravity.CENTER);
        chip.addView(labelText);

        return chip;
    }

    private LinearLayout.LayoutParams weightedChipParams(int leftMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f);
        params.setMargins(leftMargin, 0, 0, 0);
        return params;
    }

    private String previewTitle(SmsPreview.Item item) {
        if (item.displayName != null && !item.displayName.isEmpty()) {
            return item.displayName;
        }
        return item.address;
    }

    private String previewMeta(SmsPreview.Item item) {
        String addressPart = item.displayName != null && !item.displayName.isEmpty()
                ? item.address + " | "
                : "";
        return addressPart + item.formattedTime + " | " + (item.read ? "已读" : "未读");
    }

    private void styleButton(Button button, int color, boolean outlined) {
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setPadding(dp(14), 0, dp(14), 0);
        button.setTextColor(outlined ? color : Color.WHITE);
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[] {-android.R.attr.state_enabled},
                rounded(Color.rgb(238, 242, 240), Color.rgb(214, 218, 216), dp(8)));
        background.addState(new int[] {android.R.attr.state_pressed},
                rounded(adjustColor(color, outlined ? 0.08f : -0.12f), color, dp(8)));
        background.addState(new int[] {},
                rounded(outlined ? Color.WHITE : color, color, dp(8)));
        button.setBackground(background);
    }

    private int adjustColor(int color, float factor) {
        int red = clamp(Color.red(color) + Math.round(255 * factor));
        int green = clamp(Color.green(color) + Math.round(255 * factor));
        int blue = clamp(Color.blue(color) + Math.round(255 * factor));
        return Color.rgb(red, green, blue);
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private GradientDrawable rounded(int fill, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(radius);
        if (stroke != Color.TRANSPARENT) {
            drawable.setStroke(dp(1), stroke);
        }
        return drawable;
    }

    private LinearLayout.LayoutParams matchWidth() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams matchWidthWithBottom(int bottomMargin) {
        LinearLayout.LayoutParams params = matchWidth();
        params.setMargins(0, 0, 0, bottomMargin);
        return params;
    }

    private int statusBarHeight() {
        int resourceId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return resourceId > 0 ? getResources().getDimensionPixelSize(resourceId) : 0;
    }

    private int navigationBarHeight() {
        int resourceId = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
        return resourceId > 0 ? getResources().getDimensionPixelSize(resourceId) : 0;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
