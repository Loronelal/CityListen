package com.citylisten.domain.result

/**
 * Выбрасывается, когда службы геолокации недоступны на устройстве.
 */
class LocationUnavailableException :
    IllegalStateException("Location is unavailable on this device")
