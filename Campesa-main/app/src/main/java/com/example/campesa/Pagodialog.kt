package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PagoDialog(
    total: Double,
    onConfirmar: (tipoPago: String) -> Unit,
    onDismiss: () -> Unit
) {
    var tipoPago by remember { mutableStateOf("efectivo") }
    var confirmando by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            if (!confirmando) onDismiss()
        },
        title = {
            Text(
                text = "Confirmar pedido",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = GreenDark.copy(alpha = 0.08f)),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Total a pagar",
                            fontSize = 13.sp,
                            color = Color.Gray
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "S/ ${"%.2f".format(total)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = GreenDark
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Elige el método de pago",
                    fontSize = 14.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(10.dp))

                OpcionPago(
                    emoji = "💵",
                    titulo = "Efectivo al recibir",
                    subtitulo = "Pagas cuando llegue tu pedido",
                    seleccionado = tipoPago == "efectivo",
                    onClick = {
                        if (!confirmando) tipoPago = "efectivo"
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                OpcionPago(
                    emoji = "💳",
                    titulo = "Pago en línea",
                    subtitulo = "Yape, Plin o tarjeta",
                    seleccionado = tipoPago == "online",
                    onClick = {
                        if (!confirmando) tipoPago = "online"
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (tipoPago == "efectivo") {
                        "El pedido se registrará con pago pendiente hasta la entrega."
                    } else {
                        "El pedido se registrará como pagado en línea."
                    },
                    fontSize = 12.sp,
                    color = Color.Gray,
                    lineHeight = 17.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    confirmando = true
                    onConfirmar(tipoPago)
                },
                enabled = !confirmando,
                colors = ButtonDefaults.buttonColors(containerColor = GreenDark),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (confirmando) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Confirmar pedido",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !confirmando
            ) {
                Text("Cancelar", color = Color.Gray)
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun OpcionPago(
    emoji: String,
    titulo: String,
    subtitulo: String,
    seleccionado: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (seleccionado) GreenDark else Color(0xFFE0E0E0)
    val backgroundColor = if (seleccionado) GreenDark.copy(alpha = 0.06f) else Color.White

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .border(
                width = 2.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(if (seleccionado) GreenDark.copy(alpha = 0.12f) else Color(0xFFF5F5F5)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emoji,
                fontSize = 26.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color.Black
            )

            Text(
                text = subtitulo,
                color = Color.Gray,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }

        if (seleccionado) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(GreenDark),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        } else {
            RadioButton(
                selected = false,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = GreenDark)
            )
        }
    }
}