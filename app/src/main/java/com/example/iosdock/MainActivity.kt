package com.example.iosdock

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private lateinit var slotViews: List<ImageView>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val switchEnable = findViewById<SwitchMaterial>(R.id.switch_enable)
        val btnAccessibility = findViewById<Button>(R.id.btn_accessibility)
        val switchDark = findViewById<SwitchMaterial>(R.id.switch_dark)
        val btnReset = findViewById<Button>(R.id.btn_reset)

        slotViews = listOf(
            findViewById(R.id.slot_0),
            findViewById(R.id.slot_1),
            findViewById(R.id.slot_2),
            findViewById(R.id.slot_3)
        )

        slotViews.forEachIndexed { index, view ->
            view.setOnClickListener { showAppPicker(index) }
        }

        btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        switchEnable.isChecked = DockPrefs.getEnabled(this)
        switchEnable.setOnCheckedChangeListener { _, isChecked ->
            DockPrefs.setEnabled(this, isChecked)
            DockAccessibilityService.instance?.buildOrUpdateDock()
        }

        switchDark.isChecked = DockPrefs.isDarkGlass(this)
        switchDark.setOnCheckedChangeListener { _, isChecked ->
            DockPrefs.setDarkGlass(this, isChecked)
            DockAccessibilityService.instance?.buildOrUpdateDock()
        }

        btnReset.setOnClickListener {
            DockPrefs.resetDefaults(this)
            syncUi()
            DockAccessibilityService.instance?.buildOrUpdateDock()
        }

        setupSlider(R.id.seek_width, R.id.lbl_width, "Width", "dp",
            { DockPrefs.getWidth(this) }, { DockPrefs.setWidth(this, it) })

        setupSlider(R.id.seek_height, R.id.lbl_height, "Height", "dp",
            { DockPrefs.getHeight(this) }, { DockPrefs.setHeight(this, it) })

        setupSlider(R.id.seek_pos_y, R.id.lbl_pos_y, "Vertical Position (Bottom)", "dp",
            { DockPrefs.getPosY(this) }, { DockPrefs.setPosY(this, it) })

        setupSlider(R.id.seek_pos_x, R.id.lbl_pos_x, "Horizontal Offset", "dp",
            { DockPrefs.getPosX(this) }, { DockPrefs.setPosX(this, it) })

        setupSlider(R.id.seek_radius, R.id.lbl_radius, "Corner Radius", "dp",
            { DockPrefs.getRadius(this) }, { DockPrefs.setRadius(this, it) })

        setupSlider(R.id.seek_icon_size, R.id.lbl_icon_size, "Icon Size", "dp",
            { DockPrefs.getIconSize(this) }, { DockPrefs.setIconSize(this, it) })

        setupSlider(R.id.seek_opacity, R.id.lbl_opacity, "Glass Opacity", "%",
            { DockPrefs.getOpacity(this) }, { DockPrefs.setOpacity(this, it) })

        loadSlotIcons()
    }

    private fun setupSlider(
        seekId: Int,
        lblId: Int,
        title: String,
        unit: String,
        getter: () -> Int,
        setter: (Int) -> Unit
    ) {
        val seek = findViewById<SeekBar>(seekId)
        val lbl = findViewById<TextView>(lblId)
        val current = getter()
        seek.progress = current
        lbl.text = "$title: $current $unit"

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                lbl.text = "$title: $progress $unit"
                if (fromUser) {
                    setter(progress)
                    DockAccessibilityService.instance?.buildOrUpdateDock()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun syncUi() {
        findViewById<SeekBar>(R.id.seek_width).progress = DockPrefs.getWidth(this)
        findViewById<SeekBar>(R.id.seek_height).progress = DockPrefs.getHeight(this)
        findViewById<SeekBar>(R.id.seek_pos_y).progress = DockPrefs.getPosY(this)
        findViewById<SeekBar>(R.id.seek_pos_x).progress = DockPrefs.getPosX(this)
        findViewById<SeekBar>(R.id.seek_radius).progress = DockPrefs.getRadius(this)
        findViewById<SeekBar>(R.id.seek_icon_size).progress = DockPrefs.getIconSize(this)
        findViewById<SeekBar>(R.id.seek_opacity).progress = DockPrefs.getOpacity(this)
        findViewById<SwitchMaterial>(R.id.switch_dark).isChecked = DockPrefs.isDarkGlass(this)
    }

    private fun loadSlotIcons() {
        slotViews.forEachIndexed { index, iv ->
            val pkg = DockPrefs.getAppPackage(this, index)
            if (pkg != null) {
                try {
                    iv.setImageDrawable(packageManager.getApplicationIcon(pkg))
                } catch (e: Exception) {
                    iv.setImageResource(android.R.drawable.ic_input_add)
                }
            }
        }
    }

    private fun showAppPicker(slot: Int) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(intent, 0)
            .sortedBy { it.loadLabel(packageManager).toString() }

        val appNames = apps.map { it.loadLabel(packageManager).toString() }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Select App for Slot ${slot + 1}")
            .setItems(appNames) { _, which ->
                val pkg = apps[which].activityInfo.packageName
                DockPrefs.setAppPackage(this, slot, pkg)
                loadSlotIcons()
                DockAccessibilityService.instance?.buildOrUpdateDock()
            }
            .show()
    }
}
