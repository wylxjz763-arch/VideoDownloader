package com.videodownloader.service;

import android.app.*;
import android.content.Intent;
import android.os.*;
import android.util.Log;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import com.videodownloader.db.DownloadDatabase;
import com.videodownloader.model.DownloadTask;
import com.videodownloader.ui.MainActivity;
import com.videodownloader.utils.FileUtils;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.*;

public class DownloadService extends Service {

    public static final String ACTION_START  = "ACTION_START";
    public static final String ACTION_PAUSE  = "ACTION_PAUSE";
    public static final String ACTION_RESUME = "ACTION_RESUME";
    public static final String ACTION_CANCEL = "ACTION_CANCEL";

    public static final String EXTRA_TASK_ID   = "task_id";
    public static final String EXTRA_URL       = "url";
    public static final String EXTRA_QUALITY   = "quality";
    public static final String EXTRA_FORMAT    = "format";
    public static final String EXTRA_FILE_NAME = "file_name";

    public static final String BROADCAST_PROGRESS = "com.videodownloader.PROGRESS";
    public static final String BROADCAST_COMPLETE = "com.videodownloader.COMPLETE";
    public static final String BROADCAST_FAILED   = "com.videodownloader.FAILED";

    private static final String CHANNEL_ID  = "download_channel";
    private static final int    NOTIF_ID    = 1001;
    private static final String TAG         = "DownloadService";
    private static final int    BUFFER_SIZE = 8192;

    private ExecutorService executor;
    private DownloadDatabase db;
    private final Map<Long, Future<?>> activeFutures = new HashMap<>();
    private final Map<Long, Boolean>   pauseFlags    = new HashMap<>();

    @Override
    public void onCreate() {
        super.onCreate();
        executor = Executors.newFixedThreadPool(3);
        db       = DownloadDatabase.getInstance(this);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_STICKY;
        String action = intent.getAction();
        long   taskId = intent.getLongExtra(EXTRA_TASK_ID, -1);

        if (ACTION_START.equals(action) || ACTION_RESUME.equals(action)) {
            String url      = intent.getStringExtra(EXTRA_URL);
            String fileName = intent.getStringExtra(EXTRA_FILE_NAME);
            pauseFlags.put(taskId, false);
            if (ACTION_RESUME.equals(action)) {
                DownloadTask task = db.getTask(taskId);
                if (task != null) { url = task.getUrl(); fileName = task.getFileName(); }
            }
            startForeground(NOTIF_ID, buildNotification("正在下载...", 0));
            enqueueDownload(taskId, url, fileName);
        } else if (ACTION_PAUSE.equals(action)) {
            pauseFlags.put(taskId, true);
            db.updateStatus(taskId, DownloadTask.STATUS_PAUSED);
        } else if (ACTION_CANCEL.equals(action)) {
            pauseFlags.put(taskId, true);
            Future<?> f = activeFutures.remove(taskId);
            if (f != null) f.cancel(true);
            db.deleteTask(taskId);
            FileUtils.deletePartial(this, taskId);
        }
        return START_STICKY;
    }

    private void enqueueDownload(long taskId, String url, String fileName) {
        Future<?> future = executor.submit(() -> performDownload(taskId, url, fileName));
        activeFutures.put(taskId, future);
    }

    private void performDownload(long taskId, String rawUrl, String fileName) {
        HttpURLConnection conn = null;
        OutputStream out = null;
        InputStream  in  = null;
        try {
            File outputFile = FileUtils.getOutputFile(this, fileName);
            long resumeFrom = outputFile.exists() ? outputFile.length() : 0;
            db.updateStatus(taskId, DownloadTask.STATUS_DOWNLOADING);
            URL url = new URL(rawUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(15_000);
            conn.setReadTimeout(15_000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) VideoDownloader/1.0");
            if (resumeFrom > 0) conn.setRequestProperty("Range", "bytes=" + resumeFrom + "-");
            int responseCode = conn.getResponseCode();
            boolean canResume = (responseCode == HttpURLConnection.HTTP_PARTIAL);
            long contentLength = conn.getContentLengthLong();
            long totalBytes    = canResume ? resumeFrom + contentLength : contentLength;
            db.updateTotalBytes(taskId, totalBytes);
            in  = conn.getInputStream();
            out = new FileOutputStream(outputFile, canResume);
            byte[] buffer    = new byte[BUFFER_SIZE];
            long   d
cat > app/src/main/java/com/videodownloader/ui/MainActivity.java << 'EOF'
package com.videodownloader.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.videodownloader.R;
import com.videodownloader.model.DownloadTask;
import com.videodownloader.service.DownloadService;
import com.videodownloader.db.DownloadDatabase;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText etUrl;
    private Spinner spinnerQuality;
    private Spinner spinnerFormat;
    private Button btnDownload;
    private RecyclerView rvDownloads;
    private DownloadAdapter adapter;
    private DownloadDatabase db;

    private static final String[] QUALITY_OPTIONS = {"Auto","1080p","720p","480p","360p"};
    private static final String[] FORMAT_OPTIONS  = {"mp4","mkv","webm","avi"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        db = DownloadDatabase.getInstance(this);
        initViews();
        loadHistory();
    }

    private void initViews() {
        etUrl          = findViewById(R.id.et_url);
        spinnerQuality = findViewById(R.id.spinner_quality);
        spinnerFormat  = findViewById(R.id.spinner_format);
        btnDownload    = findViewById(R.id.btn_download);
        rvDownloads    = findViewById(R.id.rv_downloads);

        spinnerQuality.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, QUALITY_OPTIONS));
        spinnerFormat.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, FORMAT_OPTIONS));

        rvDownloads.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DownloadAdapter(this, task -> {
            Intent intent = new Intent(this, DownloadService.class);
            if (task.getStatus() == DownloadTask.STATUS_PAUSED) {
                task.setStatus(DownloadTask.STATUS_DOWNLOADING);
                intent.setAction(DownloadService.ACTION_RESUME);
            } else {
                task.setStatus(DownloadTask.STATUS_PAUSED);
                intent.setAction(DownloadService.ACTION_PAUSE);
            }
            intent.putExtra(DownloadService.EXTRA_TASK_ID, task.getId());
            startService(intent);
            adapter.notifyDataSetChanged();
        });
        rvDownloads.setAdapter(adapter);
        btnDownload.setOnClickListener(v -> startDownload());
    }

    private void startDownload() {
        String url = etUrl.getText().toString().trim();
        if (TextUtils.isEmpty(url)) {
            Toast.makeText(this, "请输入视频链接", Toast.LENGTH_SHORT).show();
            return;
        }
        String quality = QUALITY_OPTIONS[spinnerQuality.getSelectedItemPosition()];
        String format  = FORMAT_OPTIONS[spinnerFormat.getSelectedItemPosition()];
        DownloadTask task = new DownloadTask();
        task.setUrl(url);
        task.setQuality(quality);
        task.setFormat(format);
        task.setStatus(DownloadTask.STATUS_PENDING);
        task.setProgress(0);
        task.setFileName("video_" + System.currentTimeMillis() + "." + format);
        long id = db.insertTask(task);
        task.setId(id);
        adapter.addTask(task);
        etUrl.setText("");
        Intent intent = new Intent(this, DownloadService.class);
        intent.setAction(DownloadService.ACTION_START);
        intent.putExtra(DownloadService.EXTRA_TASK_ID, id);
        intent.putExtra(DownloadService.EXTRA_URL, url);
        intent.putExtra(DownloadService.EXTRA_QUALITY, quality);
        intent.putExtra(DownloadService.EXTRA_FORMAT, format);
        intent.putExtra(DownloadService.EXTRA_FILE_NAME, task.getFileName());
        startService(intent);
    }

    private void loadHistory() {
        new Thread(() -> {
            List<DownloadTask> tasks = db.getAllTasks();
            runOnUiThread(() -> adapter.setTasks(tasks));
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadHistory();
    }
}
