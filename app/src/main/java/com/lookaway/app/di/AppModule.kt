package com.lookaway.app.di

import android.content.Context
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.lookaway.app.core.common.DefaultDispatcherProvider
import com.lookaway.app.core.common.DispatcherProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Primary Hilt module providing app-wide singletons.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDispatcherProvider(): DispatcherProvider = DefaultDispatcherProvider()

    /**
     * Provides a pre-configured [FaceDetector] optimised for real-time performance:
     *  - [FaceDetectorOptions.PERFORMANCE_MODE_FAST] for lower latency
     *  - Landmark detection enabled (eyes for gaze estimation)
     *  - Face classification disabled (not needed)
     *  - Min face size 0.15 (ignores tiny/distant faces)
     */
    @Provides
    @Singleton
    fun provideFaceDetector(): FaceDetector {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .setMinFaceSize(0.15f)
            .enableTracking()
            .build()
        return FaceDetection.getClient(options)
    }
}
