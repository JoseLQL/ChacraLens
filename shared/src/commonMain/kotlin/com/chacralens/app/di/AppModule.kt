package com.chacralens.app.di

import chacralens.shared.generated.resources.Res
import com.chacralens.app.config.CloudConfig
import com.chacralens.app.data.catalog.ResourceKnowledgeBaseSource
import com.chacralens.app.data.catalog.ResourceSampleImageSource
import com.chacralens.app.data.db.ChacraDatabase
import com.chacralens.app.data.db.LegacyJsonImport
import com.chacralens.app.data.db.SqliteAnalysisRepository
import com.chacralens.app.data.db.SqliteFollowUpRepository
import com.chacralens.app.data.db.SqliteSettingsRepository
import com.chacralens.app.data.ml.OnnxLeafDiagnoser
import com.chacralens.app.data.remote.SupabaseCloudSync
import com.chacralens.app.data.session.InMemoryDiagnosisSession
import com.chacralens.app.data.storage.FileStore
import com.chacralens.app.data.storage.SystemIdTimeSource
import com.chacralens.app.domain.port.AnalysisRepository
import com.chacralens.app.domain.port.CloudSync
import com.chacralens.app.domain.port.DiagnosisSession
import com.chacralens.app.domain.port.FollowUpRepository
import com.chacralens.app.domain.port.IdTimeSource
import com.chacralens.app.domain.port.KnowledgeBaseSource
import com.chacralens.app.domain.port.LeafDiagnoser
import com.chacralens.app.domain.port.SampleImageSource
import com.chacralens.app.domain.port.SettingsRepository
import com.chacralens.app.domain.usecase.CompleteFollowUpUseCase
import com.chacralens.app.domain.usecase.DiagnoseLeafUseCase
import com.chacralens.app.domain.usecase.ExplainDiagnosisUseCase
import com.chacralens.app.domain.usecase.LoadAnalysisImageUseCase
import com.chacralens.app.domain.usecase.ObserveCurrentDiagnosisUseCase
import com.chacralens.app.domain.usecase.ObserveFollowUpLinkUseCase
import com.chacralens.app.domain.usecase.ObserveHistoryUseCase
import com.chacralens.app.domain.usecase.ObserveSettingsUseCase
import com.chacralens.app.domain.usecase.ObservePendingFollowUpsUseCase
import com.chacralens.app.domain.usecase.ObserveTreatmentOutcomesUseCase
import com.chacralens.app.domain.usecase.OpenAnalysisUseCase
import com.chacralens.app.domain.usecase.ResetAllDataUseCase
import com.chacralens.app.domain.usecase.SaveAnalysisUseCase
import com.chacralens.app.domain.usecase.StartFollowUpUseCase
import com.chacralens.app.domain.usecase.SyncEngine
import com.chacralens.app.domain.usecase.UpdateFarmCodeUseCase
import com.chacralens.app.feature.analyze.AnalyzeViewModel
import com.chacralens.app.feature.assistant.AssistantViewModel
import com.chacralens.app.feature.followup.FollowUpViewModel
import com.chacralens.app.feature.history.HistoryViewModel
import com.chacralens.app.feature.result.ResultViewModel
import com.chacralens.app.feature.settings.SettingsViewModel
import com.chacralens.app.ml.ModelSpec
import com.chacralens.app.navigation.Navigator
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Composition root: wires ports to adapters (SPEC §4.2, Dependency Inversion).
 * Platform adapters (file storage) come from the platform module passed to `App`.
 */
private const val DATABASE_FILE = "chacralens.db"

@OptIn(ExperimentalResourceApi::class)
val appModule: Module = module {
    single { Navigator() }

    single<LeafDiagnoser> { OnnxLeafDiagnoser(loadModel = { Res.readBytes(ModelSpec.MODEL_PATH) }) }
    single<DiagnosisSession> { InMemoryDiagnosisSession() }
    single<SampleImageSource> { ResourceSampleImageSource() }
    single<KnowledgeBaseSource> { ResourceKnowledgeBaseSource() }
    single<IdTimeSource> { SystemIdTimeSource() }
    single {
        val files = get<FileStore>()
        ChacraDatabase(path = files.absolutePath(DATABASE_FILE), onOpened = { connection -> LegacyJsonImport(files)(connection) })
    }
    single<AnalysisRepository> { SqliteAnalysisRepository(get(), get()) }
    single<FollowUpRepository> { SqliteFollowUpRepository(get()) }
    single<SettingsRepository> { SqliteSettingsRepository(get()) }
    single {
        HttpClient {
            expectSuccess = false
            // Without limits, a request started just before the network drops can hang and stall
            // every later sync; with them it fails fast and the next cycle retries.
            install(HttpTimeout) {
                connectTimeoutMillis = 8_000
                socketTimeoutMillis = 15_000
                requestTimeoutMillis = 20_000
            }
        }
    }
    single<CloudSync> { SupabaseCloudSync(get(), CloudConfig.SUPABASE_URL, CloudConfig.SUPABASE_ANON_KEY) }
    single {
        SyncEngine(
            analyses = get(),
            settings = get(),
            cloud = get(),
            thumbnails = get(),
            idTime = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
    }

    factory { DiagnoseLeafUseCase(get(), get()) }
    factory { ObserveCurrentDiagnosisUseCase(get()) }
    factory { SaveAnalysisUseCase(get(), get(), get(), get()) }
    factory { ObserveHistoryUseCase(get()) }
    factory { LoadAnalysisImageUseCase(get()) }
    factory { OpenAnalysisUseCase(get(), get()) }
    factory { ResetAllDataUseCase(get(), get(), get(), get()) }
    factory { StartFollowUpUseCase(get(), get(), get()) }
    factory { CompleteFollowUpUseCase(get(), get(), get()) }
    factory { ObservePendingFollowUpsUseCase(get(), get()) }
    factory { ObserveTreatmentOutcomesUseCase(get(), get()) }
    factory { ObserveFollowUpLinkUseCase(get(), get()) }
    factory { ObserveSettingsUseCase(get()) }
    factory { UpdateFarmCodeUseCase(get(), get(), get()) }
    factory { ExplainDiagnosisUseCase(get()) }

    viewModel { AnalyzeViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { ResultViewModel(get(), get(), get(), get(), get()) }
    viewModel { HistoryViewModel(get(), get(), get(), get(), get()) }
    viewModel { AssistantViewModel(get(), get(), get()) }
    viewModel { FollowUpViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get(), get()) }
}
