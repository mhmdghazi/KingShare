package com.kingshare.app

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.BaseColumns
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.text.TextUtils
import android.text.format.Formatter
import android.util.LruCache
import android.util.Size
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.io.File
import java.util.concurrent.Executors

internal enum class PickerTab { PHOTOS, VIDEOS, AUDIO, APPS, FILES }

internal class PickerItem(
    val key: String,
    val uri: Uri,
    val name: String,
    val size: Long,
    val pkg: String = "",
    val id: Long = 0L
)

class FilePickerActivity : AppCompatActivity() {

    private val navyDark = Color.parseColor("#0F2A66")
    private val navyLight = Color.parseColor("#2F63D6")
    private val tileBg = Color.parseColor("#E8EEFB")
    private val gridBg = Color.parseColor("#EEF3FD")
    private val muted = Color.parseColor("#6B7488")
    private val tabIdle = Color.parseColor("#C7D6F5")
    private val match = ViewGroup.LayoutParams.MATCH_PARENT
    private val wrap = ViewGroup.LayoutParams.WRAP_CONTENT

    private var tab = PickerTab.PHOTOS
    private var items: List<PickerItem> = emptyList()
    private val selected = LinkedHashSet<String>()
    private val addedFiles = ArrayList<PickerItem>()
    private var askedOnce = false
    private var openedSettings = false
    private var tileSize = 0

    private val ui = Handler(Looper.getMainLooper())
    private val pool = Executors.newFixedThreadPool(3)
    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    private lateinit var grid: GridView
    private lateinit var addBar: TextView
    private lateinit var emptyBox: LinearLayout
    private lateinit var emptyText: TextView
    private lateinit var emptyButton: TextView
    private lateinit var sendButton: TextView
    private val tabLabels = ArrayList<TextView>()
    private val tabLines = ArrayList<View>()

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { showTab() }

    private val openDocLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        for (u in uris) addDocument(u)
        if (tab == PickerTab.FILES) showTab()
        updateSend()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = navyDark
        window.navigationBarColor = Color.WHITE
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        tileSize = (resources.displayMetrics.widthPixels - dp(3) * 4) / 3

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.WHITE)

        root.addView(buildHeader(), LinearLayout.LayoutParams(match, wrap))

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL

        addBar = buildAddBar()
        val addLp = LinearLayout.LayoutParams(match, dp(52))
        addLp.setMargins(dp(16), dp(10), dp(16), dp(10))
        content.addView(addBar, addLp)

        val frame = FrameLayout(this)

        grid = GridView(this)
        grid.setBackgroundColor(gridBg)
        grid.selector = ColorDrawable(Color.TRANSPARENT)
        grid.clipToPadding = false
        grid.setOnItemClickListener { _, _, position, _ ->
            if (position in items.indices) toggle(items[position])
        }
        frame.addView(grid, FrameLayout.LayoutParams(match, match))

        emptyBox = buildEmpty()
        frame.addView(emptyBox, FrameLayout.LayoutParams(match, match))

        content.addView(frame, LinearLayout.LayoutParams(match, 0, 1f))
        root.addView(content, LinearLayout.LayoutParams(match, 0, 1f))
        root.addView(buildBottomBar(), LinearLayout.LayoutParams(match, wrap))

        setContentView(root)
        updateSend()
        showTab()

        if (!granted(tab)) {
            askedOnce = true
            permLauncher.launch(permissionsToRequest())
        }
    }

    override fun onResume() {
        super.onResume()
        if (openedSettings) {
            openedSettings = false
            showTab()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        pool.shutdownNow()
    }

    private fun buildHeader(): LinearLayout {
        val header = LinearLayout(this)
        header.orientation = LinearLayout.VERTICAL
        header.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(navyDark, navyLight)
        )

        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        top.setPadding(dp(8), dp(10), dp(20), dp(4))

        val rtl = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val back = TextView(this)
        back.text = if (rtl) "\u2192" else "\u2190"
        back.textSize = 26f
        back.setTextColor(Color.WHITE)
        back.setPadding(dp(12), dp(4), dp(12), dp(4))
        back.setOnClickListener { finish() }
        top.addView(back)

        val title = TextView(this)
        title.text = getString(R.string.picker_title)
        title.textSize = 20f
        title.typeface = Typeface.DEFAULT_BOLD
        title.setTextColor(Color.WHITE)
        top.addView(title, LinearLayout.LayoutParams(0, wrap, 1f))

        header.addView(top, LinearLayout.LayoutParams(match, wrap))
        header.addView(buildTabs(), LinearLayout.LayoutParams(match, wrap))
        return header
    }

    private fun buildTabs(): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val names = intArrayOf(
            R.string.tab_photos,
            R.string.tab_videos,
            R.string.tab_audio,
            R.string.tab_apps,
            R.string.tab_files
        )
        val tabs = PickerTab.values()
        for (i in tabs.indices) {
            val cell = LinearLayout(this)
            cell.orientation = LinearLayout.VERTICAL

            val label = TextView(this)
            label.text = getString(names[i])
            label.textSize = 14f
            label.gravity = Gravity.CENTER
            label.maxLines = 1
            label.ellipsize = TextUtils.TruncateAt.END
            label.setPadding(dp(2), dp(10), dp(2), dp(10))
            cell.addView(label, LinearLayout.LayoutParams(match, wrap))

            val line = View(this)
            cell.addView(line, LinearLayout.LayoutParams(match, dp(3)))

            cell.setOnClickListener {
                tab = tabs[i]
                showTab()
                if (!granted(tab) && !askedOnce) {
                    askedOnce = true
                    permLauncher.launch(permissionsToRequest())
                }
            }
            row.addView(cell, LinearLayout.LayoutParams(0, wrap, 1f))
            tabLabels.add(label)
            tabLines.add(line)
        }
        return row
    }

    private fun buildAddBar(): TextView {
        val b = TextView(this)
        b.text = getString(R.string.add_files)
        b.textSize = 16f
        b.typeface = Typeface.DEFAULT_BOLD
        b.setTextColor(navyDark)
        b.gravity = Gravity.CENTER
        val bg = GradientDrawable()
        bg.cornerRadius = dp(16).toFloat()
        bg.setColor(Color.WHITE)
        bg.setStroke(dp(2), navyLight)
        b.background = bg
        b.visibility = View.GONE
        b.setOnClickListener { openDocLauncher.launch(arrayOf("*/*")) }
        return b
    }

    private fun buildEmpty(): LinearLayout {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.gravity = Gravity.CENTER
        box.setPadding(dp(32), dp(32), dp(32), dp(32))
        box.setBackgroundColor(Color.WHITE)
        box.visibility = View.GONE

        emptyText = TextView(this)
        emptyText.textSize = 17f
        emptyText.gravity = Gravity.CENTER
        emptyText.setTextColor(muted)
        box.addView(emptyText, LinearLayout.LayoutParams(match, wrap))

        emptyButton = TextView(this)
        emptyButton.text = getString(R.string.grant_permission)
        emptyButton.textSize = 17f
        emptyButton.typeface = Typeface.DEFAULT_BOLD
        emptyButton.setTextColor(Color.WHITE)
        emptyButton.gravity = Gravity.CENTER
        emptyButton.setPadding(dp(28), dp(14), dp(28), dp(14))
        val bg = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(navyDark, navyLight)
        )
        bg.cornerRadius = dp(16).toFloat()
        emptyButton.background = bg
        emptyButton.setOnClickListener {
            if (askedOnce) {
                openedSettings = true
                startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", packageName, null)
                    )
                )
            } else {
                askedOnce = true
                permLauncher.launch(permissionsToRequest())
            }
        }
        val lp = LinearLayout.LayoutParams(wrap, wrap)
        lp.topMargin = dp(18)
        box.addView(emptyButton, lp)
        return box
    }

    private fun buildBottomBar(): LinearLayout {
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.VERTICAL

        val line = View(this)
        line.setBackgroundColor(Color.parseColor("#E3EAF8"))
        bar.addView(line, LinearLayout.LayoutParams(match, dp(1)))

        val pad = LinearLayout(this)
        pad.setPadding(dp(16), dp(12), dp(16), dp(12))
        pad.setBackgroundColor(Color.WHITE)

        sendButton = TextView(this)
        sendButton.textSize = 18f
        sendButton.typeface = Typeface.DEFAULT_BOLD
        sendButton.setTextColor(Color.WHITE)
        sendButton.gravity = Gravity.CENTER
        val bg = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(navyDark, navyLight)
        )
        bg.cornerRadius = dp(18).toFloat()
        sendButton.background = bg
        sendButton.setOnClickListener {
            if (selected.isNotEmpty()) {
                val intent = Intent(this, SendActivity::class.java)
                intent.putStringArrayListExtra("uris", ArrayList(selected))
                startActivity(intent)
            }
        }
        pad.addView(sendButton, LinearLayout.LayoutParams(match, dp(56)))
        bar.addView(pad, LinearLayout.LayoutParams(match, wrap))
        return bar
    }

    private fun updateTabs() {
        val tabs = PickerTab.values()
        for (i in tabs.indices) {
            val active = tabs[i] == tab
            tabLabels[i].setTextColor(if (active) Color.WHITE else tabIdle)
            tabLabels[i].typeface = if (active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            tabLines[i].setBackgroundColor(if (active) Color.WHITE else Color.TRANSPARENT)
        }
    }

    private fun updateSend() {
        sendButton.text = getString(R.string.send_selected, selected.size)
        sendButton.alpha = if (selected.isEmpty()) 0.45f else 1f
    }

    private fun granted(t: PickerTab): Boolean {
        if (t == PickerTab.APPS || t == PickerTab.FILES) return true
        val p = if (Build.VERSION.SDK_INT >= 33) {
            when (t) {
                PickerTab.PHOTOS -> Manifest.permission.READ_MEDIA_IMAGES
                PickerTab.VIDEOS -> Manifest.permission.READ_MEDIA_VIDEO
                else -> Manifest.permission.READ_MEDIA_AUDIO
            }
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED
    }

    private fun permissionsToRequest(): Array<String> {
        return if (Build.VERSION.SDK_INT >= 33) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun showEmpty(message: String, showButton: Boolean) {
        grid.visibility = View.GONE
        emptyBox.visibility = View.VISIBLE
        emptyText.text = message
        emptyButton.visibility = if (showButton) View.VISIBLE else View.GONE
    }

    private fun showTab() {
        updateTabs()
        addBar.visibility = if (tab == PickerTab.FILES) View.VISIBLE else View.GONE
        grid.adapter = null
        items = emptyList()

        if (!granted(tab)) {
            showEmpty(getString(R.string.permission_needed), true)
            return
        }

        val t = tab
        if (t == PickerTab.FILES) {
            items = ArrayList(addedFiles)
            bindGrid()
            return
        }

        pool.execute {
            val list = if (t == PickerTab.APPS) queryApps() else queryMedia(t)
            ui.post {
                if (isFinishing || isDestroyed || t != tab) return@post
                items = list
                bindGrid()
            }
        }
    }

    private fun bindGrid() {
        if (items.isEmpty()) {
            showEmpty(getString(R.string.no_files), false)
            return
        }
        emptyBox.visibility = View.GONE
        grid.visibility = View.VISIBLE

        if (tab == PickerTab.PHOTOS || tab == PickerTab.VIDEOS) {
            val gap = dp(3)
            grid.setPadding(gap, gap, gap, gap)
            grid.numColumns = 3
            grid.horizontalSpacing = gap
            grid.verticalSpacing = gap
        } else {
            grid.setPadding(0, 0, 0, 0)
            grid.numColumns = 1
            grid.horizontalSpacing = 0
            grid.verticalSpacing = dp(1)
        }
        grid.adapter = PickerAdapter(items, tab)
    }

    private fun toggle(item: PickerItem) {
        if (!selected.remove(item.key)) selected.add(item.key)
        (grid.adapter as? BaseAdapter)?.notifyDataSetChanged()
        updateSend()
    }

    private fun addDocument(u: Uri) {
        val key = u.toString()
        if (addedFiles.any { it.key == key }) {
            selected.add(key)
            return
        }
        try {
            contentResolver.takePersistableUriPermission(
                u, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (e: Exception) {
        }
        var name = u.lastPathSegment ?: "file"
        var size = 0L
        try {
            contentResolver.query(
                u,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null, null, null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val s = c.getColumnIndex(OpenableColumns.SIZE)
                    if (n >= 0) name = c.getString(n) ?: name
                    if (s >= 0 && !c.isNull(s)) size = c.getLong(s)
                }
            }
        } catch (e: Exception) {
        }
        addedFiles.add(0, PickerItem(key, u, name, size))
        selected.add(key)
    }

    private fun queryMedia(t: PickerTab): List<PickerItem> {
        val collection: Uri = when (t) {
            PickerTab.PHOTOS -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            PickerTab.VIDEOS -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            else -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            BaseColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE
        )
        val sort = MediaStore.MediaColumns.DATE_ADDED + " DESC"
        val out = ArrayList<PickerItem>()
        try {
            contentResolver.query(collection, projection, null, null, sort)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(BaseColumns._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val uri = ContentUris.withAppendedId(collection, id)
                    out.add(
                        PickerItem(
                            uri.toString(),
                            uri,
                            c.getString(nameCol) ?: "",
                            c.getLong(sizeCol),
                            "",
                            id
                        )
                    )
                }
            }
        } catch (e: Exception) {
        }
        return out
    }

    private fun queryApps(): List<PickerItem> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN)
        intent.addCategory(Intent.CATEGORY_LAUNCHER)
        val out = ArrayList<PickerItem>()
        val seen = HashSet<String>()
        try {
            for (ri in pm.queryIntentActivities(intent, 0)) {
                val ai = ri.activityInfo.applicationInfo
                val pkg = ai.packageName
                if (pkg == packageName || !seen.add(pkg)) continue
                val path = ai.sourceDir ?: continue
                val f = File(path)
                val uri = Uri.fromFile(f)
                out.add(PickerItem(uri.toString(), uri, ri.loadLabel(pm).toString(), f.length(), pkg))
            }
        } catch (e: Exception) {
        }
        out.sortBy { it.name.lowercase() }
        return out
    }

    @Suppress("DEPRECATION")
    private fun loadThumb(t: PickerTab, item: PickerItem): Bitmap? {
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                contentResolver.loadThumbnail(item.uri, Size(256, 256), null)
            } else if (t == PickerTab.PHOTOS) {
                MediaStore.Images.Thumbnails.getThumbnail(
                    contentResolver, item.id, MediaStore.Images.Thumbnails.MINI_KIND, null
                )
            } else {
                MediaStore.Video.Thumbnails.getThumbnail(
                    contentResolver, item.id, MediaStore.Video.Thumbnails.MINI_KIND, null
                )
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun toBitmap(d: Drawable, px: Int): Bitmap {
        if (d is BitmapDrawable && d.bitmap != null) return d.bitmap
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        d.setBounds(0, 0, px, px)
        d.draw(c)
        return bmp
    }

    private
