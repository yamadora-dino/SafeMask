package com.example.uiproject;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import android.icu.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import yuku.ambilwarna.AmbilWarnaDialog;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_SOURCE_URI = "source_image_uri";

    private static final int MAX_SIDE = 2560;

    private final ExecutorService loader = Executors.newSingleThreadExecutor();

    private CustomCanvasView customCanvasView;
    private ChipGroup summaryChipGroup;
    private TextView hintText;
    private Button btnReset;
    private Button btnDone;
    private Bitmap sourceBitmap;
    //수정
    private Button[] styleButtons;
    private boolean exporting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        customCanvasView = findViewById(R.id.customCanvasView);
        summaryChipGroup = findViewById(R.id.summaryChipGroup);
        hintText = findViewById(R.id.hintText);
        btnReset = findViewById(R.id.btnReset);
        btnDone = findViewById(R.id.btnDone);
        //수정
        styleButtons = new Button[]{
                findViewById(R.id.btnBlack),findViewById(R.id.btnBlur),
                findViewById(R.id.btnMosaic), findViewById(R.id.btnEmoji)
        };
        styleButtons[0].setOnClickListener(v-> selectStyle(MaskStyle.BLACK, null));
        styleButtons[1].setOnClickListener(v-> selectStyle(MaskStyle.SAFE_BLUR, null));
        styleButtons[2].setOnClickListener(v-> selectStyle(MaskStyle.SAFE_MOSAIC, null));
        styleButtons[3].setOnClickListener(v-> showEmojiDialog());
        selectStyle(MaskStyle.BLACK, null);
        //수정끝
        findViewById(R.id.backButton).setOnClickListener(v -> finish());

        View chipContainer = findViewById(R.id.chipContainer);
        summaryChipGroup.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int h = b - t;
            if (h > chipContainer.getMinimumHeight()) chipContainer.setMinimumHeight(h);
        });

        customCanvasView.setOnRegionsChangedListener(regions ->
                showSummaryChips(PersonalDataDetector.summarize(regions)));

        btnReset.setOnClickListener(v -> {
            customCanvasView.resetEdits();
            //수정
            customCanvasView.setEmojiBgColor(0xFFFFE8A1);
            selectStyle(MaskStyle.BLACK, null);
            Toast.makeText(this, "자동 탐지 결과로 되돌렸습니다", Toast.LENGTH_SHORT).show();
        });

        btnDone.setOnClickListener(v -> {
            //btnDone.setEnabled(false); 삭제됨 수정
            if (exporting) return;

            exporting =true;
            setEditingEnabled(false);
            ImageSaver.exportMaskedAsync(this, sourceBitmap, customCanvasView.getRegions(), customCanvasView.getMaskStyle(),
                    customCanvasView.getSelectedEmoji(), customCanvasView.getEmojiBgColor(), maskedUri -> {
                //btnDone.setEnabled(true) 삭제
                if (isFinishing() || isDestroyed()) return;
                exporting = false;
                setEditingEnabled(true);
                //수정끝
                if (maskedUri == null) {
                    Toast.makeText(this, "이미지 생성에 실패했습니다", Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent intent = new Intent(this, ResultActivity.class);
                intent.putExtra(ResultActivity.EXTRA_IMAGE_URI, maskedUri);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(intent);
            });
        });

        Uri sourceUri = getIntent().getParcelableExtra(EXTRA_SOURCE_URI);
        if (sourceUri == null) {
            Toast.makeText(this, "선택된 사진이 없습니다", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        hintText.setText(R.string.hint_loading);
        loader.execute(() -> {
            Bitmap bitmap;
            try {
                bitmap = BitmapLoader.load(this, sourceUri, MAX_SIDE);
            } catch (Exception e) {
                bitmap = null;
            }
            Bitmap loaded = bitmap;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (loaded == null) {
                    Toast.makeText(this, "사진을 불러오지 못했습니다", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                startDetection(loaded);
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        loader.shutdownNow();
    }

    private void startDetection(Bitmap bitmap) {
        sourceBitmap = bitmap;
        PersonalDataDetector.detect(bitmap, new PersonalDataDetector.Callback() {
            @Override
            public void onSuccess(List<MaskRegion> regions) {
                if (isFinishing() || isDestroyed()) return;
                customCanvasView.setData(bitmap, regions);
                hintText.setText(R.string.hint_tap);
                //2줄 삭제 및 수정
                setEditingEnabled(true);

                Map<MaskType, Integer> summary = PersonalDataDetector.summarize(regions);
                Toast.makeText(MainActivity.this, buildNotice(summary), Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(Exception e) {
                if (isFinishing() || isDestroyed()) return;
                customCanvasView.setData(bitmap, new ArrayList<>());
                hintText.setText(R.string.hint_tap);
                //2줄 삭제됨 +수정
                setEditingEnabled(true);
                Toast.makeText(MainActivity.this, "탐지 실패: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
    //추가 함수
    private void setEditingEnabled(boolean enabled){
        btnReset.setEnabled(enabled);
        btnDone.setEnabled(enabled);
        customCanvasView.setEnabled(enabled);

        for (Button button : styleButtons){
            button.setEnabled(enabled);
        }
    }

    private void selectStyle(MaskStyle style, String emoji){
        customCanvasView.setMaskStyle(style, emoji);

        for (int i=0; i< styleButtons.length; i++){
            boolean selected = i ==style.ordinal();

            styleButtons[i].setBackgroundResource(selected ? R.drawable.round_share
                    : R.drawable.round_save);
            styleButtons[i].setTextColor(selected ? Color.WHITE : 0xFF5787DD);
            styleButtons[i].setSelected(selected);
        }
        styleButtons[3].setText(customCanvasView.getSelectedEmoji() + "\n이모지");
    }

    private void showEmojiDialog(){
        EditText input = new EditText(this);

        input.setSingleLine(true);
        input.setTextSize(28);
        input.setGravity(Gravity.CENTER);
        input.setHint("키보드에서 이모지를 선택하세요.");
        input.setText((customCanvasView.getSelectedEmoji()));
        input.selectAll();

        int[] draftColor = {customCanvasView.getEmojiBgColor()};
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = (int)(20* getResources().getDisplayMetrics().density);
        content.setPadding(padding, padding/2, padding, 0);

        TextView preview = new TextView(this);

        preview.setGravity(Gravity.CENTER);
        preview.setTextSize(26);
        preview.setPadding(0, padding/2, 0, padding/2);
        preview.setText((input.getText().toString()));
        preview.setBackgroundColor(draftColor[0]);

        content.addView(preview);
        content.addView(input);

        Button colorButton = new Button(this);
        colorButton.setText("배경색 선택");
        content.addView(colorButton);

        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {

            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                preview.setText(s.toString());
            }
        });

        colorButton.setOnClickListener(v->{
            InputMethodManager keyboard =(InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (keyboard != null){
                keyboard.hideSoftInputFromWindow(input.getWindowToken(), 0);
            }
            AmbilWarnaDialog picker = new AmbilWarnaDialog(
                    this, draftColor[0], false, new AmbilWarnaDialog.OnAmbilWarnaListener() {
                @Override
                public void onCancel(AmbilWarnaDialog dialog) {

                }

                @Override
                public void onOk(AmbilWarnaDialog dialog, int color) {
                    draftColor[0] = color | 0xFF000000;

                    preview.setBackgroundColor(draftColor[0]);
                }
            }
            );
            picker.show();
        });
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("이모지 가림 설정")
                .setView(content)
                .setPositiveButton("적용", null)
                .setNegativeButton("취소", null)
                .create();
        dialog.show();
        input.requestFocus();

        if (dialog.getWindow() != null){
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }

        input.post(()-> {
            InputMethodManager keyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (keyboard != null){
                keyboard.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
            }
        });

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String emoji = input.getText().toString().trim();

            if (!isSingleEmoji(emoji)){
                input.setError("이모지 한 개를 입력하세요");
                return;
            }
            customCanvasView.setEmojiBgColor(draftColor[0]);
            selectStyle(MaskStyle.EMOJI, emoji);

            dialog.dismiss();
        });
    }

    private boolean isSingleEmoji(String value){
        if (value.isEmpty() || value.length() > 64)
            return false;

        BreakIterator iterator = BreakIterator.getCharacterInstance();
        iterator.setText(value);
        iterator.first();

        if (iterator.next() != value.length())
            return false;
        for (int i = 0; i< value.length();){
            int cp = value.codePointAt(i);

            if (android.icu.lang.UCharacter.hasBinaryProperty(
                    cp, android.icu.lang.UProperty.EMOJI
            ) && !Character.isDigit(cp) && cp!='#' && cp!= '*'){
                return true;
            }
            if (cp == 0x20E3)
                return true;

            i+= Character.charCount(cp);
        }
        return false;
    }
    //수정완료

    private void showSummaryChips(Map<MaskType, Integer> summary) {
        summaryChipGroup.removeAllViews();
        if (summary.isEmpty()) {
            Chip chip = new Chip(this);
            chip.setText("탐지된 개인정보 없음");
            summaryChipGroup.addView(chip);
            return;
        }
        for (Map.Entry<MaskType, Integer> e : summary.entrySet()) {
            Chip chip = new Chip(this);
            chip.setText(e.getKey().getDisplayName() + " " + e.getValue());
            chip.setChipBackgroundColor(ColorStateList.valueOf(e.getKey().getColor()));
            chip.setTextColor(Color.WHITE);
            summaryChipGroup.addView(chip);
        }
    }

    private String buildNotice(Map<MaskType, Integer> summary) {
        if (summary.isEmpty()) return "가릴 개인정보를 찾지 못했습니다";
        List<String> parts = new ArrayList<>();
        for (Map.Entry<MaskType, Integer> e : summary.entrySet()) {
            parts.add(e.getKey().getDisplayName() + " " + e.getValue() + "건");
        }
        return TextUtils.join(", ", parts) + "을 가렸습니다";
    }
}
