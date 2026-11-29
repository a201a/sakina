package com.sakina.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakina.app.core.ar
import com.sakina.app.data.Cfg
import com.sakina.app.data.StaticData
import com.sakina.app.data.Zikr
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

@Composable
fun AdhkarScreen() {
    val sk = LocalSk.current
    Cfg.rev.intValue
    var tab by rememberSaveable { mutableStateOf("m") }
    val today = LocalDate.now().toString()

    Page(title = "الأذكار", sub = "اضغط على البطاقة لتعدّ") {
        Seg(listOf("m" to "الصباح", "e" to "المساء", "s" to "النوم", "o" to "تسابيح"), tab) { tab = it }
        if (tab == "o") {
            TasbihList(today)
        } else {
            val list: List<Zikr> = when (tab) {
                "m" -> StaticData.morning
                "e" -> StaticData.evening
                else -> StaticData.sleep
            }
            val done = list.indices.count { Cfg.int("az_${today}_${tab}_$it", 0) >= list[it].count }
            Tx("أُنجز " + ar(done) + " من " + ar(list.size), size = 13.sp, color = sk.mu)
            list.forEachIndexed { i, z ->
                val key = "az_${today}_${tab}_$i"
                val c = Cfg.int(key, 0)
                val finished = c >= z.count
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (finished) sk.sageLight else sk.card)
                        .clickable { if (!finished) Cfg.put(key, c + 1) }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Tx(z.text, size = 18.sp, lineHeight = 30.sp)
                    if (z.src.isNotBlank()) Tx(z.src, size = 12.sp, color = sk.mu)
                    LinearProgressIndicator(
                        progress = { (c.toFloat() / z.count).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = sk.sage,
                        trackColor = sk.ch
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Tx(
                            if (finished) "اكتمل ✓" else ar(c) + " / " + ar(z.count),
                            size = 15.sp, weight = FontWeight.Medium, modifier = Modifier.weight(1f)
                        )
                        if (c > 0) {
                            TextButton(onClick = { Cfg.put(key, 0) }) { Tx("إعادة", size = 13.sp, color = sk.mu) }
                        }
                    }
                }
            }
        }
    }
}

private class Tas(val n: String, val g: Int)

private fun loadTas(): List<Tas> {
    val raw = Cfg.str("dk", "")
    if (raw.isBlank()) {
        return listOf(Tas("سبحان الله وبحمده", 33), Tas("أستغفر الله", 100), Tas("اللهم صلِّ وسلِّم على نبينا محمد", 10))
    }
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { val o = arr.getJSONObject(it); Tas(o.getString("n"), o.getInt("g")) }
    } catch (e: Exception) {
        emptyList()
    }
}

private fun saveTas(list: List<Tas>) {
    val arr = JSONArray()
    for (t in list) arr.put(JSONObject().put("n", t.n).put("g", t.g))
    Cfg.put("dk", arr.toString())
}

@Composable
private fun TasbihList(today: String) {
    val sk = LocalSk.current
    val list = loadTas()
    var adding by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("33") }

    list.forEachIndexed { i, t ->
        val key = "dkc_${today}_$i"
        val c = Cfg.int(key, 0)
        val reached = t.g > 0 && c >= t.g
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(if (reached) sk.sageLight else sk.card)
                .clickable { Cfg.put(key, c + 1) }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Tx(t.n, size = 18.sp, lineHeight = 28.sp)
            Tx(ar(c) + (if (t.g > 0) " / " + ar(t.g) else ""), size = 28.sp, weight = FontWeight.Light, modifier = Modifier.fillMaxWidth(), align = TextAlign.Center)
            Row(Modifier.fillMaxWidth()) {
                TextButton(onClick = { Cfg.put(key, 0) }) { Tx("إعادة", size = 13.sp, color = sk.mu) }
                TextButton(onClick = {
                    saveTas(list.filterIndexed { idx, _ -> idx != i })
                    Cfg.put(key, 0)
                }) { Tx("حذف", size = 13.sp, color = sk.mu) }
            }
        }
    }
    Btn("＋ إضافة ذكر") { adding = true }

    if (adding) {
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Tx("ذكر جديد", size = 18.sp, weight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text14("الذكر") }, singleLine = true)
                    OutlinedTextField(
                        value = goal,
                        onValueChange = { goal = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text14("العدد المستهدف") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        saveTas(list + Tas(name.trim(), goal.toIntOrNull() ?: 0))
                        name = ""
                        goal = "33"
                        adding = false
                    }
                }) { Tx("حفظ", size = 15.sp) }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Tx("إلغاء", size = 15.sp) } }
        )
    }
}

@Composable
private fun Text14(s: String) {
    androidx.compose.material3.Text(s, fontSize = 14.sp)
}
