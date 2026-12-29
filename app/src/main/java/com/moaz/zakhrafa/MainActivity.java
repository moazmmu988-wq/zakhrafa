package com.moaz.zakhrafa;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

public class MainActivity extends AppCompatActivity implements ResultAdapter.Listener {

    private static final long DEBOUNCE_MS = 110L;
    private static final Object COMPUTE_TOKEN = new Object();

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final List<StyleResult> all = new ArrayList<>();

    private EditText input;
    private RecyclerView list;
    private View empty;
    private TextView emptyText;
    private TextView count;
    private ResultAdapter adapter;

    private String filter = "all";
    private int generation = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Window window = getWindow();
        window.getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        window.setStatusBarColor(getColor(R.color.bg));
        window.setNavigationBarColor(getColor(R.color.bg));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
        }

        input = findViewById(R.id.input);
        list = findViewById(R.id.list);
        empty = findViewById(R.id.empty);
        emptyText = findViewById(R.id.empty_text);
        count = findViewById(R.id.count);
        ChipGroup chips = findViewById(R.id.chips);

        adapter = new ResultAdapter(this);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            View chip = group.findViewById(checkedIds.get(0));
            Object tag = chip == null ? null : chip.getTag();
            filter = tag == null ? "all" : tag.toString();
            render();
        });

        String initialFilter = getIntent() == null ? null : getIntent().getStringExtra("filter");
        if (initialFilter != null) {
            filter = initialFilter;
            int id = 0;
            if ("ar".equals(initialFilter)) {
                id = R.id.chip_ar;
            } else if ("en".equals(initialFilter)) {
                id = R.id.chip_en;
            } else if ("sym".equals(initialFilter)) {
                id = R.id.chip_sym;
            } else {
                id = R.id.chip_all;
            }
            chips.check(id);
        }

        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                scheduleCompute();
            }
        });

        String prefill = readPrefill();
        if (prefill != null && !prefill.isEmpty()) {
            input.setText(prefill);
            input.setSelection(prefill.length());
        } else {
            render();
        }
    }

    private String readPrefill() {
        if (getIntent() == null) {
            return null;
        }
        String plain = getIntent().getStringExtra("prefill");
        if (plain != null && !plain.isEmpty()) {
            return plain;
        }
        String encoded = getIntent().getStringExtra("prefill_b64");
        if (encoded != null && !encoded.isEmpty()) {
            try {
                return new String(Base64.decode(encoded, Base64.DEFAULT), StandardCharsets.UTF_8);
            } catch (Throwable ignored) {
                return null;
            }
        }
        return null;
    }

    private void scheduleCompute() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        ui.removeCallbacksAndMessages(COMPUTE_TOKEN);
        ui.postDelayed(() -> compute(input.getText().toString().trim()), COMPUTE_TOKEN, DEBOUNCE_MS);
    }

    private void compute(String text) {
        final int gen = ++generation;
        if (text.isEmpty()) {
            all.clear();
            render();
            return;
        }
        final Context appContext = getApplicationContext();
        try {
            worker.execute(() -> {
                List<StyleResult> result;
                boolean failed = false;
                try {
                    result = StyleResult.parse(Decorator.decorateJson(appContext, text));
                } catch (Throwable t) {
                    result = new ArrayList<>();
                    failed = true;
                }
                final List<StyleResult> computed = result;
                final boolean error = failed;
                ui.post(() -> {
                    if (gen != generation || isFinishing() || isDestroyed()) {
                        return;
                    }
                    all.clear();
                    all.addAll(computed);
                    render();
                    if (error) {
                        showMessage(getString(R.string.error));
                    }
                });
            });
        } catch (RejectedExecutionException ignored) {
            // النشاط بيتقفل، مفيش داعي نكمل
        }
    }

    private void render() {
        List<StyleResult> shown = new ArrayList<>();
        for (StyleResult item : all) {
            if ("all".equals(filter) || filter.equals(item.cat)) {
                shown.add(item);
            }
        }
        adapter.submit(shown);

        boolean hasInput = !input.getText().toString().trim().isEmpty();
        count.setText(shown.isEmpty() ? "" : shown.size() + " شكل");
        list.setVisibility(shown.isEmpty() ? View.GONE : View.VISIBLE);
        empty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
        emptyText.setText(hasInput ? R.string.empty_filter : R.string.empty);
    }

    @Override
    public void onCopy(String text, View anchor) {
        ClipboardManager manager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager != null) {
            manager.setPrimaryClip(ClipData.newPlainText("زخرفة", text));
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            anchor.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
        } else {
            anchor.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
        showMessage(getString(R.string.copied));
    }

    private void showMessage(String message) {
        Snackbar bar = Snackbar.make(findViewById(R.id.root), message, Snackbar.LENGTH_SHORT);
        bar.setBackgroundTint(getColor(R.color.gold));
        bar.setTextColor(getColor(R.color.ink));
        bar.show();
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(COMPUTE_TOKEN);
        worker.shutdownNow();
        super.onDestroy();
    }
}
