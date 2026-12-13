package com.example.uiproject;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

public final class MaskRenderer {
    private MaskRenderer() {}

    public static void draw(Canvas canvas, Path path, MaskStyle style, String emoji, int emojiBgColor){
        RectF box = new RectF();
        path.computeBounds(box, true);

        if(box.isEmpty()) return;

        float margin = Math.max(2f, box.height() * 0.00f);

        box.set((float)Math.floor(box.left - margin),
                (float)Math.floor(box.top - margin),
                (float)Math.floor(box.right + margin),
                (float)Math.floor(box.bottom + margin));

        Paint paint = new Paint();

        paint.setColor(
                style == MaskStyle.BLACK ? Color.BLACK:
                        style == MaskStyle.EMOJI ? (emojiBgColor | 0xFF000000):
                                0xFF999999
        );

        canvas.save();
        canvas.clipRect(box);
        canvas.drawRect(box, paint);

        switch (style){
            case SAFE_BLUR:
                paint.setShader(new LinearGradient(
                        box.left, box.top, box.right, box.bottom,
                        new int[]{
                                0xFFD6D6D6,
                                0xFF8C8C8C,
                                0xFFBDBDBD,
                                0xFF969696,
                                0xFFD1D1D1
                        }, null, Shader.TileMode.CLAMP
                ));
                canvas.drawRect(box, paint);
                break;

            case SAFE_MOSAIC:
                int[] colors = {
                        0xFF777777,
                        0xFFAAAAAA,
                        0xFFCCCCCC,
                        0xFF999999,
                        0xFFE0E0E0
                };
                float tile = Math.max(1f, box.height() / 3f);

                int colums = Math.min(128, Math.max(1, (int)Math.ceil(box.width()/ tile)));

                float w = box.width() / colums;
                float h = box.height() / 3f;

                for (int row = 0; row < 3; row++){
                    for (int col = 0; col<colums; col++){
                        paint.setColor(colors[(row*3+col*7 + col / 3) % colors.length]);
                        canvas.drawRect(box.left + col*w, box.top + row*h, box.left + (col+1)* w, box.top + (row+1)* h, paint);
                    }
                }
                break;

            case EMOJI:
                if (emoji == null || emoji.isEmpty())
                    break;

                paint.setAntiAlias(true);
                paint.setColor(Color.BLACK);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(box.height() * 0.75f);

                float width = paint.measureText(emoji);

                if (width > box.width()){
                    paint.setTextSize(
                            paint.getTextSize()* box.width()/width
                    );
                    width = paint.measureText(emoji);
                }
                if (width<=0 || !Float.isFinite(width))
                    break;
                int count = Math.min(128, Math.max(1, (int)(box.width() / width)));

                float step = box.width() / count;

                float y = box.centerY() - ( paint.ascent() + paint.descent())/ 2f;

                for (int i = 0; i < count; i++){
                    canvas.drawText(emoji, box.left + (i+0.5f)*step, y, paint);
                }
                break;

            default:
                break;
        }

        canvas.restore();
    }
}
