package com.kingshare.app

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.BaseColumns
import android.provider.MediaStore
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
import java.util.concurrent.Executors

class FilePickerActivity : AppCompatActivity() {

    private val navy = Color.parseColor("#0F2A66")
    private val navyLight = Color.parseColor("#2F63D6")
    private val pageBg = Color.parseColor("#F6F8FC")

    private class Item(val uri: Uri, val name: String, val kind: Int)

    private val selected = LinkedHashSet<Uri>()
    private var items: List<Item> = emptyList()
    private var currentKind = 0
    private val io = Executors.newFixedThreadPool(3)
    private val ui = Handler(Looper.getMainLooper())
    private val cache = LruCache<String, Bitmap>(150)
    private val tabViews = mutableListOf<TextView>()

    private lateinit var grid: GridView
    private lateinit var adapter: ItemAdapter
    private lateinit var countText: TextView
    private lateinit var emptyText: TextView
    private lateinit var confirm: TextView
    private var cell = 0

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (hasAnyPermission()) {
            selectTab(0)
        } else {
            emptyText.text = "لم يتم منح إذن الوصول إلى الملفات"
            emptyText.visibility = View.VISIBLE
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun neededPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= 33) arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO
        ) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

    private fun hasAnyPermission(): Boolean = neededPermissions().any {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        cell = resources.displayMetrics.widthPixels / 3

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(pageBg)

        // الشريط الأزرق
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPadding(dp(8), dp(12), dp(20), dp(12))
        bar.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(navy, navyLight)
        )

        val close = TextView(this)
        close.text = "\u2715"
        close.textSize = 22f
        close.setTextColor(Color.WHITE)
        close.setPadding(dp(14), dp(6), dp(14), dp(6))
        close.setOnClickListener { finish() }
        bar.addView(close)

        val title = TextView(this)
        title.text = "اختر الملفات"
        title.textSize = 20f
        title.typeface = Typeface.DEFAULT_BOLD
        title.setTextColor(Color.WHITE)
        bar.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        countText = TextView(this)
        countText.text = "0"
        countText.textSize = 18f
        countText.typeface = Typeface.DEFAULT_BOLD
        countText.setTextColor(Color.WHITE)
        bar.addView(countText)

        root.addView(bar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        // التبويبات
        val tabs = LinearLayout(this)
        tabs.orientation = LinearLayout.HORIZONTAL
        listOf("الصور", "الفيديو", "الموسيقى").forEachIndexed { i, name ->
            val t = TextView(this)
            t.text = name
            t.textSize = 16f
            t.gravity = Gravity.CENTER
            t.setPadding(0, dp(14), 0, dp(14))
            t.setOnClickListener { selectTab(i) }
            tabViews.add(t)
            tabs.addView(t, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        root.addView(tabs, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        // الشبكة
        val frame = FrameLayout(this)
        grid = GridView(this)
        grid.numColumns = 3
        grid.horizontalSpacing = 0
        grid.verticalSpacing = 0
        adapter = ItemAdapter()
        grid.adapter = adapter
        grid.setOnItemClickListener { _, _, pos, _ ->
            val u = items[pos].uri
            if (!selected.add(u)) selected.remove(u)
            adapter.notifyDataSetChanged()
            updateCount()
        }
        frame.addView(grid, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))

        emptyText = TextView(this)
        emptyText.text = "لا توجد ملفات هنا"
        emptyText.textSize = 16f
        emptyText.setTextColor(Color.parseColor("#7A8499"))
        emptyText.visibility = View.GONE
        frame.addView(emptyText, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
        ))
        root.addView(frame, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        // زر التأكيد
        confirm = TextView(this)
        confirm.textSize = 18f
        confirm.typeface = Typeface.DEFAULT_BOLD
        confirm.setTextColor(Color.WHITE)
        confirm.gravity = Gravity.CENTER
        val cbg = GradientDrawable(
            GradientDrawable.Orientation.TL_BR, intArrayOf(navy, navyLight)
        )
        cbg.cornerRadius = dp(18).toFloat()
        confirm.background = cbg
        confirm.setOnClickListener { finishWithResult() }
        val cp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56))
        cp.setMargins(dp(16), dp(10), dp(16), dp(16))
        root.addView(confirm, cp)

        setContentView(root)
        styleTabs()
        updateCount()

        if (hasAnyPermission()) selectTab(0) else permLauncher.launch(neededPermissions())
    }

    private fun styleTabs() {
        tabViews.forEachIndexed { i, t ->
            val on = i == currentKind
            t.setTextColor(if (on) navy else Color.parseColor("#7A8499"))
            t.typeface = if (on) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            t.setBackgroundColor(if (on) Color.parseColor("#E3ECFB") else Color.WHITE)
        }
    }

    private fun selectTab(i: Int) {
        currentKind = i
        styleTabs()
        loadItems()
    }

    private fun updateCount() {
        val n = selected.size
        countText.text = n.toString()
        confirm.text = if (n > 0) "تأكيد ($n)" else "تأكيد"
        confirm.alpha = if (n > 0) 1f else 0.5f
        confirm.isEnabled = n > 0
    }

    private fun finishWithResult() {
        val data = Intent()
        data.putStringArrayListExtra("uris", ArrayList(selected.map { it.toString() }))
        setResult(RESULT_OK, data)
        finish()
    }

    private fun loadItems() {
        val kind = currentKind
        emptyText.text = "لا توجد ملفات هنا"
        emptyText.visibility = View.GONE
        io.execute {
            val list = query(kind)
            ui.post {
                if (kind != currentKind) return@post
                items = list
                adapter.notifyDataSetChanged()
                grid.setSelection(0)
                emptyText.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun query(kind: Int): List<Item> {
        val collection = when (kind) {
            0 -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            1 -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            else -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val out = ArrayList<Item>()
        try {
            val proj = arrayOf(BaseColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME)
            contentResolver.query(
                collection, proj, null, null,
                MediaStore.MediaColumns.DATE_ADDED + " DESC"
            )?.use { c ->
                val iId = c.getColumnIndexOrThrow(BaseColumns._ID)
                val iName = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                while (c.moveToNext() && out.size < 2000) {
                    out.add(
                        Item(
                            ContentUris.withAppendedId(collection, c.getLong(iId)),
                            c.getString(iName) ?: "",
                            kind
                        )
                    )
                }
            }
        } catch (e: Exception) {
            // لا إذن أو خطأ في القراءة: تظهر قائمة فارغة
        }
        return out
    }

    private fun loadThumb(item: Item): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= 29) {
            contentResolver.loadThumbnail(item.uri, Size(300, 300), null)
        } else {
            val id = ContentUris.parseId(item.uri)
            when (item.kind) {
                0 -> MediaStore.Images.Thumbnails.getThumbnail(
                    contentResolver, id, MediaStore.Images.Thumbnails.MINI_KIND, null
                )
                1 -> MediaStore.Video.Thumbnails.getThumbnail(
                    contentResolver, id, MediaStore.Video.Thumbnails.MINI_KIND, null
                )
                else -> null
            }
        }
    } catch (e: Exception) {
        null
    }

    private fun makeCell(): FrameLayout {
        val f = FrameLayout(this)
        f.layoutParams = AbsListView.LayoutParams(cell, cell)
        f.setPadding(dp(1), dp(1), dp(1), dp(1))
        f.setBackgroundColor(Color.parseColor("#E3E8F1"))

        val img = ImageView(this)
        img.scaleType = ImageView.ScaleType.CENTER_CROP
        f.addView(img, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))

        val name = TextView(this)
        name.textSize = 10f
        name.maxLines = 1
        name.ellipsize = android.text.TextUtils.TruncateAt.END
        name.setTextColor(Color.WHITE)
        name.setBackgroundColor(Color.parseColor("#99000000"))
        name.setPadding(dp(4), dp(3), dp(4), dp(3))
        f.addView(name, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
        ))

        val check = TextView(this)
        check.text = "\u2713"
        check.textSize = 14f
        check.typeface = Typeface.DEFAULT_BOLD
        check.setTextColor(Color.WHITE)
        check.gravity = Gravity.CENTER
        val cbg = GradientDrawable()
        cbg.shape = GradientDrawable.OVAL
        cbg.setColor(navyLight)
        cbg.setStroke(dp(2), Color.WHITE)
        check.background = cbg
        val cp = FrameLayout.LayoutParams(dp(26), dp(26), Gravity.TOP or Gravity.END)
        cp.setMargins(dp(6), dp(6), dp(6), dp(6))
        f.addView(check, cp)
        return f
    }

    private inner class ItemAdapter : BaseAdapter() {
        override fun getCount(): Int = items.size
        override fun getItem(position: Int): Any = items[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val v = (convertView as? FrameLayout) ?: makeCell()
            val item = items[position]
            val img = v.getChildAt(0) as ImageView
            val name = v.getChildAt(1) as TextView
            val check = v.getChildAt(2) as TextView

            name.text = item.name
            val isSel = selected.contains(item.uri)
            check.visibility = if (isSel) View.VISIBLE else View.GONE
            img.alpha = if (isSel) 0.55f else 1f

            val key = item.uri.toString()
            img.tag = key
            img.setImageBitmap(null)
            val cached = cache.get(key)
            if (cached != null) {
                img.setImageBitmap(cached)
            } else {
                io.execute {
                    val bmp = loadThumb(item)
                    if (bmp != null) {
                        cache.put(key, bmp)
                        ui.post { if (img.tag == key) img.setImageBitmap(bmp) }
                    }
                }
            }
            return v
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        io.shutdown()
    }
}
