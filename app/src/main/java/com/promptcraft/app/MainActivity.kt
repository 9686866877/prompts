package com.promptcraft.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

private val Ink = Color(0xFF25211F)
private val Cream = Color(0xFFF7F4EF)
private val Accent = Color(0xFF6C4CF1)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PromptCraftTheme { PromptCraftApp() } }
    }
}

@Composable
private fun PromptCraftTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(primary = Accent, background = Cream, surface = Color.White, onBackground = Ink),
        content = content
    )
}

@Composable
fun PromptCraftApp(vm: PromptViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    Scaffold(containerColor = Cream) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp).verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(28.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Accent, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(10.dp))
                Text("PROMPTCRAFT", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            }
            Text("Режиссёр промптов для Midjourney", color = Color(0xFF716B68))
            Spacer(Modifier.height(34.dp))

            when (val screen = state.screen) {
                ScreenState.Idea -> IdeaScreen(state, vm)
                is ScreenState.Questions -> QuestionScreen(state, screen, vm)
                is ScreenState.Result -> ResultScreen(screen.value, vm)
            }

            state.error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            if (state.loading) {
                Spacer(Modifier.height(20.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text("Собираю выразительный промпт…", color = Color.Gray)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun IdeaScreen(state: PromptUiState, vm: PromptViewModel) {
    Text("Опишите кадр", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
    Text("Можно просто: «девушка идёт по Петербургу на закате»", color = Color(0xFF716B68))
    Spacer(Modifier.height(18.dp))
    OutlinedTextField(
        value = state.idea,
        onValueChange = vm::setIdea,
        modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
        placeholder = { Text("Что должно быть изображено?") },
        shape = RoundedCornerShape(18.dp)
    )
    Spacer(Modifier.height(16.dp))
    Button(onClick = vm::start, enabled = !state.loading, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp)) {
        Text("Продолжить")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionScreen(state: PromptUiState, screen: ScreenState.Questions, vm: PromptViewModel) {
    val question = screen.items[screen.index]
    Text("Уточнение ${screen.index + 1} из ${screen.items.size}", color = Accent, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    Text(question.text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(18.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        question.options.forEach { option ->
            SuggestionChip(onClick = { vm.answer(option) }, label = { Text(option) })
        }
    }
    Spacer(Modifier.height(18.dp))
    OutlinedTextField(
        value = state.answer,
        onValueChange = vm::setAnswer,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Свой вариант") },
        shape = RoundedCornerShape(16.dp)
    )
    Spacer(Modifier.height(12.dp))
    Button(onClick = { vm.answer() }, enabled = state.answer.isNotBlank() && !state.loading, modifier = Modifier.fillMaxWidth()) {
        Text(if (screen.index == screen.items.lastIndex) "Создать промпт" else "Далее")
    }
}

@Composable
private fun ResultScreen(result: PromptResult, vm: PromptViewModel) {
    val context = LocalContext.current
    Text("Промпт готов", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(16.dp))
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(20.dp)) {
            Text(result.prompt, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(18.dp))
            HorizontalDivider()
            Spacer(Modifier.height(14.dp))
            Text(result.summary, color = Color(0xFF716B68))
        }
    }
    Spacer(Modifier.height(14.dp))
    Button(
        onClick = { copyPrompt(context, result.prompt) },
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Icon(Icons.Rounded.ContentCopy, null)
        Spacer(Modifier.width(8.dp))
        Text("Скопировать промпт")
    }
    TextButton(onClick = vm::reset, modifier = Modifier.fillMaxWidth()) { Text("Создать новый") }
}

private fun copyPrompt(context: Context, prompt: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Midjourney prompt", prompt))
    Toast.makeText(context, "Промпт скопирован", Toast.LENGTH_SHORT).show()
}
