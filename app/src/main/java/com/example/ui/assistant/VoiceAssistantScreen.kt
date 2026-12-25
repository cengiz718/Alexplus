package com.example.ui.assistant

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.AiUiState
import com.example.ui.components.Glass3DCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxuryTopBar
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.components.SafetyArchitectureBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalSapphire
import com.example.ui.theme.PlatinumBright
import com.example.ui.theme.PlatinumMuted
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusReady
import com.example.voice.ParsedVoiceCommand
import com.example.voice.TurkishVoiceAssistant
import com.example.voice.VoiceCommandAction
import com.example.voice.VoiceUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceAssistantScreen(
    voiceState: VoiceUiState,
    voiceAssistant: TurkishVoiceAssistant,
    voiceFeedbackEnabled: Boolean,
    aiState: AiUiState<String>,
    onAskAi: (String) -> Unit,
    onClearAi: () -> Unit,
    onBack: () -> Unit,
    onExecuteCommand: (ParsedVoiceCommand) -> Unit
) {
    val context = LocalContext.current
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var manualCommand by remember { mutableStateOf("") }

    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) voiceAssistant.startListening()
    }

    DisposableEffect(Unit) {
        onDispose { voiceAssistant.stopListening() }
    }

    val quickCommands = remember {
        listOf(
            "Müşteri ara",
            "Yeni müşteri ekle",
            "Bugünkü kayıtları göster",
            "Son raporu aç",
            "Kamera merkezini aç",
            "Seans geçmişini göster",
            "Analiz ekranını aç",
            "Kıl yoğunluğu analizini aç"
        )
    }

    ObsidianBackdrop {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            LuxuryTopBar(
                title = "Türkçe Sesli Asistan",
                subtitle = "Onaylı komut sistemi • Lazer kontrolü yoktur",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SafetyArchitectureBanner()

                // Microphone Orb
                Glass3DCard(goldAccent = true, cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StatusPill(
                            text = when {
                                voiceState.isListening -> "DİNLENİYOR..."
                                voiceState.isTtsReady -> "TTS HAZIR (TR-TR)"
                                else -> "METİN & KOMUT HAZIR"
                            },
                            color = if (voiceState.isListening) StatusReady else ChampagneGoldBright
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(
                                    if (voiceState.isListening) StatusReady.copy(alpha = 0.25f)
                                    else ChampagneGold.copy(alpha = 0.16f)
                                )
                                .border(
                                    width = 2.dp,
                                    color = if (voiceState.isListening) StatusReady else ChampagneGoldBright,
                                    shape = CircleShape
                                )
                                .clickable {
                                    if (voiceState.isListening) {
                                        voiceAssistant.stopListening()
                                    } else if (hasAudioPermission) {
                                        voiceAssistant.startListening()
                                    } else {
                                        audioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                                .testTag("voice_mic_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (voiceState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = "Mikrofon",
                                tint = if (voiceState.isListening) StatusReady else ChampagneGoldBright,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = voiceState.statusTextTr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PlatinumBright
                        )
                        if (voiceState.partialTranscript.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "\"${voiceState.partialTranscript}\"",
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneGoldBright
                            )
                        }
                        if (voiceState.lastError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = voiceState.lastError,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusError
                            )
                        }
                    }
                }

                // Confirmation Gate Card
                voiceState.pendingCommand?.let { pending ->
                    val blocked = pending.action == VoiceCommandAction.BLOCKED_LASER_SAFETY
                    Glass3DCard(
                        goldAccent = !blocked,
                        cornerRadius = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatusPill(
                            text = if (blocked) "GÜVENLİK ENGELİ" else "ONAY GEREKLİ",
                            color = if (blocked) StatusError else OpticalSapphire
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Algılanan: \"${pending.rawTranscript}\"", style = MaterialTheme.typography.bodySmall, color = PlatinumMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(pending.confirmationMessageTr, style = MaterialTheme.typography.bodyMedium, color = PlatinumBright)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { voiceAssistant.clearPendingCommand() },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("İptal", color = PlatinumBright)
                            }
                            if (!blocked && pending.action != VoiceCommandAction.UNKNOWN) {
                                GoldPrimaryButton(
                                    text = "Onayla",
                                    modifier = Modifier.weight(1f),
                                    testTag = "voice_confirm_button",
                                    onClick = {
                                        voiceAssistant.clearPendingCommand()
                                        onExecuteCommand(pending)
                                    }
                                )
                            }
                        }
                    }
                }

                // Manual Turkish Command Entry (great offline / fallback option)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualCommand,
                        onValueChange = { manualCommand = it },
                        singleLine = true,
                        label = { Text("Türkçe komut yazın") },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = GlassBorderSubtle,
                            focusedTextColor = PlatinumBright,
                            unfocusedTextColor = PlatinumBright
                        )
                    )
                    IconButton(
                        onClick = {
                            if (manualCommand.isNotBlank()) {
                                voiceAssistant.processTranscript(manualCommand, voiceFeedbackEnabled)
                                manualCommand = ""
                            }
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ChampagneGoldBright)
                    ) {
                        Icon(Icons.Rounded.Send, "Gönder", tint = ObsidianBlack)
                    }
                }

                // Gemini 4 Hydrogen Smart Turkish Q&A Button
                val aiLoading = aiState is AiUiState.Loading
                val activePrompt = manualCommand.ifBlank { voiceState.partialTranscript }
                OutlinedButton(
                    enabled = activePrompt.isNotBlank() && !aiLoading,
                    onClick = {
                        onAskAi(activePrompt)
                        manualCommand = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("voice_ask_gemini_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = ChampagneGoldBright, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gemini 4 Hydrogen'a Sor (Lazer Kontrolsüz)", color = ChampagneGoldBright)
                }

                when (aiState) {
                    is AiUiState.Loading -> {
                        Glass3DCard(goldAccent = true, cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = ChampagneGoldBright, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                                Text("Gemini 4 Hydrogen yanıtlıyor...", style = MaterialTheme.typography.bodyMedium, color = PlatinumBright)
                            }
                        }
                    }
                    is AiUiState.Streaming -> {
                        Glass3DCard(goldAccent = true, cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            StatusPill(text = "YAZILIYOR...", color = OpticalSapphire)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(aiState.text, style = MaterialTheme.typography.bodyMedium, color = PlatinumBright)
                        }
                    }
                    is AiUiState.Success -> {
                        Glass3DCard(goldAccent = true, cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(text = "GEMINI 4 HYDROGEN", color = StatusReady)
                                Text(
                                    text = "Temizle",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PlatinumMuted,
                                    modifier = Modifier.clickable { onClearAi() }.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(aiState.data, style = MaterialTheme.typography.bodyMedium, color = PlatinumBright)
                        }
                    }
                    is AiUiState.Error -> {
                        Glass3DCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            StatusPill(text = "BİLGİ / HATA", color = StatusError)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = StatusError)
                        }
                    }
                    else -> Unit
                }

                SectionHeader(title = "Örnek Türkçe Komutlar")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    quickCommands.forEach { cmd ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GlassSurfaceElevated,
                            border = BorderStroke(1.dp, GlassBorderGold),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { voiceAssistant.processTranscript(cmd, voiceFeedbackEnabled) }
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(cmd, style = MaterialTheme.typography.labelLarge, color = PlatinumBright)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
