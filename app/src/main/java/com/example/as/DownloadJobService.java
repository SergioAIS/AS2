package com.example.as;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.example.as.model.FileItem;

public class DownloadJobService extends JobService {

    @Override
    public boolean onStartJob(JobParameters params) {
        new Thread(() -> {
            boolean retried = false;

            for (FileItem item : MainActivity.fileListStatic) {
                if (item.getStatus() == FileItem.DownloadStatus.FAILED) {
                    retried = true;
                    int index = MainActivity.fileListStatic.indexOf(item);
                    new Thread(() -> {
                        new MainActivity().simulateDownload(item, index);
                    }).start();
                }
            }

            boolean finalRetried = retried;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (finalRetried) {
                    Toast.makeText(getApplicationContext(),
                            "JobScheduler: reintentando descargas fallidas...",
                            Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getApplicationContext(),
                            "JobScheduler: no había descargas pendientes",
                            Toast.LENGTH_SHORT).show();
                }
            });

            jobFinished(params, false);
        }).start();

        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
