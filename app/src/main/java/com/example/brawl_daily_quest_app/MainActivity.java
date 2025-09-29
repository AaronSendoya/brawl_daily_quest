package com.example.brawl_daily_quest_app;

import static com.example.brawl_daily_quest_app.Constants.ACTION_DEMO_EVENT;
import static com.example.brawl_daily_quest_app.Constants.ACTION_JOB_STATUS;
import static com.example.brawl_daily_quest_app.Constants.EXTRA_MSG;
import static com.example.brawl_daily_quest_app.Constants.JOB_ID_RESET;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class MainActivity extends AppCompatActivity {

    private ProgressBar progressQuest;
    private TextView tvQuestProgress, tvParallelResult, tvEventsLog, tvJobStatus;
    private Button btnStartQuestThread, btnStopQuestThread, btnParallelCompute,
            btnRegisterReceiver, btnUnregisterReceiver, btnSendDemoBroadcast, btnRunJob;

    private Thread questThread;
    private volatile boolean runningQuest = false;
    private Handler mainHandler;

    private ExecutorService pool;
    private BroadcastReceiver dynamicReceiver;
    private boolean isReceiverRegistered = false;
    private ExecutorService collectorSingle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bindViews();
        mainHandler = new Handler(Looper.getMainLooper());
        pool = Executors.newFixedThreadPool(3);
        collectorSingle = Executors.newSingleThreadExecutor();

        initDynamicReceiver();
        wireClicks();
    }

    private void bindViews() {
        progressQuest       = findViewById(R.id.progressQuest);
        tvQuestProgress     = findViewById(R.id.tvQuestProgress);
        tvParallelResult    = findViewById(R.id.tvParallelResult);
        tvEventsLog         = findViewById(R.id.tvEventsLog);
        tvJobStatus         = findViewById(R.id.tvJobStatus);

        btnStartQuestThread     = findViewById(R.id.btnStartQuestThread);
        btnStopQuestThread      = findViewById(R.id.btnStopQuestThread);
        btnParallelCompute      = findViewById(R.id.btnParallelCompute);
        btnRegisterReceiver     = findViewById(R.id.btnRegisterReceiver);
        btnUnregisterReceiver   = findViewById(R.id.btnUnregisterReceiver);
        btnSendDemoBroadcast    = findViewById(R.id.btnSendDemoBroadcast);
        btnRunJob               = findViewById(R.id.btnRunJob);
    }

    private void wireClicks() {
        btnStartQuestThread.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startQuestThread();
            }
        });

        btnStopQuestThread.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopQuestThread();
            }
        });

        btnParallelCompute.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runParallelRewards();
            }
        });

        btnRegisterReceiver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registerDynReceiver();
            }
        });

        btnUnregisterReceiver.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                unregisterDynReceiver();
            }
        });

        btnSendDemoBroadcast.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(ACTION_DEMO_EVENT);
                i.putExtra(EXTRA_MSG, "🐱‍👤 Demo: evento interno de la app");
                i.setPackage(getPackageName());
                sendBroadcast(i);

                try {
                    Intent settings = new Intent(Settings.ACTION_WIRELESS_SETTINGS);
                    startActivity(settings);
                } catch (ActivityNotFoundException e) {
                    prependLog("• No se pudo abrir ajustes de red.");
                }
            }
        });

        btnRunJob.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                scheduleJobNow();
            }
        });
    }

    private void startQuestThread() {
        if (runningQuest) return;
        runningQuest = true;
        progressQuest.setProgress(0);
        tvQuestProgress.setText("Misión: 0%");

        questThread = new Thread(new Runnable() {
            @Override
            public void run() {
                int p = 0;
                try {
                    while (runningQuest && p <= 100) {
                        final int value = p;
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                progressQuest.setProgress(value);
                                tvQuestProgress.setText("Misión: " + value + "%");
                            }
                        });
                        Thread.sleep(120);
                        p += 2;
                    }
                    if (runningQuest) {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                tvQuestProgress.setText("✅ Misión completada");
                            }
                        });
                    }
                } catch (InterruptedException e) {
                } finally {
                    runningQuest = false;
                }
            }
        });
        questThread.start();
    }

    private void stopQuestThread() {
        runningQuest = false;
        if (questThread != null) {
            questThread.interrupt();
            questThread = null;
        }
        tvQuestProgress.setText("⏸️ Misión pausada");
    }

    private void runParallelRewards() {
        tvParallelResult.setText("Calculando recompensas...");
        List<Callable<Integer>> tasks = new ArrayList<Callable<Integer>>();
        tasks.add(new RewardCallable("Quest A", 120));
        tasks.add(new RewardCallable("Quest B", 90));
        tasks.add(new RewardCallable("Quest C", 150));

        final List<Future<Integer>> futures = new ArrayList<Future<Integer>>();
        int i;
        for (i = 0; i < tasks.size(); i++) {
            futures.add(pool.submit(tasks.get(i)));
        }

        collectorSingle.execute(new Runnable() {
            @Override
            public void run() {
                int total = 0;
                final ArrayList<Integer> vals = new ArrayList<Integer>();
                int j;
                for (j = 0; j < futures.size(); j++) {
                    try {
                        Integer v = futures.get(j).get();
                        vals.add(v);
                        total += v;
                    } catch (Exception e) {
                        vals.add(0);
                    }
                }
                final int finalTotal = total;
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        tvParallelResult.setText("⭐ Recompensas: " + vals.toString() + "  |  Total = " + finalTotal);
                    }
                });
            }
        });
    }

    private void initDynamicReceiver() {
        dynamicReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String a = intent.getAction();
                String line = null;

                if (Intent.ACTION_BATTERY_LOW.equals(a)) {
                    line = "🔋 Batería baja: limitar nuevas misiones largas.";
                } else if (Intent.ACTION_POWER_CONNECTED.equals(a)) {
                    line = "⚡ Cargando: se permiten misiones largas.";
                } else if (Intent.ACTION_AIRPLANE_MODE_CHANGED.equals(a)) {
                    boolean on = Settings.Global.getInt(
                            getContentResolver(),
                            Settings.Global.AIRPLANE_MODE_ON, 0) == 1;
                    line = on ? "✈️ Modo avión ACTIVADO" : "📶 Modo avión DESACTIVADO";
                } else if (ConnectivityManager.CONNECTIVITY_ACTION.equals(a)) {
                    line = "🌐 Conectividad cambió (demo).";
                } else if (ACTION_DEMO_EVENT.equals(a)) {
                    line = intent.getStringExtra(EXTRA_MSG);
                } else if (ACTION_JOB_STATUS.equals(a)) {
                    String m = intent.getStringExtra(EXTRA_MSG);
                    tvJobStatus.setText("Job: " + m);
                    return;
                }

                if (line != null) {
                    prependLog("• " + line);
                }
            }
        };
    }

    private void registerDynReceiver() {
        if (isReceiverRegistered) return;

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_BATTERY_LOW);
        f.addAction(Intent.ACTION_POWER_CONNECTED);
        f.addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED);
        f.addAction(ConnectivityManager.CONNECTIVITY_ACTION);
        f.addAction(ACTION_DEMO_EVENT);
        f.addAction(ACTION_JOB_STATUS);

        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(dynamicReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(dynamicReceiver, f);
        }

        isReceiverRegistered = true;
        prependLog("✅ Receiver registrado (dinámico).");
    }

    private void unregisterDynReceiver() {
        if (!isReceiverRegistered) return;
        unregisterReceiver(dynamicReceiver);
        isReceiverRegistered = false;
        prependLog("🛑 Receiver desregistrado.");
    }

    private void prependLog(String msg) {
        String prev = tvEventsLog.getText().toString();
        if (prev == null) prev = "";
        tvEventsLog.setText(msg + "\n" + prev);
    }

    private void scheduleJobNow() {
        JobScheduler js = (JobScheduler) getSystemService(Context.JOB_SCHEDULER_SERVICE);
        ComponentName cn = new ComponentName(this, QuestResetJob.class);

        JobInfo.Builder b = new JobInfo.Builder(JOB_ID_RESET, cn)
                .setMinimumLatency(1000)
                .setOverrideDeadline(3000)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            b.setRequiresBatteryNotLow(false);
        }

        int r = js.schedule(b.build());
        if (r == JobScheduler.RESULT_SUCCESS) {
            tvJobStatus.setText("Job encolado… (≈1–3s)");
        } else {
            tvJobStatus.setText("Error al encolar Job");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopQuestThread();
        if (pool != null) pool.shutdownNow();
        if (collectorSingle != null) collectorSingle.shutdownNow();
        if (isReceiverRegistered) unregisterDynReceiver();
    }
}
