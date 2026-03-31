package com.example.lab2_hw;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private Button btnRecord;
    private TextView txtOriginal;
    private TextView txtTranslated;
    private Spinner spinnerLanguage;

    private SpeechRecognizer speechRecognizer;
    private Translator translator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Ánh xạ các Widget từ Layout
        btnRecord = findViewById(R.id.btn_record);
        txtOriginal = findViewById(R.id.txt_original);
        txtTranslated = findViewById(R.id.txt_translated);
        spinnerLanguage = findViewById(R.id.spinner_language);

        // 1. Kiểm tra và xin quyền ghi âm (Runtime Permission)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        }

        // 2. Cài đặt bộ nhận diện giọng nói
        setupSpeechRecognizer();

        // 3. Lắng nghe thao tác nhấn và giữ nút để ghi âm
        btnRecord.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN: // Khi nhấn giữ
                        btnRecord.setText("Đang lắng nghe...");
                        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.ENGLISH.toString());
                        speechRecognizer.startListening(intent);
                        break;
                    case MotionEvent.ACTION_UP: // Khi thả tay ra
                        btnRecord.setText("Bắt đầu nói (Tiếng Anh)");
                        speechRecognizer.stopListening();
                        break;
                }
                return false; // Trả về false để các sự kiện click khác (nếu có) vẫn hoạt động
            }
        });
    }

    // Thiết lập đối tượng lắng nghe giọng nói
    private void setupSpeechRecognizer() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {}
            @Override
            public void onBeginningOfSpeech() {}
            @Override
            public void onRmsChanged(float rmsdB) {}
            @Override
            public void onBufferReceived(byte[] buffer) {}
            @Override
            public void onEndOfSpeech() {}
            @Override
            public void onError(int error) {
                txtOriginal.setText("Lỗi nhận diện giọng nói mã số: " + error);
            }

            @Override
            public void onResults(Bundle results) {
                // Nhận kết quả giọng nói
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    String spokenText = matches.get(0);
                    txtOriginal.setText(spokenText); // Hiển thị văn bản gốc

                    // Gọi hàm dịch văn bản
                    prepareTranslationAndTranslate(spokenText);
                }
            }

            @Override
            public void onPartialResults(Bundle partialResults) {}
            @Override
            public void onEvent(int eventType, Bundle params) {}
        });
    }

    // Thiết lập dịch thuật ML Kit
    private void prepareTranslationAndTranslate(String textToTranslate) {
        // Lấy ngôn ngữ đích được chọn từ Spinner
        String targetLanguage;
        int selectedPosition = spinnerLanguage.getSelectedItemPosition();
        if (selectedPosition == 0) {
            targetLanguage = TranslateLanguage.SPANISH;
        } else if (selectedPosition == 1) {
            targetLanguage = TranslateLanguage.FRENCH;
        } else {
            targetLanguage = TranslateLanguage.GERMAN;
        }

        // Tạo cấu hình dịch: Tiếng Anh -> Ngôn ngữ đích
        TranslatorOptions options = new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(targetLanguage)
                .build();

        translator = Translation.getClient(options);

        txtTranslated.setText("Đang tải mô hình ngôn ngữ dịch...");

        // Tải mô hình nếu chưa có trên máy và tiến hành dịch
        translator.downloadModelIfNeeded()
                .addOnSuccessListener(aVoid -> {
                    translator.translate(textToTranslate)
                            .addOnSuccessListener(translatedText -> {
                                txtTranslated.setText(translatedText); // Đưa kết quả ra màn hình
                            })
                            .addOnFailureListener(e -> {
                                txtTranslated.setText("Có lỗi khi đang dịch.");
                            });
                })
                .addOnFailureListener(e -> {
                    txtTranslated.setText("Không thể kết nối tải mô hình dịch.");
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Giải phóng tài nguyên khi đóng ứng dụng
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        if (translator != null) {
            translator.close();
        }
    }
}