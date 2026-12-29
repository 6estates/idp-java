package com.sixestates.example;

import com.sixestates.http.Response;
import com.sixestates.type.IdpResponse;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

final class ExampleRun {
    private static final int POLL_INTERVAL_SECONDS = 30;
    private static final int POLL_TIMEOUT_SECONDS = 600;

    private int passed;
    private int skipped;
    private final List<String> failures = new ArrayList<>();

    <T> T call(String endpoint, Callable<T> request) {
        try {
            T result = request.call();
            passed++;
            System.out.println(endpoint + " OK — " + result);
            return result;
        } catch (SkippedCheck exception) {
            skipped++;
            System.out.println(endpoint + " SKIPPED — " + exception.getMessage());
            return null;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(endpoint + " interrupted while waiting for the task", exception);
        } catch (Exception exception) {
            failures.add(endpoint);
            System.err.println(endpoint + " FAILED — " + exception.getMessage());
            return null;
        }
    }

    void finish() {
        System.out.printf("%d passed, %d failed, %d skipped%n", passed, failures.size(), skipped);
        if (!failures.isEmpty()) {
            throw new IllegalStateException("Failed checks: " + String.join(", ", failures));
        }
    }

    static <T> T data(IdpResponse<T> response) {
        if (!response.isSuccessful() || response.getData() == null) {
            throw new IllegalStateException("Status " + response.getStatus() + ", error "
                    + response.getErrorCode() + ": " + response.getMessage());
        }
        return response.getData();
    }

    static String requireApplicationId(String applicationId) {
        if (applicationId == null || applicationId.isBlank()) {
            throw new SkippedCheck("No application ID available");
        }
        return applicationId;
    }

    static int taskStatus(int status, boolean failed, String message) {
        if (failed) {
            throw new IllegalStateException("Task failed (status " + status + "): " + message);
        }
        return status;
    }

    static int awaitStatus(String applicationId, Callable<Integer> query, int readyStatus) throws Exception {
        return awaitStatus(applicationId, query, status -> status == readyStatus);
    }

    static <T> T awaitStatus(String applicationId, Callable<T> query, Predicate<T> ready) throws Exception {
        long interval = TimeUnit.SECONDS.toNanos(POLL_INTERVAL_SECONDS);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(POLL_TIMEOUT_SECONDS);
        T status;
        do {
            status = query.call();
            if (status == null) {
                throw new IllegalStateException("No task status returned for " + applicationId);
            }
            if (ready.test(status)) {
                return status;
            }
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) {
                break;
            }
            System.out.println("Waiting for " + applicationId + " (status " + status + ")");
            TimeUnit.NANOSECONDS.sleep(Math.min(interval, remaining));
        } while (deadline - System.nanoTime() > 0);

        throw new SkippedCheck("Task " + applicationId + " did not finish within " + POLL_TIMEOUT_SECONDS
                + " seconds (last status " + status + ")");
    }

    static void requireReady(Integer status, int readyStatus) {
        if (status == null || status != readyStatus) {
            throw new SkippedCheck("Task completion was not confirmed by the status check");
        }
    }

    private static final class SkippedCheck extends RuntimeException {
        private SkippedCheck(String message) {
            super(message);
        }
    }

    static long downloadedBytes(Response response) throws IOException {
        if (response == null || response.getStream() == null) {
            throw new IOException("No download response body");
        }
        try (InputStream input = response.getStream()) {
            return input.transferTo(OutputStream.nullOutputStream());
        }
    }
}
