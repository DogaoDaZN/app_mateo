package com.example.clima

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.util.Calendar
import kotlin.math.roundToInt

// ---------- Cores (as mesmas do app Expo) ----------
private val Fundo = Color(0xFF0F172A)
private val Cartao = Color(0xFF1E293B)
private val Destaque = Color(0xFF38BDF8)
private val TextoMudo = Color(0xFF94A3B8)
private val TextoRodape = Color(0xFF64748B)
private val Vermelho = Color(0xFFF87171)

// ---------- Modelos ----------
data class Cidade(val nome: String, val lat: Double, val lon: Double)
data class Dia(val dia: String, val codigo: Int, val min: Int, val max: Int)
data class Clima(val temp: Int, val codigo: Int, val umidade: Int, val vento: Int, val dias: List<Dia>)

val cidades = listOf(
    Cidade("São Paulo", -23.55, -46.63),
    Cidade("Rio de Janeiro", -22.91, -43.17),
    Cidade("Brasília", -15.79, -47.88),
    Cidade("Lisboa", 38.72, -9.14),
    Cidade("Tóquio", 35.68, 139.69),
)

private val diasSemana = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")

fun descricaoClima(codigo: Int): Pair<String, String> = when {
    codigo == 0 -> "☀️" to "Céu limpo"
    codigo <= 2 -> "⛅" to "Parcialmente nublado"
    codigo == 3 -> "☁️" to "Nublado"
    codigo == 45 || codigo == 48 -> "🌫️" to "Neblina"
    codigo in 51..57 -> "🌦️" to "Garoa"
    codigo in 61..67 -> "🌧️" to "Chuva"
    codigo in 71..77 -> "❄️" to "Neve"
    codigo in 80..82 -> "🌧️" to "Pancadas de chuva"
    codigo >= 95 -> "⛈️" to "Tempestade"
    else -> "🌡️" to "Indefinido"
}

// ---------- Chamada à API Open-Meteo ----------
fun buscarClima(c: Cidade): Clima {
    val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${c.lat}&longitude=${c.lon}" +
            "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
            "&timezone=auto&forecast_days=5"

    val j = JSONObject(URL(url).readText())
    val atual = j.getJSONObject("current")
    val diario = j.getJSONObject("daily")
    val datas = diario.getJSONArray("time")
    val codigos = diario.getJSONArray("weather_code")
    val mins = diario.getJSONArray("temperature_2m_min")
    val maxs = diario.getJSONArray("temperature_2m_max")

    val dias = (0 until datas.length()).map { i ->
        val (ano, mes, dia) = datas.getString(i).split("-").map { it.toInt() }
        val cal = Calendar.getInstance().apply { set(ano, mes - 1, dia) }
        Dia(
            dia = diasSemana[cal.get(Calendar.DAY_OF_WEEK) - 1],
            codigo = codigos.getInt(i),
            min = mins.getDouble(i).roundToInt(),
            max = maxs.getDouble(i).roundToInt(),
        )
    }

    return Clima(
        temp = atual.getDouble("temperature_2m").roundToInt(),
        codigo = atual.getInt("weather_code"),
        umidade = atual.getDouble("relative_humidity_2m").roundToInt(),
        vento = atual.getDouble("wind_speed_10m").roundToInt(),
        dias = dias,
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ClimaApp() }
    }
}

// ---------- Interface ----------
@Composable
fun ClimaApp() {
    var cidade by remember { mutableStateOf(cidades[0]) }
    var clima by remember { mutableStateOf<Clima?>(null) }
    var erro by remember { mutableStateOf(false) }

    LaunchedEffect(cidade) {
        clima = null
        erro = false
        try {
            clima = withContext(Dispatchers.IO) { buscarClima(cidade) }
        } catch (e: Exception) {
            erro = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Fundo)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 40.dp)
    ) {
        Text("Clima Agora", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        Row(Modifier.horizontalScroll(rememberScrollState())) {
            cidades.forEach { c ->
                val selecionada = c.nome == cidade.nome
                Box(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .background(if (selecionada) Destaque else Cartao, RoundedCornerShape(20.dp))
                        .clickable { cidade = c }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        c.nome,
                        color = if (selecionada) Fundo else TextoMudo,
                        fontSize = 14.sp,
                        fontWeight = if (selecionada) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))

        if (erro) {
            Text(
                "Não foi possível carregar o clima.",
                color = Vermelho, fontSize = 16.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
            )
        }

        if (clima == null && !erro) {
            Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Destaque)
            }
        }

        clima?.let { c ->
            val (emoji, texto) = descricaoClima(c.codigo)

            Column(
                Modifier.fillMaxWidth().background(Cartao, RoundedCornerShape(24.dp)).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(cidade.nome, color = TextoMudo, fontSize = 16.sp)
                Text(emoji, fontSize = 72.sp)
                Text("${c.temp}°", color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Bold)
                Text(texto, color = Destaque, fontSize = 18.sp)
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("💧 ${c.umidade}%", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("Umidade", color = TextoMudo, fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("💨 ${c.vento} km/h", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("Vento", color = TextoMudo, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text("Próximos dias", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            Column(Modifier.fillMaxWidth().background(Cartao, RoundedCornerShape(24.dp)).padding(20.dp)) {
                c.dias.forEachIndexed { i, d ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(if (i == 0) "Hoje" else d.dia, color = Color.White, fontSize = 16.sp, modifier = Modifier.width(60.dp))
                        Text(descricaoClima(d.codigo).first, fontSize = 24.sp)
                        Text(
                            "${d.min}° / ${d.max}°",
                            color = TextoMudo, fontSize = 16.sp, textAlign = TextAlign.End,
                            modifier = Modifier.width(90.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        Text(
            "Dados: Open-Meteo.com",
            color = TextoRodape, fontSize = 12.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
}