package br.com.diecastcollector.feature.transfer;

import android.app.PendingIntent;

import androidx.lifecycle.LiveData;
import androidx.work.Configuration;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.Operation;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkContinuation;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.WorkQuery;
import androidx.work.WorkRequest;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import kotlinx.coroutines.flow.Flow;
import kotlinx.coroutines.flow.MutableStateFlow;
import kotlinx.coroutines.flow.StateFlowKt;

/**
 * Dublê de {@code WorkManager} para o teste de correlação da importação (T045).
 *
 * Escrito em Java porque o construtor de {@code WorkManager} é {@code internal} no Kotlin do
 * AndroidX; em Java ele continua acessível. Só o fluxo de estado do trabalho e a fila de
 * requisições são usados pelo ViewModel — o resto falha se for chamado.
 */
public final class FakeWorkManager extends WorkManager {

    public final List<OneTimeWorkRequest> enqueued = new ArrayList<>();
    public final List<PeriodicWorkRequest> periodicEnqueued = new ArrayList<>();
    public final List<String> periodicUniqueNames = new ArrayList<>();
    public final List<ExistingPeriodicWorkPolicy> periodicPolicies = new ArrayList<>();
    public final List<String> cancelledUniqueWork = new ArrayList<>();
    public final MutableStateFlow<List<WorkInfo>> state =
            StateFlowKt.MutableStateFlow(Collections.<WorkInfo>emptyList());

    private static <T> T unsupported() {
        throw new UnsupportedOperationException("fora do escopo do teste");
    }

    private static final Operation NOOP_OPERATION = new Operation() {
        @Override
        public LiveData<Operation.State> getState() {
            return unsupported();
        }

        @Override
        public ListenableFuture<Operation.State.SUCCESS> getResult() {
            return unsupported();
        }
    };

    @Override
    public Configuration getConfiguration() {
        return unsupported();
    }

    @Override
    public Operation enqueue(List<? extends WorkRequest> requests) {
        return unsupported();
    }

    @Override
    public WorkContinuation beginWith(List<OneTimeWorkRequest> requests) {
        return unsupported();
    }

    @Override
    public WorkContinuation beginUniqueWork(
            String uniqueWorkName,
            ExistingWorkPolicy existingWorkPolicy,
            List<OneTimeWorkRequest> requests) {
        return unsupported();
    }

    @Override
    public Operation enqueueUniqueWork(
            String uniqueWorkName,
            ExistingWorkPolicy existingWorkPolicy,
            List<OneTimeWorkRequest> request) {
        enqueued.addAll(request);
        return NOOP_OPERATION;
    }

    @Override
    public Operation enqueueUniquePeriodicWork(
            String uniqueWorkName,
            ExistingPeriodicWorkPolicy existingPeriodicWorkPolicy,
            PeriodicWorkRequest periodicWork) {
        periodicUniqueNames.add(uniqueWorkName);
        periodicPolicies.add(existingPeriodicWorkPolicy);
        periodicEnqueued.add(periodicWork);
        return NOOP_OPERATION;
    }

    @Override
    public Operation cancelWorkById(UUID id) {
        return unsupported();
    }

    @Override
    public Operation cancelAllWorkByTag(String tag) {
        return unsupported();
    }

    @Override
    public Operation cancelUniqueWork(String uniqueWorkName) {
        cancelledUniqueWork.add(uniqueWorkName);
        return NOOP_OPERATION;
    }

    @Override
    public Operation cancelAllWork() {
        return unsupported();
    }

    @Override
    public PendingIntent createCancelPendingIntent(UUID id) {
        return unsupported();
    }

    @Override
    public Operation pruneWork() {
        return unsupported();
    }

    @Override
    public LiveData<Long> getLastCancelAllTimeMillisLiveData() {
        return unsupported();
    }

    @Override
    public ListenableFuture<Long> getLastCancelAllTimeMillis() {
        return unsupported();
    }

    @Override
    public LiveData<WorkInfo> getWorkInfoByIdLiveData(UUID id) {
        return unsupported();
    }

    @Override
    public Flow<WorkInfo> getWorkInfoByIdFlow(UUID id) {
        return unsupported();
    }

    @Override
    public ListenableFuture<WorkInfo> getWorkInfoById(UUID id) {
        return unsupported();
    }

    @Override
    public LiveData<List<WorkInfo>> getWorkInfosByTagLiveData(String tag) {
        return unsupported();
    }

    @Override
    public Flow<List<WorkInfo>> getWorkInfosByTagFlow(String tag) {
        return unsupported();
    }

    @Override
    public ListenableFuture<List<WorkInfo>> getWorkInfosByTag(String tag) {
        return unsupported();
    }

    @Override
    public LiveData<List<WorkInfo>> getWorkInfosForUniqueWorkLiveData(String uniqueWorkName) {
        return unsupported();
    }

    @Override
    public Flow<List<WorkInfo>> getWorkInfosForUniqueWorkFlow(String uniqueWorkName) {
        return state;
    }

    @Override
    public ListenableFuture<List<WorkInfo>> getWorkInfosForUniqueWork(String uniqueWorkName) {
        return unsupported();
    }

    @Override
    public LiveData<List<WorkInfo>> getWorkInfosLiveData(WorkQuery query) {
        return unsupported();
    }

    @Override
    public Flow<List<WorkInfo>> getWorkInfosFlow(WorkQuery query) {
        return unsupported();
    }

    @Override
    public ListenableFuture<List<WorkInfo>> getWorkInfos(WorkQuery query) {
        return unsupported();
    }

    @Override
    public ListenableFuture<UpdateResult> updateWork(WorkRequest request) {
        return unsupported();
    }
}
