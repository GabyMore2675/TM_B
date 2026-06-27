package com.example.campesa

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WelcomeScreen(
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit
) {
    val isPreview = LocalInspectionMode.current

    val registerInteraction = remember { MutableInteractionSource() }
    val loginInteraction = remember { MutableInteractionSource() }

    val registerPressed by registerInteraction.collectIsPressedAsState()
    val loginPressed by loginInteraction.collectIsPressedAsState()

    val registerColor = if (registerPressed) {
        Color(0xFF8B5A10)
    } else {
        GoldenBtn
    }

    val loginBorderColor = if (loginPressed) {
        Color(0xFFF5C842)
    } else {
        Color.White
    }

    val loginTextColor = if (loginPressed) {
        Color(0xFFF5C842)
    } else {
        Color.White
    }

    val registerScale = if (registerPressed) 0.96f else 1f
    val loginScale = if (loginPressed) 0.96f else 1f

    Box(modifier = Modifier.fillMaxSize()) {

        if (!isPreview) {
            Image(
                painter = painterResource(id = R.drawable.bg_campo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(GreenDark)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.15f),
                            Color.Black.copy(alpha = 0.55f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp)
                .padding(top = 80.dp, bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(150.dp)
                        .border(
                            width = 3.dp,
                            color = GreenCircle,
                            shape = CircleShape
                        )
                        .padding(6.dp)
                ) {
                    if (!isPreview) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_campesa_logo),
                            contentDescription = "Logo Campesa",
                            modifier = Modifier
                                .size(135.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(135.dp)
                                .clip(CircleShape)
                                .background(GreenCircle),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🌱",
                                fontSize = 54.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Campesa",
                    color = Color.White,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Del campo a tu mesa",
                    color = WhiteAlpha,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Button(
                    onClick = onRegisterClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .scale(registerScale),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = registerColor
                    ),
                    interactionSource = registerInteraction
                ) {
                    Text(
                        text = "Registrarse",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onLoginClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .scale(loginScale),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = 2.dp,
                        color = loginBorderColor
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = loginTextColor
                    ),
                    interactionSource = loginInteraction
                ) {
                    Text(
                        text = "Iniciar sesión",
                        color = loginTextColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WelcomeScreenPreview() {
    WelcomeScreen(
        onLoginClick = {},
        onRegisterClick = {}
    )
}