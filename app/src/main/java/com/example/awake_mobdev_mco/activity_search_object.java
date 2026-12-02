package com.example.awake_mobdev_mco;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.tasks.components.containers.Category;
import com.google.mediapipe.tasks.components.containers.Detection;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector;
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetectorResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class activity_search_object extends AppCompatActivity {

    private static final String TAG = "ObjectScanner";
    private static final int CAMERA_REQUEST_CODE = 101;
    private static final String MODEL_FILE = "efficientdet_lite0.tflite";
    private static final String TABLE_LABEL = "dining table";

    private static final List<String> ITEMS = Arrays.asList(
            "book",
            "bottle",
            "cup",
            "cell phone",
            "laptop",
            "keyboard",
            "mouse",
            "clock",
            "scissors"
    );

    private volatile String target;

    private PreviewView cameraPreview;
    private SearchObjectOverlay overlay;
    private TextView resultText;
    private Button takePicBtn;
    private TextView textView2;
    private Button newTargetBtn;
    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;

    private ObjectDetector objectDetector;
    private ExecutorService analysisExecutor;
    private volatile boolean targetFound = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private volatile String lastStatus = "Starting camera...";

    private long alarmId = -1;
    private boolean fromAlarm = false;
    private boolean isDailyChallenge = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate reached");
        setContentView(R.layout.activity_search_object);

        alarmId = getIntent().getLongExtra("ALARM_ID", -1);
        fromAlarm = getIntent().getBooleanExtra("FROM_ALARM", false);
        isDailyChallenge = getIntent().getBooleanExtra("DAILY_CHALLENGE", false);

        cameraPreview = findViewById(R.id.cameraPreview);
        overlay = findViewById(R.id.overlay);
        resultText = findViewById(R.id.resultText);
        takePicBtn = findViewById(R.id.takePicBtn);
        textView2 = findViewById(R.id.textView2);
        newTargetBtn = findViewById(R.id.newTargetBtn);

        analysisExecutor = Executors.newSingleThreadExecutor();
        setupDetector();
        pickNewTarget();

        // Prevent backing out of object detection if launched from a ringing alarm
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!fromAlarm) {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        takePicBtn.setOnClickListener(v -> {
            if (targetFound) {
                takePicBtn.setEnabled(false);

                // Stop alarm audio, vibration, and notification upon successful object detection
                AlarmAlertController.stopAlert(this, (int) alarmId);

                Toast.makeText(this, "Found the " + target + "!", Toast.LENGTH_SHORT).show();

                handler.postDelayed(() -> {
                    Intent nextIntent;
                    if (!fromAlarm || isDailyChallenge) {
                        nextIntent = new Intent(this, activity_daily_math.class);
                    } else {
                        nextIntent = new Intent(this, activity_today.class);
                    }
                    startActivity(nextIntent);
                    finish();
                }, 750);
            } else {
                Toast.makeText(this, "Keep looking for the " + target + "!", Toast.LENGTH_SHORT).show();
            }
        });

        newTargetBtn.setOnClickListener(v -> {
            handler.removeCallbacksAndMessages(null); // cancel any pending navigation
            takePicBtn.setEnabled(true);
            targetFound = false;
            overlay.setResults(new ArrayList<>(), 1, 1); // clear old boxes
            pickNewTarget();
        });

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_REQUEST_CODE);
        }
    }

    private void pickNewTarget() {
        String newTarget;
        do {
            newTarget = ITEMS.get(new Random().nextInt(ITEMS.size()));
        } while (ITEMS.size() > 1 && newTarget.equals(target));

        target = newTarget;
        textView2.setText("Find the " + target);
        lastStatus = "Find the " + target;
        resultText.setText(lastStatus);
    }

    private void setupDetector() {
        try {
            ObjectDetector.ObjectDetectorOptions options = ObjectDetector.ObjectDetectorOptions.builder()
                    .setBaseOptions(BaseOptions.builder().setModelAssetPath(MODEL_FILE).build())
                    .setRunningMode(RunningMode.IMAGE)
                    .setMaxResults(10)
                    .setScoreThreshold(0.5f)
                    .build();
            objectDetector = ObjectDetector.createFromOptions(this, options);
        } catch (RuntimeException | UnsatisfiedLinkError e) {
            Log.e(TAG, "Failed to load detection library or model", e);
            resultText.setText("Detection unavailable on this device");
        }
    }

    private void startCamera() {
        Log.d(TAG, "startCamera called");
        cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindUseCases(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Toast.makeText(this, "Error starting camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindUseCases(@NonNull ProcessCameraProvider cameraProvider) {
        cameraProvider.unbindAll();

        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(cameraPreview.getSurfaceProvider());

        ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build();
        imageAnalysis.setAnalyzer(analysisExecutor, this::analyzeFrame);

        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                .build();

        cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);
    }

    private void analyzeFrame(@NonNull ImageProxy imageProxy) {
        try {
            if (objectDetector == null) return;

            Bitmap bitmap = imageProxy.toBitmap();
            Matrix matrix = new Matrix();
            matrix.postRotate(imageProxy.getImageInfo().getRotationDegrees());
            Bitmap upright = Bitmap.createBitmap(
                    bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);

            ObjectDetectorResult result = objectDetector.detect(new BitmapImageBuilder(upright).build());

            String currentTarget = target;
            List<SearchObjectOverlay.Box> boxes = new ArrayList<>();
            String topLabel = null;
            boolean foundTarget = false;

            for (Detection detection : result.detections()) {
                Category category = detection.categories().get(0);
                String label = category.categoryName();

                if (!ITEMS.contains(label)) continue; // only list items count

                boolean isTarget = label.equals(currentTarget);

                boxes.add(new SearchObjectOverlay.Box(
                        new RectF(detection.boundingBox()),
                        String.format("%s %.0f%%", label, category.score() * 100),
                        isTarget));

                if (topLabel == null) topLabel = label;
                if (isTarget) foundTarget = true;
            }

            targetFound = foundTarget;

            String status;
            if (foundTarget) {
                status = "Found the " + currentTarget + "!";
            } else if (topLabel != null) {
                status = "I see: " + topLabel;
            } else {
                status = "Looking for the " + currentTarget + "...";
            }
            lastStatus = status;

            final List<SearchObjectOverlay.Box> finalBoxes = boxes;
            final String finalStatus = status;
            final int width = upright.getWidth();
            final int height = upright.getHeight();

            runOnUiThread(() -> {
                overlay.setResults(finalBoxes, width, height);
                resultText.setText(finalStatus);
            });
        } catch (Exception e) {
            Log.e(TAG, "Frame analysis failed", e);
        } finally {
            imageProxy.close();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera();
            } else {
                Toast.makeText(this, "Camera permission is required to use this feature.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (objectDetector != null) objectDetector.close();
        if (analysisExecutor != null) analysisExecutor.shutdown();
    }
}