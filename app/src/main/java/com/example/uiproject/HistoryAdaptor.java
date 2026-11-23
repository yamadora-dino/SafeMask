package com.example.uiproject;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HistoryAdaptor extends RecyclerView.Adapter<HistoryAdaptor.ViewHolder> {
    private File[] files;
    private final Context context;

    //이미지 파일 목록과 Context를 전달 받는 생성자
    public HistoryAdaptor(Context context, File[] files){
        this.context = context;
        this.files = files;
    }

    // history.xml을 불러와 RecyclerVView의 아이템 생성 및 크기 설정
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType){
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.history, parent, false);

        int screenWidth = context.getResources().getDisplayMetrics().widthPixels;

        int itemSize = (screenWidth - dpToPx(40)-dpToPx(24))/2;

        RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(itemSize, itemSize);

        params.setMargins(dpToPx(6), dpToPx(6), dpToPx(6), dpToPx(6));
        view.setLayoutParams(params);
        return new ViewHolder(view);
    }

    //dp 단위를 화면 픽셀 단위로 변환
    private int dpToPx(int dp){
        float density = context.getResources().getDisplayMetrics().density;

        return (int)(dp*density + 0.5f);
    }


    //각 아이템에 이미지와 파일명 작업날짜 연결
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position){
        File file = files[position];

        Bitmap bitmap = HistoryManager.loadThumbnail(file);
        holder.imageView.setImageBitmap(bitmap);

        holder.fileName.setText(file.getName());

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault());
        String workDate = dateFormat.format(new Date(file.lastModified()));
        holder.date.setText(workDate);
    }

    //저장된 전체 이미지 개수 반환
    @Override
    public int getItemCount(){
        return files.length;
    }

    //최근 작업 이미지 목록 갱신
    public void updateFiles(File[] newFiles){
        this.files = newFiles;
        notifyDataSetChanged();
    }

    //아이템의 이미지 및 텍스트 뷰를 보관하여 재사용
    public static class ViewHolder extends RecyclerView.ViewHolder{
        ImageView imageView;
        TextView fileName;
        TextView date;

        public ViewHolder(@NonNull View itemView){
            super(itemView);

            imageView = itemView.findViewById(R.id.historyImage);
            fileName = itemView.findViewById(R.id.historyFileName);
            date = itemView.findViewById(R.id.historyDate);
        }
    }
}
