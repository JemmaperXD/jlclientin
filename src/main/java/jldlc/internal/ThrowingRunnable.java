package jldlc.internal;

@FunctionalInterface
public interface ThrowingRunnable {
   void run() throws Exception;
}
