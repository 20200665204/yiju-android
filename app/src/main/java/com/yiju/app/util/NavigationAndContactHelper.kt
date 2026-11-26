package com.yiju.app.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.yiju.app.data.HouseRecord
import java.io.File

/**
 * 外部应用联动工具：地图精准导航、房东电话拨号、微信号一键复制、看房原声录音文件导出维权
 */
object NavigationAndContactHelper {

    /**
     * 一键唤起手机上的地图 App 导航复看房源
     * 优先匹配高德地图(GCJ-02) -> 百度地图(BD-09) -> 腾讯地图(GCJ-02) -> 系统通用地图 Intent
     */
    fun openMapNavigation(context: Context, house: HouseRecord) {
        val title = house.displayTitle
        val gcjLat = house.gcjLat ?: house.wgsLat?.let { lat ->
            house.wgsLng?.let { lng -> CoordinateConverter.wgs84ToGcj02(lat, lng).first }
        }
        val gcjLng = house.gcjLng ?: house.wgsLat?.let { lat ->
            house.wgsLng?.let { lng -> CoordinateConverter.wgs84ToGcj02(lat, lng).second }
        }

        val pm = context.packageManager

        if (gcjLat != null && gcjLng != null) {
            // 1. 优先尝试高德地图（使用已纠偏的火星坐标 dev=0）
            val amapUri = Uri.parse(
                "androidamap://route/plan/?sourceApplication=YiJu&dlat=$gcjLat&dlon=$gcjLng&dname=${Uri.encode(title)}&dev=0&t=2"
            )
            val amapIntent = Intent(Intent.ACTION_VIEW, amapUri).apply {
                setPackage("com.autonavi.minimap")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (amapIntent.resolveActivity(pm) != null) {
                context.startActivity(amapIntent)
                return
            }

            // 2. 尝试百度地图（转换为 BD-09 坐标）
            val (bdLat, bdLng) = CoordinateConverter.gcj02ToBd09(gcjLat, gcjLng)
            val baiduUri = Uri.parse(
                "baidumap://map/direction?destination=latlng:$bdLat,$bdLng|name:${Uri.encode(title)}&coord_type=bd09ll&mode=walking&src=com.yiju.app"
            )
            val baiduIntent = Intent(Intent.ACTION_VIEW, baiduUri).apply {
                setPackage("com.baidu.BaiduMap")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (baiduIntent.resolveActivity(pm) != null) {
                context.startActivity(baiduIntent)
                return
            }

            // 3. 尝试腾讯地图（GCJ-02）
            val qqUri = Uri.parse(
                "qqmap://map/routeplan?type=walk&to=${Uri.encode(title)}&tocoord=$gcjLat,$gcjLng&referer=YiJu"
            )
            val qqIntent = Intent(Intent.ACTION_VIEW, qqUri).apply {
                setPackage("com.tencent.map")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (qqIntent.resolveActivity(pm) != null) {
                context.startActivity(qqIntent)
                return
            }

            // 4. 通用 geo Intent 兜底
            val geoUri = Uri.parse("geo:$gcjLat,$gcjLng?q=$gcjLat,$gcjLng(${Uri.encode(title)})")
            val geoIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(geoIntent) }.onFailure {
                Toast.makeText(context, "未检测到可用的地图应用", Toast.LENGTH_SHORT).show()
            }
            return
        }

        // 若未抓 GPS 坐标但填了门牌文字，支持按地址名称直接搜地图
        val queryText = house.addressDetail.ifBlank { house.gpsAddress }
        if (queryText.isNotBlank()) {
            val searchGeo = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("geo:0,0?q=${Uri.encode(queryText)}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(searchGeo) }.onFailure {
                Toast.makeText(context, "未检测到地图软件，已为您复制地址", Toast.LENGTH_SHORT).show()
                copyToClipboard(context, "房源地址", queryText)
            }
        } else {
            Toast.makeText(context, "该房源尚未记录GPS定位或门牌地址", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * 唤起手机拨号盘拨打房东电话
     */
    fun dialPhoneNumber(context: Context, phone: String) {
        val clean = phone.trim()
        if (clean.isBlank()) {
            Toast.makeText(context, "尚未填写房东电话号码", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(clean)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            copyToClipboard(context, "房东电话", clean)
        }
    }

    /**
     * 复制微信号或手机号到剪贴板
     */
    fun copyToClipboard(context: Context, label: String, text: String) {
        if (text.isBlank()) {
            Toast.makeText(context, "暂无可复制的$label", Toast.LENGTH_SHORT).show()
            return
        }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text.trim()))
        Toast.makeText(context, "已复制$label：${text.trim()}", Toast.LENGTH_SHORT).show()
    }

    /**
     * 一键分享/导出看房现场录音（.m4a 原音频文件），方便发给微信文件传输助手或当面对峙防扯皮
     */
    fun shareAudioFile(context: Context, filePath: String, audioTitle: String) {
        val file = File(filePath)
        if (!file.exists()) {
            Toast.makeText(context, "录音原文件不存在", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "意居看房录音留证 - $audioTitle")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "发送或保存录音原文件：$audioTitle").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure { e ->
            Toast.makeText(context, "导出失败：${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}
