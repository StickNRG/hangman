package com.example.hangman

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val menuScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private lateinit var database: WordDatabase
    private lateinit var categorySpinner: Spinner
    private lateinit var startButton: Button

    private val backgroundColor = Color.rgb(16, 24, 39)
    private val panelColor = Color.rgb(29, 41, 59)
    private val buttonColor = Color.rgb(45, 58, 80)
    private val accentColor = Color.rgb(90, 145, 255)
    private val whiteColor = Color.WHITE
    private val mutedColor = Color.rgb(180, 192, 210)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        database = WordDatabase.getDatabase(this)

        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        window.decorView.systemUiVisibility = 0

        buildMenu()
        loadCategories()
    }

    private fun buildMenu() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(backgroundColor)
        }

        val scroll = android.widget.ScrollView(this).apply {
            isFillViewport = true
            addView(root)
        }

        val logo = TextView(this).apply {
            text = "☠"
            textSize = 58f
            gravity = Gravity.CENTER
            setTextColor(accentColor)
        }

        val title = TextView(this).apply {
            text = "ВИСЕЛИЦА"
            textSize = 32f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(whiteColor)
        }

        val subtitle = TextView(this).apply {
            text = "Угадай слово по буквам"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(mutedColor)
        }

        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                1, dp(32)
            )
        }

        val categoryLabel = TextView(this).apply {
            text = "ВЫБЕРИ ТЕМУ"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(mutedColor)
        }

        categorySpinner = Spinner(this).apply {
            background = roundedBackground(panelColor, 12)
            setPadding(dp(12), dp(4), dp(12), dp(4))
        }

        startButton = makeButton("▶   НАЧАТЬ ИГРУ", accentColor)

        val recordsButton = makeButton(
            "🏆   ТАБЛИЦА РЕКОРДОВ",
            buttonColor
        )

        val info = TextView(this).apply {
            text = "7 ошибок — и игра окончена!"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(mutedColor)
        }

        root.addView(logo, matchParams())
        root.addView(title, matchParams())
        root.addView(subtitle, matchParams())
        root.addView(spacer)

        root.addView(
            categoryLabel,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            }
        )

        root.addView(
            categorySpinner,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(58)
            ).apply {
                bottomMargin = dp(22)
            }
        )

        root.addView(
            startButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(58)
            ).apply {
                bottomMargin = dp(12)
            }
        )

        root.addView(
            recordsButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(58)
            ).apply {
                bottomMargin = dp(28)
            }
        )

        root.addView(info, matchParams())

        startButton.isEnabled = false
        startButton.alpha = 0.6f

        startButton.setOnClickListener {
            startGame()
        }

        recordsButton.setOnClickListener {
            showRecords()
        }

        setContentView(scroll)
    }

    private fun loadCategories() {
        menuScope.launch {
            try {
                val dao = database.wordDao()

                if (dao.count() == 0) {
                    insertDefaultWords()
                }

                val categories = dao.getCategories()

                if (categories.isEmpty()) {
                    Toast.makeText(
                        this@MainActivity,
                        "Не удалось найти категории слов",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val adapter = object : ArrayAdapter<String>(
                    this@MainActivity,
                    android.R.layout.simple_spinner_item,
                    categories
                ) {
                    private fun styleView(view: View): View {
                        (view as? TextView)?.apply {
                            setTextColor(whiteColor)
                            textSize = 18f
                            gravity = Gravity.CENTER_VERTICAL
                            setPadding(dp(14), dp(8), dp(14), dp(8))
                        }
                        return view
                    }

                    override fun getView(
                        position: Int,
                        convertView: View?,
                        parent: ViewGroup
                    ): View {
                        return styleView(
                            super.getView(position, convertView, parent)
                        )
                    }

                    override fun getDropDownView(
                        position: Int,
                        convertView: View?,
                        parent: ViewGroup
                    ): View {
                        return styleView(
                            super.getDropDownView(
                                position,
                                convertView,
                                parent
                            )
                        ).apply {
                            setBackgroundColor(panelColor)
                        }
                    }
                }

                adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
                )

                categorySpinner.adapter = adapter

                startButton.isEnabled = true
                startButton.alpha = 1f

            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Ошибка загрузки базы: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private suspend fun insertDefaultWords() {
        val dao = database.wordDao()

        val wordMap = mapOf(
            "Животные" to listOf(
                "КОШКА", "СОБАКА", "ТИГР", "ЛЕВ", "ВОЛК",
                "МЕДВЕДЬ", "ЗАЯЦ", "ЛИСА", "ЛОШАДЬ", "СЛОН",
                "ЖИРАФ", "ОБЕЗЬЯНА", "КРОКОДИЛ", "ДЕЛЬФИН",
                "ПИНГВИН", "ЧЕРЕПАХА", "БЕЛКА", "ЁЖ", "ОЛЕНЬ",
                "ПОПУГАЙ"
            ),
            "Страны" to listOf(
                "РОССИЯ", "ГЕРМАНИЯ", "ФРАНЦИЯ", "ИТАЛИЯ",
                "ИСПАНИЯ", "КИТАЙ", "ЯПОНИЯ", "БРАЗИЛИЯ",
                "КАНАДА", "АВСТРАЛИЯ", "АРГЕНТИНА", "ЕГИПЕТ",
                "ТУРЦИЯ", "НОРВЕГИЯ", "ШВЕЦИЯ", "ПОЛЬША",
                "МЕКСИКА", "ИНДИЯ", "ГРЕЦИЯ", "ПОРТУГАЛИЯ"
            ),
            "Профессии" to listOf(
                "ВРАЧ", "УЧИТЕЛЬ", "ПОВАР", "ИНЖЕНЕР",
                "ПИЛОТ", "ПОЖАРНЫЙ", "ПОЛИЦЕЙСКИЙ",
                "ПРОГРАММИСТ", "СТРОИТЕЛЬ", "ВОДИТЕЛЬ",
                "ХУДОЖНИК", "МУЗЫКАНТ", "ПИСАТЕЛЬ",
                "ПЕРЕВОДЧИК", "АРХИТЕКТОР", "ЭЛЕКТРИК",
                "ФЕРМЕР", "ЖУРНАЛИСТ", "ДИЗАЙНЕР",
                "ПАРИКМАХЕР"
            )
        )

        val words = wordMap.flatMap { (category, values) ->
            values.map { value ->
                Word(value = value, category = category)
            }
        }

        dao.insertAll(words)
    }

    private fun startGame() {
        val category = categorySpinner.selectedItem?.toString()

        if (category.isNullOrBlank()) {
            Toast.makeText(
                this,
                "Выбери категорию",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        menuScope.launch {
            try {
                val words = database.wordDao().getByCategory(category)

                if (words.isEmpty()) {
                    Toast.makeText(
                        this@MainActivity,
                        "В категории нет слов",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val intent = Intent(
                    this@MainActivity,
                    GameActivity::class.java
                )
                intent.putExtra("category", category)
                startActivity(intent)

            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Ошибка запуска: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showRecords() {
        val prefs = getSharedPreferences(
            "hangman_prefs",
            MODE_PRIVATE
        )

        val records = prefs.getString("records", "")
            .orEmpty()
            .split(",")
            .mapNotNull { it.toIntOrNull() }
            .sortedDescending()
            .take(10)

        val message = if (records.isEmpty()) {
            "Рекордов пока нет.\n\nСыграй первую партию!"
        } else {
            records.mapIndexed { index, score ->
                "${index + 1}.   $score очков"
            }.joinToString("\n")
        }

        AlertDialog.Builder(this)
            .setTitle("🏆 Таблица рекордов")
            .setMessage(message)
            .setPositiveButton("Назад", null)
            .show()
    }

    private fun makeButton(
        textValue: String,
        color: Int
    ): Button {
        return Button(this).apply {
            text = textValue
            textSize = 16f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(whiteColor)
            background = roundedBackground(color, 14)
            stateListAnimator = null
        }
    }

    private fun roundedBackground(
        color: Int,
        radius: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun matchParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    private fun dp(value: Int): Int {
        return (
                value * resources.displayMetrics.density
                ).toInt()
    }

    override fun onDestroy() {
        menuScope.cancel()
        super.onDestroy()
    }
}