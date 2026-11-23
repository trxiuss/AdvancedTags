package me.advancedtags.utils;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.function.Consumer;

public final class SchedulerUtils {
    private static final boolean IS_FOLIA;
    private static final Method ENTITY_GET_SCHEDULER;
    private static final Method ENTITY_RUN;
    private static final Method ENTITY_RUN_DELAYED;
    private static final Method GLOBAL_GET_SCHEDULER;
    private static final Method GLOBAL_RUN;

    static {
        boolean folia;
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            folia = true;
        } catch (ClassNotFoundException e) {
            folia = false;
        }
        IS_FOLIA = folia;

        Method entityGetScheduler = null;
        Method entityRun = null;
        Method entityRunDelayed = null;
        try {
            entityGetScheduler = Entity.class.getMethod("getScheduler");
            Class<?> entitySchedulerClass = entityGetScheduler.getReturnType();
            entityRun = entitySchedulerClass.getMethod("run", Plugin.class, Consumer.class, Runnable.class);
            entityRunDelayed = entitySchedulerClass.getMethod("runDelayed", Plugin.class, Consumer.class, Runnable.class, long.class);
        } catch (Throwable ignored) {
            entityGetScheduler = null;
            entityRun = null;
            entityRunDelayed = null;
        }
        ENTITY_GET_SCHEDULER = entityGetScheduler;
        ENTITY_RUN = entityRun;
        ENTITY_RUN_DELAYED = entityRunDelayed;

        Method globalGetScheduler = null;
        Method globalRun = null;
        try {
            globalGetScheduler = Bukkit.class.getMethod("getGlobalRegionScheduler");
            Class<?> globalSchedulerClass = globalGetScheduler.getReturnType();
            globalRun = globalSchedulerClass.getMethod("run", Plugin.class, Consumer.class);
        } catch (Throwable ignored) {
            globalGetScheduler = null;
            globalRun = null;
        }
        GLOBAL_GET_SCHEDULER = globalGetScheduler;
        GLOBAL_RUN = globalRun;
    }

    private SchedulerUtils() {
    }

    public static void runGlobal(Plugin plugin, Runnable runnable) {
        if (!plugin.isEnabled()) return;
        if (GLOBAL_GET_SCHEDULER != null && GLOBAL_RUN != null) {
            try {
                Object globalScheduler = GLOBAL_GET_SCHEDULER.invoke(null);
                Consumer<Object> consumer = task -> {
                    if (plugin.isEnabled()) {
                        runnable.run();
                    }
                };
                GLOBAL_RUN.invoke(globalScheduler, plugin, consumer);
                return;
            } catch (Throwable ignored) {
                if (IS_FOLIA) return;
            }
        }
        if (!IS_FOLIA) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (plugin.isEnabled()) {
                    runnable.run();
                }
            });
        }
    }

    public static void runOnPlayer(Plugin plugin, Player player, Runnable runnable) {
        if (!plugin.isEnabled() || !player.isOnline()) return;
        if (ENTITY_GET_SCHEDULER != null && ENTITY_RUN != null) {
            try {
                Object entityScheduler = ENTITY_GET_SCHEDULER.invoke(player);
                Consumer<Object> consumer = task -> {
                    if (plugin.isEnabled() && player.isOnline()) {
                        runnable.run();
                    }
                };
                ENTITY_RUN.invoke(entityScheduler, plugin, consumer, null);
                return;
            } catch (Throwable ignored) {
                if (IS_FOLIA) return;
            }
        }
        if (!IS_FOLIA) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (plugin.isEnabled() && player.isOnline()) {
                    runnable.run();
                }
            });
        }
    }

    public static void runDelayedOnPlayer(Plugin plugin, Player player, Runnable runnable, long delayTicks) {
        if (!plugin.isEnabled() || !player.isOnline()) return;
        long safeDelay = Math.max(1L, delayTicks);
        if (ENTITY_GET_SCHEDULER != null && ENTITY_RUN_DELAYED != null) {
            try {
                Object entityScheduler = ENTITY_GET_SCHEDULER.invoke(player);
                Consumer<Object> consumer = task -> {
                    if (plugin.isEnabled() && player.isOnline()) {
                        runnable.run();
                    }
                };
                ENTITY_RUN_DELAYED.invoke(entityScheduler, plugin, consumer, null, safeDelay);
                return;
            } catch (Throwable ignored) {
                if (IS_FOLIA) return;
            }
        }
        if (!IS_FOLIA) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (plugin.isEnabled() && player.isOnline()) {
                    runnable.run();
                }
            }, safeDelay);
        }
    }
}