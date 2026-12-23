package com.avitrisphare.whiteboard.di

import android.content.Context
import com.avitrisphare.whiteboard.BuildConfig
import com.avitrisphare.whiteboard.data.live.LiveClassSockets
import com.avitrisphare.whiteboard.data.live.LiveKitRoomPublisher
import com.avitrisphare.whiteboard.data.remote.AiCanvasApi
import com.avitrisphare.whiteboard.data.remote.AiTeacherApi
import com.avitrisphare.whiteboard.data.remote.AiSummarizerApi
import com.avitrisphare.whiteboard.data.remote.FormulaSolverApi
import com.avitrisphare.whiteboard.data.remote.PptGeneratorApi
import com.avitrisphare.whiteboard.data.remote.LiveClassApi
import com.avitrisphare.whiteboard.data.remote.PanelApi
import com.avitrisphare.whiteboard.data.remote.ThreeDModelsApi
import com.avitrisphare.whiteboard.data.remote.WhiteboardBackgroundsApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun providePanelApi(client: OkHttpClient): PanelApi =
        PanelApi(client, BuildConfig.API_BASE_URL.trimEnd('/'))

    @Provides
    @Singleton
    fun provideLiveClassApi(client: OkHttpClient): LiveClassApi =
        LiveClassApi(client, BuildConfig.API_BASE_URL.trimEnd('/'))

    @Provides
    @Singleton
    fun provideLiveClassSockets(client: OkHttpClient): LiveClassSockets = LiveClassSockets(client)

    @Provides
    @Singleton
    fun provideLiveKitPublisher(@ApplicationContext context: Context): LiveKitRoomPublisher =
        LiveKitRoomPublisher(context)

    @Provides
    @Singleton
    fun provideAiTeacherApi(client: OkHttpClient): AiTeacherApi =
        AiTeacherApi(client, BuildConfig.API_BASE_URL.trimEnd('/'))

    @Provides
    @Singleton
    fun provideAiCanvasApi(client: OkHttpClient): AiCanvasApi =
        AiCanvasApi(client, BuildConfig.API_BASE_URL.trimEnd('/'))

    @Provides
    @Singleton
    fun provideThreeDModelsApi(client: OkHttpClient): ThreeDModelsApi =
        ThreeDModelsApi(client, BuildConfig.API_BASE_URL.trimEnd('/'))

    @Provides
    @Singleton
    fun provideWhiteboardBackgroundsApi(client: OkHttpClient): WhiteboardBackgroundsApi =
        WhiteboardBackgroundsApi(client, BuildConfig.API_BASE_URL.trimEnd('/'))

    @Provides
    @Singleton
    fun provideFormulaSolverApi(client: OkHttpClient): FormulaSolverApi =
        FormulaSolverApi(client, BuildConfig.API_BASE_URL.trimEnd('/'))

    @Provides
    @Singleton
    fun provideAiSummarizerApi(client: OkHttpClient): AiSummarizerApi =
        AiSummarizerApi(client, BuildConfig.API_BASE_URL.trimEnd('/'))

    @Provides
    @Singleton
    fun providePptGeneratorApi(client: OkHttpClient): PptGeneratorApi =
        PptGeneratorApi(client, BuildConfig.API_BASE_URL.trimEnd('/'))
}
