package br.com.diecastcollector.feature.transfer;

import android.content.Context;

import androidx.work.Data;
import androidx.work.ForegroundUpdater;
import androidx.work.ListenableWorker;
import androidx.work.ProgressUpdater;
import androidx.work.WorkerFactory;
import androidx.work.WorkerParameters;
import androidx.work.impl.utils.taskexecutor.SerialExecutor;
import androidx.work.impl.utils.taskexecutor.TaskExecutor;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

import kotlinx.coroutines.Dispatchers;

/**
 * Monta {@link WorkerParameters} sem depender de {@code work-testing} (T045).
 *
 * O construtor de {@code WorkerParameters} e a interface {@code TaskExecutor} são marcados com
 * {@code @RestrictTo} no AndroidX; em Java o teste unitário do worker consegue instanciá-los
 * diretamente para exercitar o {@code doWork()} e o {@code catch CancellationException}.
 */
public final class TestWorkerParams {

    private TestWorkerParams() {}

    public static WorkerParameters create(Data inputData, int runAttemptCount) {
        return create(inputData, runAttemptCount, (context, id, foregroundInfo) -> completedVoidFuture());
    }

    public static WorkerParameters create(
            Data inputData,
            int runAttemptCount,
            ForegroundUpdater foregroundUpdater
    ) {
        Executor direct = Runnable::run;
        SerialExecutor serial = new SerialExecutor() {
            @Override
            public void execute(Runnable command) {
                command.run();
            }

            @Override
            public boolean hasPendingTasks() {
                return false;
            }
        };
        TaskExecutor taskExecutor = new TaskExecutor() {
            @Override
            public Executor getMainThreadExecutor() {
                return direct;
            }

            @Override
            public SerialExecutor getSerialTaskExecutor() {
                return serial;
            }
        };
        WorkerFactory workerFactory = new WorkerFactory() {
            @Override
            public ListenableWorker createWorker(
                    Context appContext,
                    String workerClassName,
                    WorkerParameters workerParameters
            ) {
                return null;
            }
        };
        ProgressUpdater progressUpdater = (context, id, data) -> completedVoidFuture();
        return new WorkerParameters(
                UUID.randomUUID(),
                inputData,
                Collections.emptyList(),
                new WorkerParameters.RuntimeExtras(),
                runAttemptCount,
                1,
                direct,
                Dispatchers.getUnconfined(),
                taskExecutor,
                workerFactory,
                progressUpdater,
                foregroundUpdater
        );
    }

    private static ListenableFuture<Void> completedVoidFuture() {
        return new ListenableFuture<Void>() {
            @Override
            public void addListener(Runnable listener, Executor executor) {
                executor.execute(listener);
            }

            @Override
            public boolean cancel(boolean mayInterruptIfRunning) {
                return false;
            }

            @Override
            public boolean isCancelled() {
                return false;
            }

            @Override
            public boolean isDone() {
                return true;
            }

            @Override
            public Void get() {
                return null;
            }

            @Override
            public Void get(long timeout, TimeUnit unit) {
                return null;
            }
        };
    }
}
