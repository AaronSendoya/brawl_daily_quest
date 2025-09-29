package com.example.brawl_daily_quest_app;

import java.util.Random;
import java.util.concurrent.Callable;

public class RewardCallable implements Callable<Integer> {
    private final String questName;
    private final int base;

    public RewardCallable(String questName, int base) {
        this.questName = questName;
        this.base = base;
    }

    @Override
    public Integer call() throws Exception {
        Random r = new Random();
        try {
            Thread.sleep(600 + r.nextInt(700)); // 0.6–1.3s para que se note en vivo
        } catch (InterruptedException e) {
            // Si nos interrumpen, devolvemos 0 para no romper la demo
            return 0;
        }
        boolean crit = r.nextDouble() < 0.25; // 25% crítico
        int jitter = (int) (base * (0.8 + r.nextDouble() * 0.6)); // 80%–140%
        if (crit) {
            jitter = (int) (jitter * 1.5);
        }
        return jitter;
    }

    public String getQuestName() {
        return questName;
    }
}
