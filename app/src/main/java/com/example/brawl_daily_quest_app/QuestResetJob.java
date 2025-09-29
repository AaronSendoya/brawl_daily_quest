package com.example.brawl_daily_quest_app;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class QuestResetJob extends JobService {
    private ExecutorService executor;
    private Future<?> running;

    @Override
    public boolean onStartJob(final JobParameters params) {
        executor = Executors.newSingleThreadExecutor();
        running = executor.submit(new Runnable() {
            @Override
            public void run() {
                try {
                    // Trabajo simulado: regenerar misiones
                    Thread.sleep(1200);

                    // Aviso visible al usuario (UI)
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(QuestResetJob.this,
                                    "🎯 Job: Misiones regeneradas", Toast.LENGTH_SHORT).show();
                        }
                    });

                    // Broadcast interno para que MainActivity actualice su UI
                    Intent i = new Intent(Constants.ACTION_JOB_STATUS);
                    i.putExtra(Constants.EXTRA_MSG, "Job completado: nuevas misiones listas.");
                    sendBroadcast(i);

                } catch (InterruptedException e) {
                    // interrumpido: finalizar silenciosamente
                } finally {
                    jobFinished(params, false);
                }
            }
        });
        // true: el trabajo continúa ejecutándose en background
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        if (running != null) {
            running.cancel(true);
        }
        if (executor != null) {
            executor.shutdownNow();
        }
        // false: no reintentar automáticamente
        return false;
    }
}
