package com.videodownloader.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.*;
import com.videodownloader.model.DownloadTask;
import java.util.ArrayList;
import java.util.List;

public class DownloadDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME    = "downloads.db";
    private static final int    DB_VERSION = 1;

    public static final String TABLE      = "download_tasks";
    public static final String COL_ID     = "_id";
    public static final String COL_URL    = "url";
    public static final String COL_NAME   = "file_name";
    public static final String COL_QUALITY= "quality";
    public static final String COL_FORMAT = "format";
    public static final String COL_STATUS = "status";
    public static final String COL_PROG   = "progress";
    public static final String COL_DL     = "downloaded_bytes";
    public static final String COL_TOTAL  = "total_bytes";
    public static final String COL_CREAT  = "created_at";

    private static volatile DownloadDatabase instance;

    public static DownloadDatabase getInstance(Context ctx) {
        if (instance == null) {
            synchronized (DownloadDatabase.class) {
                if (instance == null)
                    instance = new DownloadDatabase(ctx.getApplicationContext());
            }
        }
        return instance;
    }

    private DownloadDatabase(Context ctx) {
        super(ctx, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " (" +
                COL_ID      + " INTEGER PRIMARY KEY AUTOINCREMENT," +
                COL_URL     + " TEXT NOT NULL," +
                COL_NAME    + " TEXT," +
                COL_QUALITY + " TEXT," +
                COL_FORMAT  + " TEXT," +
                COL_STATUS  + " INTEGER DEFAULT 0," +
                COL_PROG    + " INTEGER DEFAULT 0," +
                COL_DL      + " INTEGER DEFAULT 0," +
                COL_TOTAL   + " INTEGER DEFAULT 0," +
                COL_CREAT   + " INTEGER" +
                ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    public long insertTask(DownloadTask t) {
        ContentValues cv = toValues(t);
        return getWritableDatabase().insert(TABLE, null, cv);
    }

    public DownloadTask getTask(long id) {
        Cursor c = getReadableDatabase().query(TABLE, null,
                COL_ID + "=?", new String[]{String.valueOf(id)},
                null, null, null);
        DownloadTask task = null;
        if (c.moveToFirst()) task = fromCursor(c);
        c.close();
        return task;
    }

    public List<DownloadTask> getAllTasks() {
        List<DownloadTask> list = new ArrayList<>();
        Cursor c = getReadableDatabase().query(TABLE, null,
                null, null, null, null, COL_CREAT + " DESC");
        while (c.moveToNext()) list.add(fromCursor(c));
        c.close();
        return list;
    }

    public void updateStatus(long id, int status) {
        ContentValues cv = new ContentValues();
        cv.put(COL_STATUS, status);
        getWritableDatabase().update(TABLE, cv,
                COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void updateProgress(long id, int progress, long downloadedBytes) {
        ContentValues cv = new ContentValues();
        cv.put(COL_PROG, progress);
        cv.put(COL_DL,   downloadedBytes);
        getWritableDatabase().update(TABLE, cv,
                COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void updateTotalBytes(long id, long totalBytes) {
        ContentValues cv = new ContentValues();
        cv.put(COL_TOTAL, totalBytes);
        getWritableDatabase().update(TABLE, cv,
                COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void updateDownloadedBytes(long id, long downloadedBytes) {
        ContentValues cv = new ContentValues();
        cv.put(COL_DL, downloadedBytes);
        getWritableDatabase().update(TABLE, cv,
                COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void deleteTask(long id) {
        getWritableDatabase().delete(TABLE,
                COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    private ContentValues toValues(DownloadTask t) {
        ContentValues cv = new ContentValues();
        cv.put(COL_URL,     t.getUrl());
        cv.put(COL_NAME,    t.getFileName());
        cv.put(COL_QUALITY, t.getQuality());
        cv.put(COL_FORMAT,  t.getFormat());
        cv.put(COL_STATUS,  t.getStatus());
        cv.put(COL_PROG,    t.getProgress());
        cv.put(COL_DL,      t.getDownloadedBytes());
        cv.put(COL_TOTAL,   t.getTotalBytes());
 
cat > app/src/main/java/com/videodownloader/ui/DownloadAdapter.java << 'EOF'
package com.videodownloader.ui;

import android.content.Context;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.videodownloader.R;
import com.videodownloader.model.DownloadTask;
import java.util.ArrayList;
import java.util.List;

public class DownloadAdapter extends RecyclerView.Adapter<DownloadAdapter.ViewHolder> {

    public interface OnTaskClickListener {
        void onPauseResume(DownloadTask task);
    }

    private final List<DownloadTask>  tasks    = new ArrayList<>();
    private final Context             context;
    private final OnTaskClickListener listener;

    public DownloadAdapter(Context context, OnTaskClickListener listener) {
        this.context  = context;
        this.listener = listener;
    }

    public void setTasks(List<DownloadTask> newTasks) {
        tasks.clear();
        tasks.addAll(newTasks);
        notifyDataSetChanged();
    }

    public void addTask(DownloadTask task) {
        tasks.add(0, task);
        notifyItemInserted(0);
    }

    public void updateTask(long taskId, int progress, int status) {
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId() == taskId) {
                tasks.get(i).setProgress(progress);
                tasks.get(i).setStatus(status);
                notifyItemChanged(i);
                return;
            }
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context)
                .inflate(R.layout.item_download, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        DownloadTask task = tasks.get(position);
        h.tvFileName.setText(task.getFileName());
        h.tvStatus.setText(task.getStatusLabel()
                + "  " + task.getQuality()
                + "  " + task.getFormat().toUpperCase());
        h.progressBar.setProgress(task.getProgress());
        h.tvProgress.setText(task.getProgress() + "%");
        boolean active = task.getStatus() == DownloadTask.STATUS_DOWNLOADING;
        h.btnPauseResume.setText(active ? "暂停" : "继续");
        h.btnPauseResume.setVisibility(
                task.getStatus() == DownloadTask.STATUS_COMPLETED ||
                task.getStatus() == DownloadTask.STATUS_FAILED
                        ? View.GONE : View.VISIBLE);
        h.btnPauseResume.setOnClickListener(v -> listener.onPauseResume(task));
    }

    @Override
    public int getItemCount() { return tasks.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView     tvFileName, tvStatus, tvProgress;
        ProgressBar  progressBar;
        Button       btnPauseResume;

        ViewHolder(View v) {
            super(v);
            tvFileName     = v.findViewById(R.id.tv_file_name);
            tvStatus       = v.findViewById(R.id.tv_status);
            tvProgress     = v.findViewById(R.id.tv_progress);
            progressBar    = v.findViewById(R.id.progress_bar);
            btnPauseResume = v.findViewById(R.id.btn_pause_resume);
        }
    }
}
