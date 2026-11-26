package com.yiju.app.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class CapturedLocationResult(
    val wgsLat: Double,
    val wgsLng: Double,
    val gcjLat: Double,
    val gcjLng: Double,
    val streetAddress: String,
    val accuracyMeters: Float
)

/**
 * 原生双源（GPS + 基站Wi-Fi网络）快速定位助手
 * 不依赖 Google Play 服务，适配国内所有品牌安卓手机，支持离线拿经纬度
 */
object LocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): Result<CapturedLocationResult> {
        val appCtx = context.applicationContext
        val lm = appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return Result.failure(IllegalStateException("无法访问系统定位服务"))

        val gpsEnabled = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        val netEnabled = runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)

        if (!gpsEnabled && !netEnabled) {
            return Result.failure(IllegalStateException("请先开启手机系统的「位置信息/GPS」开关"))
        }

        // 1. 先检查最近 90 秒内是否有高精度的系统缓存位置（秒出结果）
        val recentBest = getBestLastKnownLocation(lm, maxAgeMs = 90_000L)
        if (recentBest != null && recentBest.accuracy <= 45f) {
            return Result.success(buildResult(appCtx, recentBest))
        }

        // 2. 同时发起实时定位请求（最长等待 7 秒，拿到精度 <= 40m 立即提前返回）
        val liveLocation = withTimeoutOrNull(7_000L) {
            requestSingleBestUpdate(lm, gpsEnabled, netEnabled)
        }

        val chosen = liveLocation
            ?: recentBest
            ?: getBestLastKnownLocation(lm, maxAgeMs = 30 * 60_000L)

        return if (chosen != null) {
            Result.success(buildResult(appCtx, chosen))
        } else {
            Result.failure(IllegalStateException("室内信号较弱暂未抓到卫星/基站定位，可走到窗边或门口再点一次，或直接手填门牌"))
        }
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(lm: LocationManager, maxAgeMs: Long): Location? {
        val now = System.currentTimeMillis()
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (now - loc.time > maxAgeMs) continue
            if (best == null || loc.accuracy < best.accuracy) {
                best = loc
            }
        }
        return best
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleBestUpdate(
        lm: LocationManager,
        gpsEnabled: Boolean,
        netEnabled: Boolean
    ): Location? = suspendCancellableCoroutine { cont ->
        var bestCandidate: Location? = null
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (bestCandidate == null || location.accuracy < bestCandidate!!.accuracy) {
                    bestCandidate = location
                }
                if (cont.isActive && location.accuracy <= 45f) {
                    runCatching { lm.removeUpdates(this) }
                    cont.resume(location)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }

        runCatching {
            if (netEnabled) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 500L, 0f, listener, Looper.getMainLooper())
            }
            if (gpsEnabled) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0f, listener, Looper.getMainLooper())
            }
        }.onFailure { err ->
            if (cont.isActive) cont.resume(bestCandidate)
            return@suspendCancellableCoroutine
        }

        cont.invokeOnCancellation {
            runCatching { lm.removeUpdates(listener) }
        }
    }

    private suspend fun buildResult(context: Context, loc: Location): CapturedLocationResult {
        val (gcjLat, gcjLng) = CoordinateConverter.wgs84ToGcj02(loc.latitude, loc.longitude)
        val street = reverseGeocodeSafe(context, loc.latitude, loc.longitude)
        return CapturedLocationResult(
            wgsLat = loc.latitude,
            wgsLng = loc.longitude,
            gcjLat = gcjLat,
            gcjLng = gcjLng,
            streetAddress = street,
            accuracyMeters = loc.accuracy
        )
    }

    private suspend fun reverseGeocodeSafe(context: Context, lat: Double, lng: Double): String =
        withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) return@withContext ""
            val geocoder = Geocoder(context, Locale.CHINA)
            val address: Address? = withTimeoutOrNull(3_000L) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        runCatching {
                            geocoder.getFromLocation(lat, lng, 1, object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(addresses.firstOrNull())
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            })
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    runCatching { geocoder.getFromLocation(lat, lng, 1)?.firstOrNull() }.getOrNull()
                }
            }
            formatChineseAddress(address)
        }

    private fun formatChineseAddress(addr: Address?): String {
        if (addr == null) return ""
        val sb = StringBuilder()
        listOfNotNull(
            addr.subLocality,     // 区/县
            addr.thoroughfare,    // 街道/路
            addr.subThoroughfare, // 弄/号
            addr.featureName      // 附近POI/小区名
        ).distinct().forEach { part ->
            if (!sb.contains(part)) sb.append(part)
        }
        if (sb.isEmpty()) {
            val line = addr.getAddressLine(0).orEmpty()
            return line.removePrefix("中国")
        }
        return sb.toString()
    }
}
