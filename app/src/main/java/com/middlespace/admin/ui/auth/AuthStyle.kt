package com.middlespace.admin.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Shared light cafe palette from the User native_migration app.
internal val AuthBgGray = Color(0xFFF7F0E6)
internal val AuthTextPrimary = Color(0xFF2B211C)
internal val AuthTextSecondary = Color(0xFF6E5B50)
internal val AuthTextMuted = Color(0xFF806E63)
internal val AuthInputBorder = Color(0xFFE1D4C5)
internal val AuthIndigo = Color(0xFF8C5A3C)
internal val AuthDanger = Color(0xFFE88361)
internal val AuthSuccess = Color(0xFF397C68)
internal val AuthSuccessSoft = Color(0xFFDDEBE5)
internal val AuthWarning = Color(0xFF8C5A3C)
internal val AuthWarningSoft = Color(0xFFF2D7B6)

@Composable
internal fun AuthScaffold(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthBgGray)
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
internal fun AuthCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            // 480dp accommodates the multi-field signup form; smaller cards
            // (login etc.) still look fine because widthIn is a max, not fixed.
            .widthIn(max = 480.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDFC)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            content = content,
        )
    }
}

@Composable
internal fun AuthLabeledField(
    label: String,
    errorText: String? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = AuthTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        content()
        if (errorText != null) {
            Spacer(Modifier.height(4.dp))
            Text(errorText, color = AuthDanger, fontSize = 12.sp)
        }
    }
}

@Composable
internal fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AuthIndigo,
    unfocusedBorderColor = AuthInputBorder,
    errorBorderColor = AuthDanger,
    focusedTextColor = AuthTextPrimary,
    unfocusedTextColor = AuthTextPrimary,
    cursorColor = AuthIndigo,
    errorCursorColor = AuthDanger,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    errorContainerColor = Color.White,
    disabledContainerColor = Color.White,
)

@Composable
internal fun AuthPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AuthIndigo,
            contentColor = Color.White,
            disabledContainerColor = AuthIndigo.copy(alpha = 0.5f),
            disabledContentColor = Color.White.copy(alpha = 0.8f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.White,
                strokeWidth = 2.dp,
            )
        } else {
            Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}
