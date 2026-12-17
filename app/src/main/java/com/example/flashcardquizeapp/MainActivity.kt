package com.example.flashcardquizeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private data class Flashcard(
    val question: String,
    val answer: String
)

private val starterCards = listOf(
    Flashcard(
        "What does DBMS stand for?",
        "Database Management System."
    ),
    Flashcard(
        "What is a primary key?",
        "A column or combination of columns that uniquely identifies each row in a table."
    ),
    Flashcard(
        "Two students have the same name. How can we identify each one?",
        "Use a unique roll number for each student."
    )
)

class MainActivity : ComponentActivity() {

    private val preferences by lazy {
        getSharedPreferences("flashcard_quiz", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialCards = loadCards()

        setContent {
            MaterialTheme {
                FlashcardScreen(
                    initialCards = initialCards,
                    onSave = ::saveCards
                )
            }
        }
    }

    private fun loadCards(): List<Flashcard> {
        val saved = preferences.getString("cards", null) ?: return starterCards

        return try {
            val array = JSONArray(saved)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                Flashcard(
                    question = item.getString("question"),
                    answer = item.getString("answer")
                )
            }
        } catch (error: JSONException) {
            starterCards
        }
    }

    private fun saveCards(cards: List<Flashcard>) {
        val array = JSONArray()

        for (card in cards) {
            val item = JSONObject()
            item.put("question", card.question)
            item.put("answer", card.answer)
            array.put(item)
        }

        preferences.edit().putString("cards", array.toString()).apply()
    }
}

@Composable
private fun FlashcardScreen(
    initialCards: List<Flashcard>,
    onSave: (List<Flashcard>) -> Unit
) {
    var cards by remember { mutableStateOf(initialCards) }
    var selectedIndex by rememberSaveable { mutableStateOf(0) }
    var showingAnswer by rememberSaveable { mutableStateOf(false) }

    var dialog by rememberSaveable { mutableStateOf("") }
    var questionInput by rememberSaveable { mutableStateOf("") }
    var answerInput by rememberSaveable { mutableStateOf("") }

    val index = selectedIndex.coerceIn(0, cards.lastIndex.coerceAtLeast(0))
    val currentCard = cards.getOrNull(index)

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "DBMS Flashcard Quiz",
                style = MaterialTheme.typography.headlineMedium
            )

            if (currentCard == null) {
                Text("Your deck is empty. Tap Add to create your first flashcard.")
            } else {
                Text(
                    text = "Card ${index + 1} of ${cards.size}",
                    color = MaterialTheme.colorScheme.primary
                )

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = if (showingAnswer) "Answer" else "Question",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            text = if (showingAnswer) currentCard.answer else currentCard.question,
                            style = MaterialTheme.typography.titleLarge
                        )

                        Button(onClick = { showingAnswer = !showingAnswer }) {
                            Text(if (showingAnswer) "Show Question" else "Show Answer")
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        enabled = index > 0,
                        onClick = {
                            selectedIndex = index - 1
                            showingAnswer = false
                        }
                    ) {
                        Text("Previous")
                    }

                    OutlinedButton(
                        enabled = index < cards.lastIndex,
                        onClick = {
                            selectedIndex = index + 1
                            showingAnswer = false
                        }
                    ) {
                        Text("Next")
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    questionInput = ""
                    answerInput = ""
                    dialog = "add"
                }) {
                    Text("Add")
                }

                if (currentCard != null) {
                    OutlinedButton(onClick = {
                        questionInput = currentCard.question
                        answerInput = currentCard.answer
                        dialog = "edit"
                    }) {
                        Text("Edit")
                    }

                    TextButton(onClick = { dialog = "delete" }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (dialog == "add" || dialog == "edit") {
        AlertDialog(
            onDismissRequest = { dialog = "" },
            title = {
                Text(if (dialog == "add") "Add flashcard" else "Edit flashcard")
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = questionInput,
                        onValueChange = { questionInput = it },
                        label = { Text("Question") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = { answerInput = it },
                        label = { Text("Answer") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = questionInput.isNotBlank() && answerInput.isNotBlank(),
                    onClick = {
                        val newCard = Flashcard(
                            question = questionInput.trim(),
                            answer = answerInput.trim()
                        )
                        val updated = cards.toMutableList()

                        if (dialog == "add") {
                            updated.add(newCard)
                            selectedIndex = updated.lastIndex
                        } else if (index in updated.indices) {
                            updated[index] = newCard
                        }

                        cards = updated
                        onSave(updated)
                        showingAnswer = false
                        dialog = ""
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { dialog = "" }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (dialog == "delete" && currentCard != null) {
        AlertDialog(
            onDismissRequest = { dialog = "" },
            title = { Text("Delete this flashcard?") },
            text = { Text(currentCard.question) },
            confirmButton = {
                TextButton(onClick = {
                    val updated = cards.toMutableList()
                    updated.removeAt(index)
                    selectedIndex = index.coerceAtMost(updated.lastIndex).coerceAtLeast(0)
                    cards = updated
                    onSave(updated)
                    showingAnswer = false
                    dialog = ""
                }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { dialog = "" }) {
                    Text("Cancel")
                }
            }
        )
    }
}