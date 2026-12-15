package com.example.androidai.data.repository

import android.content.Context
import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.data.mapper.toDomainError
import com.example.androidai.data.model.Event
import com.example.androidai.data.model.NanoSummarizer
import com.example.androidai.data.model.Route
import com.example.androidai.data.model.chooseRoute as chooseDataRoute
import com.example.androidai.data.network.NetworkChecker
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.SummaryRoute
import com.example.androidai.domain.model.SummaryStreamEvent
import com.example.androidai.domain.repository.SummariserSession
import com.example.androidai.domain.repository.SummariserSessionFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

internal interface NanoSummarizerClient {
    suspend fun ensureReady(onProgress: (Float) -> Unit): Boolean
    fun summarizeWithFallback(text: String, cloudAllowed: Boolean): Flow<Event>
    fun summarizeInCloud(text: String): Flow<String>
    fun close()
}

private class RealNanoSummarizerClient(
    private val nano: NanoSummarizer,
) : NanoSummarizerClient {
    override suspend fun ensureReady(onProgress: (Float) -> Unit): Boolean =
        nano.ensureReady(onProgress)

    override fun summarizeWithFallback(text: String, cloudAllowed: Boolean): Flow<Event> =
        nano.summarizeWithFallback(text, nano, cloudAllowed)

    override fun summarizeInCloud(text: String): Flow<String> =
        nano.summarizeInCloud(text)

    override fun close() {
        nano.close()
    }
}

class NanoSummariserSessionFactory @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: CoroutineDispatchers,
    private val networkChecker: NetworkChecker,
) : SummariserSessionFactory {
    override fun create(): SummariserSession = NanoSummariserSession(
        client = RealNanoSummarizerClient(NanoSummarizer(context)),
        dispatchers = dispatchers,
        networkChecker = networkChecker,
    )
}

internal class NanoSummariserSession(
    private val client: NanoSummarizerClient,
    private val dispatchers: CoroutineDispatchers,
    private val networkChecker: NetworkChecker,
) : SummariserSession {

    override suspend fun ensureReady(onProgress: (Float) -> Unit): DomainResult<Boolean> =
        withContext(dispatchers.io) {
            try {
                DomainResult.Success(client.ensureReady(onProgress))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                DomainResult.Failure(e.toDomainError())
            }
        }

    override fun chooseRoute(
        text: String,
        nanoReady: Boolean,
        cloudAllowed: Boolean,
    ): SummaryRoute = when (val route = chooseDataRoute(text = text, nanoReady = nanoReady, cloudAllowed = cloudAllowed)) {
        is Route.OnDevice -> SummaryRoute.OnDevice
        is Route.Cloud -> SummaryRoute.Cloud(route.why)
        is Route.Blocked -> SummaryRoute.Blocked(route.why)
    }

    override fun summarizeWithFallback(
        text: String,
        cloudAllowed: Boolean,
    ): Flow<DomainResult<SummaryStreamEvent>> =
        client.summarizeWithFallback(text, cloudAllowed)
            .map<Event, DomainResult<SummaryStreamEvent>> { event ->
                val domainEvent = when (event) {
                    is Event.Source -> SummaryStreamEvent.Source(event.label)
                    is Event.Piece -> SummaryStreamEvent.Piece(event.text)
                    is Event.Reset -> SummaryStreamEvent.Reset
                }
                DomainResult.Success(domainEvent)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(DomainResult.Failure(e.toDomainError()))
            }
            .flowOn(dispatchers.io)

    override fun summarizeInCloud(text: String): Flow<DomainResult<String>> =
        flow<DomainResult<String>> {
            if (networkChecker.isOffline()) {
                emit(DomainResult.Failure(DomainError.Network("No internet. Connect and tap Retry.")))
                return@flow
            }
            client.summarizeInCloud(text).collect { piece ->
                emit(DomainResult.Success(piece))
            }
        }.catch { e ->
            if (e is CancellationException) throw e
            emit(DomainResult.Failure(e.toDomainError()))
        }.flowOn(dispatchers.io)

    override fun close() {
        client.close()
    }
}
