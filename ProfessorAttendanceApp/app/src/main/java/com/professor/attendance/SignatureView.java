package com.professor.attendance;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

public class SignatureView extends View {
    
    private static final float STROKE_WIDTH = 5f;
    private static final float HALF_STROKE_WIDTH = STROKE_WIDTH / 2;
    
    private Paint paint = new Paint();
    private Path path = new Path();
    
    private float lastTouchX;
    private float lastTouchY;
    
    private Bitmap signatureBitmap;
    private Canvas signatureCanvas;
    
    public SignatureView(Context context) {
        super(context);
        init();
    }
    
    public SignatureView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }
    
    public SignatureView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }
    
    private void init() {
        paint.setAntiAlias(true);
        paint.setColor(Color.BLACK);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(STROKE_WIDTH);
        
        setBackgroundColor(Color.WHITE);
    }
    
    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        
        if (signatureBitmap != null) {
            signatureBitmap.recycle();
        }
        
        signatureBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        signatureCanvas = new Canvas(signatureBitmap);
        signatureCanvas.drawColor(Color.WHITE);
    }
    
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        
        if (signatureBitmap != null) {
            canvas.drawBitmap(signatureBitmap, 0, 0, paint);
        }
        
        canvas.drawPath(path, paint);
    }
    
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float eventX = event.getX();
        float eventY = event.getY();
        
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                path.moveTo(eventX, eventY);
                lastTouchX = eventX;
                lastTouchY = eventY;
                return true;
                
            case MotionEvent.ACTION_MOVE:
            case MotionEvent.ACTION_UP:
                // Draw the path on the signature bitmap
                signatureCanvas.drawPath(path, paint);
                
                // Reset path for the next draw
                path.reset();
                path.moveTo(lastTouchX, lastTouchY);
                path.lineTo(eventX, eventY);
                break;
                
            default:
                return false;
        }
        
        lastTouchX = eventX;
        lastTouchY = eventY;
        
        invalidate();
        return true;
    }
    
    public void clear() {
        path.reset();
        
        if (signatureCanvas != null) {
            signatureCanvas.drawColor(Color.WHITE);
        }
        
        invalidate();
    }
    
    public boolean isEmpty() {
        return signatureBitmap == null || 
               signatureBitmap.getWidth() == 0 || 
               signatureBitmap.getHeight() == 0;
    }
    
    public Bitmap getSignatureBitmap() {
        if (signatureBitmap == null) {
            return null;
        }
        
        // Create a copy to avoid modifying the original
        return Bitmap.createBitmap(signatureBitmap);
    }
    
    public void setSignatureColor(int color) {
        paint.setColor(color);
        invalidate();
    }
    
    public void setStrokeWidth(float width) {
        paint.setStrokeWidth(width);
        invalidate();
    }
}
