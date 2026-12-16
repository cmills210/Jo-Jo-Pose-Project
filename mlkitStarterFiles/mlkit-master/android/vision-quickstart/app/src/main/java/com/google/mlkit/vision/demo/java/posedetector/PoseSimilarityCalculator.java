
package com.google.mlkit.vision.demo.java.posedetector;

import android.graphics.PointF;

import com.google.mlkit.vision.pose.Pose;
import com.google.mlkit.vision.pose.PoseLandmark;

import static com.google.mlkit.vision.pose.PoseLandmark.*;

public class PoseSimilarityCalculator {

    private static final float MIN_CONFIDENCE = 0.65f;

    private static final int[][] SEGMENTS = {
            {LEFT_SHOULDER, LEFT_ELBOW},
            {LEFT_ELBOW, LEFT_WRIST},
            {RIGHT_SHOULDER, RIGHT_ELBOW},
            {RIGHT_ELBOW, RIGHT_WRIST},

            {LEFT_HIP, LEFT_KNEE},
            {LEFT_KNEE, LEFT_ANKLE},
            {RIGHT_HIP, RIGHT_KNEE},
            {RIGHT_KNEE, RIGHT_ANKLE},

            {LEFT_SHOULDER, LEFT_HIP},
            {RIGHT_SHOULDER, RIGHT_HIP},

            {LEFT_SHOULDER, RIGHT_SHOULDER},
            {LEFT_HIP, RIGHT_HIP}
    };

    private float[] referenceFeatures;

    public boolean capture(Pose pose) {

        float[] features = extractFeatures(pose);

        if (features == null) {
            return false;
        }

        referenceFeatures = features;

        return true;
    }

    public boolean hasReference() {
        return referenceFeatures != null;
    }

    public int calculateSimilarity(Pose pose) {

        if (!hasReference()) {
            return -1;
        }

        float[] currentFeatures = extractFeatures(pose);

        if (currentFeatures == null) {
            return -1;
        }

        double totalSimilarity = 0;
        double worstSimilarity = 1;

        for (int i = 0; i < currentFeatures.length; i += 2) {

            double dot =
                    referenceFeatures[i] * currentFeatures[i]
                            + referenceFeatures[i + 1]
                            * currentFeatures[i + 1];

            // Prevent floating-point errors.
            dot = Math.max(-1.0, Math.min(1.0, dot));

            double angleError =
                    Math.toDegrees(Math.acos(dot));

            double segmentSimilarity =
                    Math.max(0.0, 1.0 - angleError / 90.0);

            totalSimilarity += segmentSimilarity;

            worstSimilarity = Math.min(
                    worstSimilarity, segmentSimilarity);
        }

        double averageSimilarity =
                totalSimilarity / SEGMENTS.length;

        // Penalize an incorrectly positioned body segment.
        double finalScore =
                0.8 * averageSimilarity
                        + 0.2 * worstSimilarity;

        return (int) Math.round(finalScore * 100);
    }

    private float[] extractFeatures(Pose pose) {

        if (pose == null) {
            return null;
        }

        float[] features = new float[SEGMENTS.length * 2];

        int index = 0;

        for (int[] segment : SEGMENTS) {

            PoseLandmark start =
                    pose.getPoseLandmark(segment[0]);

            PoseLandmark end =
                    pose.getPoseLandmark(segment[1]);

            if (start == null || end == null) {
                return null;
            }

            if (start.getInFrameLikelihood() < MIN_CONFIDENCE
                    || end.getInFrameLikelihood() < MIN_CONFIDENCE) {
                return null;
            }

            PointF a = start.getPosition();
            PointF b = end.getPosition();

            float dx = b.x - a.x;
            float dy = b.y - a.y;

            double length = Math.hypot(dx, dy);

            if (!(length > 0.0001)) {
                return null;
            }

            // Normalize each body segment to unit length.
            features[index++] = (float) (dx / length);
            features[index++] = (float) (dy / length);
        }

        return features;
    }
}
