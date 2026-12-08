package br.com.diecastcollector.data.di

import javax.inject.Qualifier

/** Provedor de código de barras (ML Kit `barcode-scanning`, T124). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class BarcodeRecognition
