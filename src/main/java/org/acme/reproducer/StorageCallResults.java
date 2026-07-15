package org.acme.reproducer;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class StorageCallResults {
  private volatile CompletableFuture<ContextState> started = new CompletableFuture<>();
  private volatile CompletableFuture<StorageCallResult> completed = new CompletableFuture<>();

  public void reset() {
    started = new CompletableFuture<>();
    completed = new CompletableFuture<>();
  }

  public void markStarted(ContextState contextState) {
    started.complete(contextState);
  }

  public ContextState awaitStarted(Duration timeout) throws Exception {
    return started.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
  }

  public void record(StorageCallResult result) {
    completed.complete(result);
  }

  public StorageCallResult awaitCompleted(Duration timeout) throws Exception {
    return completed.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
  }

  public record ContextState(boolean duplicatedContext, boolean wasRoot, boolean cancelled) {}

  public record StorageCallResult(
      boolean succeeded, ContextState beforeStorageCall, String status, String message) {}
}
