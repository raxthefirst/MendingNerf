package com.nerf.mending.utils;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class TaskScheduler {
    private static final List<ScheduledTask> TASKS = new LinkedList<>();

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Iterator<ScheduledTask> it = TASKS.iterator();
            while (it.hasNext()) {
                ScheduledTask task = it.next();
                if (task.tick(server)) {
                    it.remove();
                }
            }
        });
    }

    public static void runRepeating(RepeatingTask task) {
        TASKS.add(new ScheduledTask(task));
    }

    public interface RepeatingTask {
        /**
         * Returneaza true cand task-ul s-a incheiat si trebuie eliminat.
         */
        boolean run(MinecraftServer server, int ticksElapsed);
    }

    private static class ScheduledTask {
        private final RepeatingTask task;
        private int ticksElapsed = 0;

        public ScheduledTask(RepeatingTask task) {
            this.task = task;
        }

        public boolean tick(MinecraftServer server) {
            ticksElapsed++;
            return task.run(server, ticksElapsed);
        }
    }
}