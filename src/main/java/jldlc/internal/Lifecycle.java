package jldlc.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Owns every background thread, executor, ThreadLocal and JVM shutdown hook
 * created by the payload. Everything registered here is torn down by
 * {@link #shutdownAll()} so the isolated payload class loader can be garbage
 * collected after Panic.
 */
public final class Lifecycle {
   private static final ClassLoader PAYLOAD_LOADER = Lifecycle.class.getClassLoader();
   private static final Set<Thread> THREADS = Collections.newSetFromMap(new ConcurrentHashMap<>());
   private static final Set<ExecutorService> EXECUTORS = Collections.newSetFromMap(new ConcurrentHashMap<>());
   private static final Set<Thread> SHUTDOWN_HOOKS = Collections.newSetFromMap(new ConcurrentHashMap<>());
   private static final List<ThreadLocal<?>> THREAD_LOCALS = new CopyOnWriteArrayList<>();
   private static final List<Runnable> CLEANUPS = new CopyOnWriteArrayList<>();
   private static final AtomicInteger THREAD_IDS = new AtomicInteger();
   private static volatile boolean stopping;
   private static volatile boolean shutDown;

   private Lifecycle() {
   }

   public static boolean isStopping() {
      return stopping;
   }

   public static ClassLoader payloadLoader() {
      return PAYLOAD_LOADER;
   }

   public static Thread newThread(String name, Runnable task) {
      return newThread(name, task, Thread.NORM_PRIORITY);
   }

   public static Thread newThread(String name, Runnable task, int priority) {
      Thread thread = new Thread(() -> {
         try {
            if (!stopping) {
               task.run();
            }
         } finally {
            THREADS.remove(Thread.currentThread());
         }
      }, name);
      thread.setDaemon(true);
      thread.setPriority(Math.max(Thread.MIN_PRIORITY, Math.min(Thread.MAX_PRIORITY, priority)));
      thread.setContextClassLoader(PAYLOAD_LOADER);
      THREADS.add(thread);
      return thread;
   }

   public static Thread startThread(String name, Runnable task) {
      return startThread(name, task, Thread.NORM_PRIORITY);
   }

   public static Thread startThread(String name, Runnable task, int priority) {
      Thread thread = newThread(name, task, priority);
      thread.start();
      return thread;
   }

   public static void trackThread(Thread thread) {
      if (thread != null) {
         thread.setContextClassLoader(PAYLOAD_LOADER);
         THREADS.add(thread);
      }
   }

   public static ThreadFactory newThreadFactory(String name, int priority) {
      return runnable -> newThread(name, runnable, priority);
   }

   private static ThreadFactory factory(String name, int priority) {
      return newThreadFactory(name, priority);
   }

   public static ExecutorService newSingleThreadExecutor(String name) {
      return newSingleThreadExecutor(name, Thread.NORM_PRIORITY);
   }

   public static ExecutorService newSingleThreadExecutor(String name, int priority) {
      ExecutorService executor = Executors.newSingleThreadExecutor(factory(name, priority));
      EXECUTORS.add(executor);
      return executor;
   }

   public static ExecutorService newFixedThreadPool(String name, int count) {
      return newFixedThreadPool(name, count, Thread.NORM_PRIORITY);
   }

   public static ExecutorService newFixedThreadPool(String name, int count, int priority) {
      ExecutorService executor = Executors.newFixedThreadPool(Math.max(1, count), factory(name, priority));
      EXECUTORS.add(executor);
      return executor;
   }

   public static void trackExecutor(ExecutorService executor) {
      if (executor != null) {
         EXECUTORS.add(executor);
      }
   }

   public static <T> ThreadLocal<T> trackThreadLocal(ThreadLocal<T> local) {
      if (local != null) {
         THREAD_LOCALS.add(local);
      }
      return local;
   }

   public static Thread addShutdownHook(String name, Runnable task) {
      Thread hook = new Thread(() -> {
         try {
            if (!stopping) {
               task.run();
            }
         } catch (Throwable ignored) {
         }
      }, name);
      hook.setContextClassLoader(PAYLOAD_LOADER);
      try {
         Runtime.getRuntime().addShutdownHook(hook);
         SHUTDOWN_HOOKS.add(hook);
         return hook;
      } catch (Throwable throwable) {
         return null;
      }
   }

   public static void removeShutdownHook(Thread hook) {
      if (hook != null && SHUTDOWN_HOOKS.remove(hook)) {
         try {
            Runtime.getRuntime().removeShutdownHook(hook);
         } catch (Throwable ignored) {
         }
      }
   }

   public static void addCleanup(Runnable cleanup) {
      if (cleanup != null) {
         CLEANUPS.add(cleanup);
      }
   }

   public static void clearThreadLocals() {
      for (ThreadLocal<?> local : THREAD_LOCALS) {
         try {
            local.remove();
         } catch (Throwable ignored) {
         }
      }
      THREAD_LOCALS.clear();
   }

   public static void shutdownAll() {
      if (shutDown) {
         return;
      }
      shutDown = true;
      stopping = true;

      clearThreadLocals();

      for (int i = CLEANUPS.size() - 1; i >= 0; i--) {
         try {
            CLEANUPS.get(i).run();
         } catch (Throwable ignored) {
         }
      }
      CLEANUPS.clear();

      List<ExecutorService> executors = new ArrayList<>(EXECUTORS);
      EXECUTORS.clear();
      for (ExecutorService executor : executors) {
         try {
            executor.shutdownNow();
         } catch (Throwable ignored) {
         }
      }

      List<Thread> threads = new ArrayList<>(THREADS);
      THREADS.clear();
      Thread current = Thread.currentThread();
      for (Thread thread : threads) {
         if (thread != null && thread != current) {
            try {
               thread.interrupt();
            } catch (Throwable ignored) {
            }
         }
      }

      long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(1200L);
      for (ExecutorService executor : executors) {
         long remaining = deadline - System.nanoTime();
         if (remaining <= 0L) {
            break;
         }
         try {
            executor.awaitTermination(remaining, TimeUnit.NANOSECONDS);
         } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            break;
         }
      }
      for (Thread thread : threads) {
         if (thread != null && thread != current && thread.isAlive()) {
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0L) {
               break;
            }
            try {
               thread.join(Math.max(1L, TimeUnit.NANOSECONDS.toMillis(remaining)));
            } catch (InterruptedException interrupted) {
               Thread.currentThread().interrupt();
               break;
            }
         }
      }

      List<Thread> hooks = new ArrayList<>(SHUTDOWN_HOOKS);
      SHUTDOWN_HOOKS.clear();
      for (Thread hook : hooks) {
         try {
            Runtime.getRuntime().removeShutdownHook(hook);
         } catch (Throwable ignored) {
         }
      }
   }
}
