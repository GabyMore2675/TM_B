package com.example.campesa

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InformacionLegalScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Información legal",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = GreenDark
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LegalCard(
                icon = Icons.Default.Gavel,
                titulo = "Términos y condiciones",
                contenido = "Campesa conecta clientes con agricultores para facilitar la compra de productos agrícolas. El cliente acepta registrar datos reales para la gestión de pedidos, entregas, pagos, historial y soporte."
            )

            LegalCard(
                icon = Icons.Default.PrivacyTip,
                titulo = "Política de privacidad",
                contenido = "Los datos personales como nombre, correo, teléfono, documento y dirección se usan para autenticación, atención de pedidos, entregas, soporte y seguridad de la cuenta. La información se almacena en Firebase."
            )

            LegalCard(
                icon = Icons.Default.Security,
                titulo = "Seguridad de la cuenta",
                contenido = "El inicio de sesión se realiza mediante Firebase Authentication. Campesa no muestra contraseñas y cada usuario accede según su rol: cliente, agricultor o administrador."
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = GreenDark.copy(alpha = 0.08f)),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Text(
                    text = "Campesa S.A.C.\nAplicación académica de comercio agrícola.\nVersión 1.0.0",
                    modifier = Modifier.padding(16.dp),
                    color = GreenDark,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun LegalCard(
    icon: ImageVector,
    titulo: String,
    contenido: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GreenDark,
                modifier = Modifier.size(26.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = titulo,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = GreenDark
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = contenido,
                    fontSize = 13.sp,
                    color = Color.DarkGray,
                    lineHeight = 19.sp
                )
            }
        }
    }
}
