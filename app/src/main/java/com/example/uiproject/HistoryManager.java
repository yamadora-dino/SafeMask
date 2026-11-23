package com.example.uiproject;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.UUID;

import kotlin.io.path.IllegalFileNameException;

public class HistoryManager {

    private static final String FOLDER = "history";
    //1. 가림 완료 이미지를 앱 내부 저장소에 저장하는 기능
    public static File saveHistoryImage(Context context, Bitmap bitmap)
    throws IOException {
        if (bitmap == null)
            throw new IllegalArgumentException("이미지가 없습니다.");

        File dir = new File(context.getFilesDir(), FOLDER);

        if (!dir.exists() && !dir.mkdirs())
            throw new IOException("폴더 생성 실패");

        File file = new File(dir, UUID.randomUUID().toString() + ".png");

        try (FileOutputStream out = new FileOutputStream(file)){
            boolean success = bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);

            if (!success) {
                throw new IOException("이미지 저장 실패");
            }
        } catch (IOException e) {
            file.delete();
            throw e;
        }
        return file;

    }

    //2. 저장된 이미지를 최신순으로 가져오기
    public static File[] getHistory(Context context) {
        File dir = new File(context.getFilesDir(), FOLDER);

        if (!dir.exists()) {
            return new File[0];
        }

        File[] files = dir.listFiles(file -> file.isFile() && file.getName().endsWith(".png"));

        if (files == null)
            return new File[0];

        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());

        return files;
    }
    //3. 이미지 썸네일 만들기
    public static Bitmap loadThumbnail(File file){
        if (file == null || !file.exists())
            return null;

        BitmapFactory.Options options = new BitmapFactory.Options();

        options.inJustDecodeBounds = true;

        BitmapFactory.decodeFile(file.getAbsolutePath(), options);

        if (options.outWidth <= 0 || options.outHeight <= 0)
            return null;

        int sampleSize = 1;

        while (options.outWidth/ sampleSize > 300 || options.outHeight / sampleSize > 300) {
            sampleSize *= 2;
        }

        options.inJustDecodeBounds = false;
        options.inSampleSize = sampleSize;

        return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
    }
}
