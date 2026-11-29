package com.sakina.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val HEADER_TEXT = Color(0xFFF7F2EA)
val HEADER_SUB = Color(0xFFF8E4D4)

@Composable
fun Tx(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 14.sp,
    color: Color = LocalSk.current.ink,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size,
        fontWeight = weight,
        textAlign = align,
        lineHeight = lineHeight
    )
}

@Composable
fun SkCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val sk = LocalSk.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(sk.card)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (title != null) Tx(title, size = 16.sp, weight = FontWeight.Bold)
        content()
    }
}

@Composable
fun Header(title: String, sub: String = "", onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit = {}) {
    val sk = LocalSk.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .background(Brush.linearGradient(listOf(sk.n1, sk.n2, sk.n3)))
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp)
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = HEADER_TEXT)
            }
        } else {
            Spacer(Modifier.size(8.dp))
        }
        Tx(title, size = 28.sp, color = HEADER_TEXT, weight = FontWeight.Bold)
        if (sub.isNotBlank()) Tx(sub, size = 13.sp, color = HEADER_SUB)
        content()
    }
}

@Composable
fun Page(
    title: String,
    sub: String = "",
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sk = LocalSk.current
    Column(
        Modifier
            .fillMaxSize()
            .background(sk.bg)
            .verticalScroll(rememberScrollState())
    ) {
        Header(title, sub, onBack)
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            content()
            Spacer(Modifier.size(16.dp))
        }
    }
}

@Composable
fun SwitchRow(title: String, sub: String = "", checked: Boolean, onChange: (Boolean) -> Unit) {
    val sk = LocalSk.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Tx(title, size = 15.sp, weight = FontWeight.Medium)
            if (sub.isNotBlank()) Tx(sub, size = 12.sp, color = sk.mu, lineHeight = 18.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = sk.sage,
                checkedThumbColor = Color.White
            )
        )
    }
}

@Composable
fun NavRow(title: String, sub: String = "", onClick: () -> Unit) {
    val sk = LocalSk.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Tx(title, size = 15.sp, weight = FontWeight.Medium)
            if (sub.isNotBlank()) Tx(sub, size = 12.sp, color = sk.mu, lineHeight = 18.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = sk.mu)
    }
}

@Composable
fun Seg(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val sk = LocalSk.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(99.dp))
            .background(sk.ch)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for ((value, label) in options) {
            val on = value == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (on) sk.n2 else Color.Transparent)
                    .clickable { onSelect(value) },
                contentAlignment = Alignment.Center
            ) {
                Tx(
                    label, size = 13.sp,
                    color = if (on) HEADER_TEXT else sk.ink,
                    weight = if (on) FontWeight.Medium else FontWeight.Normal,
                    align = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun Btn(text: String, filled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val sk = LocalSk.current
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(if (filled) sk.n2 else Color.Transparent)
            .then(if (filled) Modifier else Modifier.border(BorderStroke(1.dp, sk.n3), RoundedCornerShape(99.dp)))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Tx(
            text, size = 15.sp,
            color = if (filled) HEADER_TEXT else sk.ink,
            weight = FontWeight.Medium, align = TextAlign.Center
        )
    }
}

@Composable
fun Stepper(value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val sk = LocalSk.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        StepBtn("+", onPlus)
        Tx(value, size = 15.sp, weight = FontWeight.Medium, modifier = Modifier.widthIn(min = 54.dp), align = TextAlign.Center)
        StepBtn("−", onMinus)
    }
}

@Composable
private fun StepBtn(label: String, onClick: () -> Unit) {
    val sk = LocalSk.current
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(sk.ch)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Tx(label, size = 20.sp, weight = FontWeight.Medium) }
}

@Composable
fun Chip(text: String, good: Boolean) {
    val sk = LocalSk.current
    Box(
        Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(if (good) sk.sageLight else sk.accentLight)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) { Tx(text, size = 12.sp, weight = FontWeight.Medium) }
}
