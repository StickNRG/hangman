
package com.example.hangman

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.GridLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class GameActivity : AppCompatActivity() {

    private val gameScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private lateinit var database: WordDatabase
    private lateinit var hangmanView: HangmanView
    private lateinit var wordText: TextView
    private lateinit var errorsText: TextView
    private lateinit var lettersGrid: GridLayout

    private var secretWord = ""
    private var guessedLetters = mutableSetOf<Char>()
    private var errors = 0
    private var score = 0
    private var finished = false

    private val alphabet = "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ"


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)

        database = WordDatabase.getDatabase(this)

        hangmanView = findViewById(R.id.hangmanView)
        wordText = findViewById(R.id.wordText)
        errorsText = findViewById(R.id.errorsText)
        lettersGrid = findViewById(R.id.lettersGrid)

        if (savedInstanceState != null) {
            secretWord = savedInstanceState.getString("word", "")
            guessedLetters = savedInstanceState
                .getString("guessed", "")
                .toSet()
                .toMutableSet()
            errors = savedInstanceState.getInt("errors", 0)
            score = savedInstanceState.getInt("score", 0)
            finished = savedInstanceState.getBoolean("finished", false)

            if (secretWord.isNotEmpty()) {
                showGame()
            } else {
                loadWord()
            }
        } else {
            loadWord()
        }
    }

    private fun loadWord() {
        val category = intent.getStringExtra("category") ?: "Животные"

        gameScope.launch {
            try {
                val words = database.wordDao().getByCategory(category)

                if (words.isEmpty()) {
                    Toast.makeText(
                        this@GameActivity,
                        "В категории «$category» пока нет слов",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                    return@launch
                }

                secretWord = words.random().value.uppercase()
                guessedLetters.clear()
                errors = 0
                score = 0
                finished = false

                showGame()
            } catch (e: Exception) {
                Toast.makeText(
                    this@GameActivity,
                    "Не удалось загрузить слова: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        }
    }

    private fun showGame() {
        hangmanView.errors = errors
        updateWord()
        updateErrors()
        createAlphabet()

        if (finished) {
            showResultDialog()
        }
    }

    private fun updateWord() {
        wordText.text = secretWord.map { letter ->
            if (letter in guessedLetters) letter.toString() else "＿"
        }.joinToString(" ")

        wordText.textSize = 26f
    }

    private fun updateErrors() {
        errorsText.text = "Ошибки: $errors / 7     Очки: $score"
    }

    private fun createAlphabet() {
        lettersGrid.removeAllViews()
        lettersGrid.columnCount = 6

        alphabet.forEach { letter ->
            val button = Button(this).apply {
                text = letter.toString()
                textSize = 13f
                isAllCaps = false
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, 0)

                val params = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(44)
                    columnSpec = GridLayout.spec(
                        GridLayout.UNDEFINED, 1f
                    )
                    setMargins(dp(2), dp(2), dp(2), dp(2))
                }

                layoutParams = params
                isEnabled = letter !in guessedLetters && !finished

                setBackgroundColor(
                    if (letter in guessedLetters) {
                        Color.GRAY
                    } else {
                        Color.rgb(45, 58, 80)
                    }
                )

                setOnClickListener {
                    guessLetter(letter)
                }
            }

            lettersGrid.addView(button)
        }
    }

    private fun guessLetter(letter: Char) {
        if (finished || letter in guessedLetters) return

        guessedLetters.add(letter)

        if (letter !in secretWord) {
            errors++
        }

        hangmanView.errors = errors

        when {
            secretWord.all { it in guessedLetters } -> {
                finished = true
                score = (100 - errors * 10).coerceAtLeast(30)
                saveRecord(score)
                updateWord()
                updateErrors()
                createAlphabet()
                showResultDialog()
            }

            errors >= 7 -> {
                finished = true
                score = 0
                updateWord()
                updateErrors()
                createAlphabet()
                showResultDialog()
            }

            else -> {
                updateWord()
                updateErrors()
                createAlphabet()
            }
        }
    }

    private fun saveRecord(newScore: Int) {
        val prefs = getSharedPreferences(
            "hangman_prefs",
            MODE_PRIVATE
        )

        val records = prefs.getString("records", "")
            .orEmpty()
            .split(",")
            .mapNotNull { it.toIntOrNull() }

        val updated = (records + newScore)
            .sortedDescending()
            .take(10)

        prefs.edit()
            .putString("records", updated.joinToString(","))
            .apply()
    }

    private fun showResultDialog() {
        val won = secretWord.all { it in guessedLetters }

        AlertDialog.Builder(this)
            .setTitle(if (won) "Ты победил!" else "Игра окончена")
            .setMessage(
                "Загаданное слово: $secretWord\n" +
                        "Ошибок: $errors из 7\n" +
                        "Очки: $score"
            )
            .setCancelable(false)
            .setPositiveButton("Ещё раз") { _, _ ->
                finished = false
                secretWord = ""
                guessedLetters.clear()
                errors = 0
                score = 0
                hangmanView.errors = 0

                loadWord()
            }
            .setNegativeButton("В меню") { _, _ ->
                finish()
            }
            .show()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putString("word", secretWord)
        outState.putString("guessed", guessedLetters.joinToString(""))
        outState.putInt("errors", errors)
        outState.putInt("score", score)
        outState.putBoolean("finished", finished)
    }

    override fun onDestroy() {
        gameScope.cancel()
        super.onDestroy()
    }
}
