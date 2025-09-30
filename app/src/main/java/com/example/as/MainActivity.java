package com.example.as;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.as.adapter.FileAdapter;
import com.example.as.model.FileItem;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private FloatingActionButton btnDownloadAll;
    private TextView tvGlobalStatus;
    private FileAdapter adapter;
    private List<FileItem> fileList;

    private ExecutorService executorService;
    private Handler progressHandler;
    private AtomicInteger completedDownloads = new AtomicInteger(0);

    private NetworkReceiver networkReceiver;

    public static List<FileItem> fileListStatic;
    public static boolean isConnected = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recyclerView);
        btnDownloadAll = findViewById(R.id.btnDownloadAll);
        tvGlobalStatus = findViewById(R.id.tvGlobalStatus);

        networkReceiver = new NetworkReceiver();

        setupRecyclerView();

        executorService = Executors.newFixedThreadPool(3);

        btnDownloadAll.setOnClickListener(v -> {
            if (!isConnected) {
                Toast.makeText(this, "No hay conexión a Internet", Toast.LENGTH_SHORT).show();
                return;
            }
            downloadAllFiles();
        });

        progressHandler = new Handler(Looper.getMainLooper());
        startGlobalProgressChecker();

        // Job
        JobScheduler jobScheduler = (JobScheduler) getSystemService(JOB_SCHEDULER_SERVICE);
        ComponentName componentName = new ComponentName(this, DownloadJobService.class);

        JobInfo jobInfo = new JobInfo.Builder(1, componentName)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setRequiresCharging(true)
                .setPeriodic(15 * 60 * 1000)
                .build();

        jobScheduler.schedule(jobInfo);
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(networkReceiver, filter);
    }

    @Override
    protected void onStop() {
        super.onStop();
        unregisterReceiver(networkReceiver);
    }

    private void setupRecyclerView() {
        fileList = new ArrayList<>();
        fileList.add(new FileItem("Reporte_Anual.pdf", "5.2 MB"));
        fileList.add(new FileItem("Presentacion_Q3.pptx", "12.8 MB"));
        fileList.add(new FileItem("Dataset_Ventas.csv", "8.1 MB"));
        fileList.add(new FileItem("Logo_Empresa.zip", "1.5 MB"));
        fileList.add(new FileItem("Video_Tutorial.mp4", "55.0 MB"));
        fileList.add(new FileItem("Backup_Codigo.rar", "23.4 MB"));

        fileListStatic = fileList;

        adapter = new FileAdapter(fileList, position -> {
            if (!isConnected) {
                Toast.makeText(this, "No hay conexión a Internet", Toast.LENGTH_SHORT).show();
                return;
            }
            FileItem item = fileList.get(position);
            if (item.getStatus() == FileItem.DownloadStatus.NOT_STARTED) {
                startDownload(item, position);
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    public void simulateDownload(FileItem item, int position) {
        item.setStatus(FileItem.DownloadStatus.DOWNLOADING);
        runOnUiThread(() -> adapter.notifyItemChanged(position));

        try {
            for (int i = 0; i <= 100; i++) {
                if (!isConnected) {
                    item.setStatus(FileItem.DownloadStatus.FAILED);
                    runOnUiThread(() -> adapter.notifyItemChanged(position));
                    return;
                }

                item.setProgress(i);
                runOnUiThread(() -> adapter.notifyItemChanged(position));
                Thread.sleep(50);
            }
            item.setStatus(FileItem.DownloadStatus.COMPLETED);
            completedDownloads.incrementAndGet();
            runOnUiThread(() -> adapter.notifyItemChanged(position));
        } catch (InterruptedException e) {
            item.setStatus(FileItem.DownloadStatus.FAILED);
            Thread.currentThread().interrupt();
        }
    }

    private void startDownload(FileItem item, int position) {
        new Thread(() -> simulateDownload(item, position)).start();
    }

    private void downloadAllFiles() {
        for (int i = 0; i < fileList.size(); i++) {
            FileItem item = fileList.get(i);
            if (item.getStatus() == FileItem.DownloadStatus.NOT_STARTED) {
                final int position = i;
                executorService.submit(() -> simulateDownload(item, position));
            }
        }
    }

    private final Runnable globalProgressChecker = new Runnable() {
        @Override
        public void run() {
            int completed = completedDownloads.get();
            int total = fileList.size();
            tvGlobalStatus.setText(String.format("Descargas: %d/%d", completed, total));

            if (completed < total) {
                progressHandler.postDelayed(this, 1000);
            }
        }
    };

    private void startGlobalProgressChecker() {
        progressHandler.post(globalProgressChecker);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdownNow();
        progressHandler.removeCallbacks(globalProgressChecker);
    }
}
