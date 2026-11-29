package com.citylisten

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Точка входа приложения, инициализирующая граф зависимостей Hilt для всего процесса приложения.
 */
@HiltAndroidApp
class CityListenApp : Application()