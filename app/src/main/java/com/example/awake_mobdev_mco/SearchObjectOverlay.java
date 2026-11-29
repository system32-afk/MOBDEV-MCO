package com.example.awake_mobdev_mco;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class SearchObjectOverlay extends View {

    public static class Box {
        final RectF rect;
        final String label;
        final boolean isTable;

        public Box(RectF rect, String label, boolean isTable) {
            this.rect = rect;
            this.label = label;
            this.isTable = isTable;
        }
    }

    private final Paint boxPaint = new Paint();
    private final Paint textPaint = new Paint();
    private final Paint textBgPaint = new Paint();

    private volatile List<Box> boxes = new ArrayList<>();
    private volatile int imageWidth = 1;
    private volatile int imageHeight = 1;

    public SearchObjectOverlay(Context context, AttributeSet attrs) {
        super(context, attrs);
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(6f);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(42f);
        textBgPaint.setColor(Color.argb(170, 0, 0, 0));
    }

    /** Call on the UI thread with the latest detections and the frame size they were found in. */
    public void setResults(List<Box> newBoxes, int width, int height) {
        boxes = newBoxes;
        imageWidth = width;
        imageHeight = height;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        // Match the preview's default FILL_CENTER scaling so boxes line up with the image
        float scale = Math.max(getWidth() / (float) imageWidth, getHeight() / (float) imageHeight);
        float offsetX = (getWidth() - imageWidth * scale) / 2f;
        float offsetY = (getHeight() - imageHeight * scale) / 2f;

        for (Box box : boxes) {
            RectF r = new RectF(
                    box.rect.left * scale + offsetX,
                    box.rect.top * scale + offsetY,
                    box.rect.right * scale + offsetX,
                    box.rect.bottom * scale + offsetY);

            boxPaint.setColor(box.isTable ? Color.GREEN : Color.YELLOW);
            canvas.drawRect(r, boxPaint);

            float textHeight = textPaint.getTextSize();
            float textBaseline = Math.max(r.top, textHeight);
            canvas.drawRect(r.left, textBaseline - textHeight,
                    r.left + textPaint.measureText(box.label) + 16, textBaseline + 8, textBgPaint);
            canvas.drawText(box.label, r.left + 8, textBaseline, textPaint);
        }
    }
}
