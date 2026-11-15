package com.example.uiproject;

import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.uiproject.databinding.ActivityResultBinding;

import java.io.InputStream;
import java.io.OutputStream;

public class ResultActivity extends AppCompatActivity {

    private ActivityResultBinding binding;
    private Uri imageUri;

    //[통합] 팀원과 이미지 전달 키 통일해야함
    public static final String EXTRA_IMAGE_URI = "masked_image_uri";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityResultBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        loadImage();

        binding.saveButton.setOnClickListener(v -> saveImage());
        binding.shareButton.setOnClickListener(v -> shareImage());

        //[나중] 뒤로 가기 기능 연결
    }

    //결과 이미지 표시
    private void loadImage() {
        //[통합] 마스킹 완료 이미지 Uri 전달받기
        imageUri = getIntent().getParcelableExtra(EXTRA_IMAGE_URI);

        try {
            if (imageUri == null) {
                throw new Exception("이미지 없음");
            }
            //imageUri에서 데이터를 가져온 뒤에 화면에 표시할 수 있는 Bitmap 객체로 변환
            try (InputStream input =
                         getContentResolver().openInputStream(imageUri)) {
                Bitmap bitmap = BitmapFactory.decodeStream(input);

                if (bitmap == null) {
                    throw new Exception("이미지 읽기 실패");
                }
                binding.imageView.setImageBitmap(bitmap);
            }

            // 성공하면 successText는 XML 설정 그대로 유지

        } catch (Exception e) {
            imageUri = null;
            binding.resultText.setText("이미지를 가져오지 못했습니다");
            binding.resultText.setTextColor(Color.RED);
        }
    }

    //갤러리에 저장
    private void saveImage() {
        if (imageUri == null) {
            showToast("저장할 이미지가 없습니다.");
            return;
        }

        Uri savedUri = null;

        try {
            ContentValues values = new ContentValues();
            // 저장할 파일 이름, 이미지 형식 저장할 폴더 지정
            values.put(MediaStore.Images.Media.DISPLAY_NAME,
                    "SafeMask_" + System.currentTimeMillis() + ".png");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            values.put(MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/SafeMask");
            //갤러리에 저장할 공간 만들기
            savedUri = getContentResolver().insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (savedUri == null) {
                throw new Exception("저장 실패");
            }
            //원본 파일에서 데이터를 읽어 새파일(저장할곳)에 데이터를 씀.
            try (InputStream input = getContentResolver().openInputStream(imageUri);
                 OutputStream output = getContentResolver().openOutputStream(savedUri)) {

                if (input == null || output == null) {
                    throw new Exception("파일 열기 실패");
                }

                byte[] buffer = new byte[8192];
                int size;

                while ((size = input.read(buffer)) != -1) {
                    output.write(buffer, 0, size);
                }
            }

            showToast("갤러리에 저장되었습니다.");

        } catch (Exception e) {
            if (savedUri != null) {
                getContentResolver().delete(savedUri, null, null);
            }
            showToast("저장에 실패했습니다.");
        }

        //[통합] 기존 ImageSaver와 저장 기능 중복 확인
    }

    // 외부 앱 공유
    private void shareImage() {
        if (imageUri == null) {
            showToast("공유할 이미지가 없습니다.");
            return;
        }
        //다른 앱으로 데이터 보내기, 타입 설정, 인텐트에 URI 데이터 넣기, 임시접근권한 부여
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("image/png");
        intent.putExtra(Intent.EXTRA_STREAM, imageUri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        startActivity(Intent.createChooser(intent, "이미지 공유"));

        //[통합]외부 앱에서 접근 가능한 Uri인지 확인
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
//[보안] 메타데이터 제거 여부 확인 필요함