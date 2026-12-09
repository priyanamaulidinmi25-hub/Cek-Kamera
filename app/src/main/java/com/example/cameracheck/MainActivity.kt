package com.example.cameracheck

import android.app.Activity
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val tv = TextView(this).apply {
            setPadding(32, 48, 32, 48)
            textSize = 13f
            setTextIsSelectable(true)
            typeface = android.graphics.Typeface.MONOSPACE
            text = buildReport()
        }
        setContentView(ScrollView(this).apply { addView(tv) })
    }

    private fun buildReport(): String {
        val mgr = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val sb = StringBuilder()
        sb.appendLine("${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
        sb.appendLine()

        val listed = mgr.cameraIdList.toSet()
        sb.appendLine("ID yang dilaporkan sistem: ${listed.sorted()}")
        sb.appendLine()

        // Cek ID 0..20: sebagian lensa bisa "tersembunyi" dari cameraIdList
        for (i in 0..20) {
            val id = i.toString()
            val c = try {
                mgr.getCameraCharacteristics(id)
            } catch (e: Exception) {
                continue
            }

            val facing = when (c.get(CameraCharacteristics.LENS_FACING)) {
                CameraCharacteristics.LENS_FACING_BACK -> "belakang"
                CameraCharacteristics.LENS_FACING_FRONT -> "depan"
                else -> "lainnya"
            }
            val focal = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                ?.joinToString { "${it}mm" } ?: "?"
            val sensor = c.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
                ?.let { "${it.width} x ${it.height} mm" } ?: "?"
            val pixels = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
                ?.let { "${it.width} x ${it.height}" } ?: "?"
            val caps = c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
                ?.toSet() ?: emptySet()
            val isLogical = caps.contains(
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA
            )
            val hasDepth = caps.contains(
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_DEPTH_OUTPUT
            )
            val hw = when (c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL_3"
                else -> "?"
            }

            sb.appendLine("== Kamera $id ${if (id in listed) "" else "(TERSEMBUNYI)"} ==")
            sb.appendLine("Posisi        : $facing")
            sb.appendLine("Focal length  : $focal")
            sb.appendLine("Ukuran sensor : $sensor")
            sb.appendLine("Piksel        : $pixels")
            sb.appendLine("Hardware level: $hw")
            sb.appendLine("Logical multi : $isLogical")
            sb.appendLine("Depth output  : $hasDepth")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isLogical) {
                sb.appendLine("Lensa fisik   : ${c.physicalCameraIds.sorted()}")
            }
            sb.appendLine()
        }
        return sb.toString()
    }
}
