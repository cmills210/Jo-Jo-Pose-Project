package com.google.mlkit.vision.demo.java.posedetector;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.graphics.Bitmap;
import android.graphics.RectF;
import com.google.mlkit.vision.demo.GraphicOverlay;
import com.google.mlkit.vision.pose.Pose;
import com.google.mlkit.vision.pose.PoseLandmark;

import java.util.List;

public class PoseHudGraphic extends GraphicOverlay.Graphic {

    private static final float CONFIDENCE_THRESHOLD = 0.75f;
    private static final int TOTAL_LANDMARKS = 33;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final float density;

    private int visibility = 0;
    private int visibleLandmarks = 0;
    private int fps = 0;
    private int frameCount = 0;

    private long fpsStartTime = SystemClock.elapsedRealtime();
    private long lastUpdateTime = -200;

    private boolean personDetected = false;

    private String fpsText = "0 FPS";
    private String visibilityText = "0%";
    private String landmarkText = "0 / 33 landmarks";

    private int similarityScore = -1;
    private String similarityText = "--%";

    private Bitmap referencePhoto;
    private final RectF photoBounds = new RectF();

    private final Paint photoPaint =
            new Paint(Paint.FILTER_BITMAP_FLAG);

    public PoseHudGraphic(GraphicOverlay overlay) {
        super(overlay);

        density = overlay.getResources()
                .getDisplayMetrics().density;
    }

    public void update(
            Pose pose,
            PoseSimilarityCalculator calculator) {

        long now = SystemClock.elapsedRealtime();

        // Calculate actual pose inference FPS.
        frameCount++;

        long elapsed = now - fpsStartTime;

        if (elapsed >= 1000) {
            fps = Math.round(frameCount * 1000f / elapsed);
            fpsText = fps + " FPS";

            frameCount = 0;
            fpsStartTime = now;
        }

        // Refresh displayed visibility at most five times per second.
        if (now - lastUpdateTime < 200) {
            return;
        }

        lastUpdateTime = now;

        List<PoseLandmark> landmarks = pose.getAllPoseLandmarks();

        personDetected = !landmarks.isEmpty();
        visibleLandmarks = 0;

        for (PoseLandmark landmark : landmarks) {
            if (landmark.getInFrameLikelihood()
                    >= CONFIDENCE_THRESHOLD) {

                visibleLandmarks++;
            }
        }

        visibility = Math.round(
                visibleLandmarks * 100f / TOTAL_LANDMARKS);

        visibilityText = visibility + "%";

        landmarkText = visibleLandmarks
                + " / 33 landmarks";

        similarityScore = calculator.calculateSimilarity(pose);

        similarityText = similarityScore >= 0
                ? similarityScore + "%"
                : "--%";
    }

    public void setReferencePhoto(Bitmap photo) {
        referencePhoto = photo;

        similarityScore = 100;
        similarityText = "100%";

        lastUpdateTime = -200;
    }

    @Override
    public void draw(Canvas canvas) {

        float margin = dp(12);
        float left = margin;
        float right = canvas.getWidth() - margin;
        float bottom = canvas.getHeight() - dp(72);
        float top = bottom - dp(148);

        // Semi-transparent HUD background.
        paint.setColor(Color.argb(210, 20, 23, 30));

        canvas.drawRoundRect(
                left, top, right, bottom,
                dp(12), dp(12), paint);

        // Application title.
        drawLabel(canvas, "JOJO POSE",
                left + dp(14), top + dp(24),
                18, Color.rgb(213, 181, 255));

        // FPS indicator.
        paint.setTextSize(dp(13));

        drawLabel(canvas, fpsText,
                right - dp(14) - paint.measureText(fpsText),
                top + dp(24),
                13, Color.WHITE);

        // Tracking status.
        String status;
        int statusColor;

        if (!personDetected) {
            status = "No person detected";
            statusColor = Color.rgb(248, 113, 113);
        } else if (visibility < 80) {
            status = "Improve body visibility";
            statusColor = Color.rgb(251, 191, 36);
        } else {
            status = "Tracking active";
            statusColor = Color.rgb(74, 222, 128);
        }

        drawLabel(canvas, status,
                left + dp(14), top + dp(48),
                14, statusColor);

        // Visibility score.
        drawLabel(canvas, "Landmark visibility",
                left + dp(14), top + dp(76),
                13, Color.LTGRAY);

        drawLabel(canvas, visibilityText,
                left + dp(14), top + dp(110),
                28, statusColor);

        drawLabel(canvas, landmarkText,
                left + dp(14), top + dp(130),
                12, Color.LTGRAY);

        // Placeholder until the recognition engine is connected.
        float secondColumn = left + (right - left) * 0.55f;

        drawLabel(canvas, "Pose similarity",
                secondColumn, top + dp(76),
                13, Color.LTGRAY);

        int similarityColor;

        if (similarityScore >= 85) {
            similarityColor = Color.rgb(74, 222, 128);
        } else if (similarityScore >= 70) {
            similarityColor = Color.rgb(251, 191, 36);
        } else if (similarityScore >= 0) {
            similarityColor = Color.rgb(248, 113, 113);
        } else {
            similarityColor = Color.LTGRAY;
        }

        drawLabel(canvas, similarityText,
                secondColumn, top + dp(110),
                28, similarityColor);

        if (referencePhoto != null) {

            float scale = Math.min(
                    dp(100) / referencePhoto.getWidth(),
                    dp(120) / referencePhoto.getHeight());

            float photoWidth =
                    referencePhoto.getWidth() * scale;

            float photoHeight =
                    referencePhoto.getHeight() * scale;

            photoBounds.set(
                    right - photoWidth,
                    top - dp(8) - photoHeight,
                    right,
                    top - dp(8));

            canvas.drawBitmap(
                    referencePhoto,
                    null,
                    photoBounds,
                    photoPaint);
        }

    }

    private float dp(float value) {
        return value * density;
    }

    private void drawLabel(
            Canvas canvas,
            String text,
            float x,
            float y,
            float size,
            int color) {

        paint.setColor(color);
        paint.setTextSize(dp(size));

        canvas.drawText(text, x, y, paint);
    }
}
