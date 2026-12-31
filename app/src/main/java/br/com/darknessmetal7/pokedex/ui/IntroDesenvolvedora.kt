package br.com.darknessmetal7.pokedex.ui

import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.darknessmetal7.pokedex.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Introdução desenvolvedora Team Darkness Metal (2026-12-30),
 * mesma sequência aprovada do Aquela Galera Mobile:
 * 1) "Team Darkness Metal Apresenta" (2,2s) com o início do
 *    riff aprovado, apagando no fim;
 * 2) logo completa (4,5s, sem cortar) com fade/zoom/brilho e
 *    o riff aprovado em loop, apagando junto no fim.
 * Não é pulável: toque e botão voltar são consumidos nas duas
 * etapas. Fundo escuro opaco (#0A0516) o tempo todo — só o
 * texto/logo apaga e acende, nunca aparece fundo branco nem o
 * app por baixo durante o fade. Depois entra o app, que já
 * carrega por baixo enquanto a intro toca.
 */
private val FundoIntro = Color(0xFF0A0516)

@Composable
fun ComIntroDesenvolvedora(conteudo: @Composable () -> Unit) {
    // rememberSaveable: girar a tela ou restaurar o processo não
    // repete a intro; abertura nova (app fechado) mostra de novo.
    var concluida by rememberSaveable { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize()) {
        conteudo()
        if (!concluida) {
            IntroTeamDarknessMetal(aoTerminar = { concluida = true })
        }
    }
}

@Composable
private fun IntroTeamDarknessMetal(aoTerminar: () -> Unit) {
    val contexto = LocalContext.current
    // 1 = "Apresenta", 2 = logo completa
    var etapa by remember { mutableIntStateOf(1) }
    val alfa = remember { Animatable(0f) }
    val escala = remember { Animatable(0.97f) }
    val brilho = remember { Animatable(0.12f) }

    // Voltar durante a intro não pula nem fecha o app.
    BackHandler(enabled = true) { }

    LaunchedEffect(Unit) {
        // ---- Etapa 1: "Team Darkness Metal Apresenta" ----
        var som: MediaPlayer? = null
        try {
            som = MediaPlayer.create(contexto, R.raw.logo_team_riff)
            som?.setVolume(0.85f, 0.85f)
            som?.start()
        } catch (t: Throwable) {
            som = null
        }
        try {
            launch { escala.animateTo(1f, tween(600)) }
            alfa.animateTo(1f, tween(600))
            delay(950) // 1.550ms desde o início da etapa
            val apagarSom = launch {
                for (passo in 1..6) {
                    delay(100)
                    val v = 0.85f * (1f - passo / 6f)
                    try { som?.setVolume(v, v) } catch (t: Throwable) { }
                }
            }
            alfa.animateTo(0f, tween(650))
            apagarSom.join()
        } finally {
            try { som?.stop() } catch (t: Throwable) { }
            try { som?.release() } catch (t: Throwable) { }
        }

        // ---- Etapa 2: logo completa com riff em loop ----
        etapa = 2
        alfa.snapTo(0f)
        escala.snapTo(0.958f)
        var riff: MediaPlayer? = null
        try {
            riff = MediaPlayer.create(contexto, R.raw.logo_team_riff)
            riff?.isLooping = true
            riff?.setVolume(1f, 1f)
            riff?.start()
        } catch (t: Throwable) {
            riff = null
        }
        try {
            // Brilho roxo pulsando atrás da logo enquanto ela fica.
            val pulsar = launch {
                while (isActive) {
                    brilho.animateTo(0.30f, tween(900))
                    brilho.animateTo(0.12f, tween(900))
                }
            }
            launch { escala.animateTo(1f, tween(800)) }
            alfa.animateTo(1f, tween(800))
            delay(2600) // 3.400ms desde o início da etapa
            val apagarRiff = launch {
                for (passo in 1..10) {
                    delay(105)
                    val v = 1f - passo / 10f
                    try { riff?.setVolume(v, v) } catch (t: Throwable) { }
                }
            }
            launch { escala.animateTo(0.985f, tween(1100)) }
            alfa.animateTo(0f, tween(1100))
            apagarRiff.join()
            pulsar.cancel()
        } finally {
            try { riff?.stop() } catch (t: Throwable) { }
            try { riff?.release() } catch (t: Throwable) { }
        }
        aoTerminar()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FundoIntro)
            // Toque consumido: nada atravessa pra o app e gesto
            // fantasma não fica guardado pra depois da intro.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (etapa == 2) {
            // Brilho atrás da logo (só na etapa da logo).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(alfa.value)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF7C3AED).copy(alpha = brilho.value),
                                Color.Transparent
                            )
                        )
                    )
            )
            Image(
                painter = painterResource(R.drawable.logo_team_darkness_metal),
                contentDescription = "Team Darkness Metal",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(alfa.value)
                    .graphicsLayer(
                        scaleX = escala.value,
                        scaleY = escala.value
                    )
            )
        } else {
            Text(
                text = "Team Darkness Metal Apresenta",
                color = Color(0xFFE6D6FF),
                fontSize = 36.sp,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 48.dp, vertical = 24.dp)
                    .alpha(alfa.value)
                    .graphicsLayer(
                        scaleX = escala.value,
                        scaleY = escala.value
                    )
                    .semantics {
                        contentDescription = "Team Darkness Metal Apresenta"
                    }
            )
        }
    }
}
