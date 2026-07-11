package com.example.mqttserver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hivemq.client.mqtt.MqttClient
import com.hivemq.client.mqtt.MqttGlobalPublishFilter
import com.hivemq.client.mqtt.mqtt5.Mqtt5AsyncClient
import kotlin.text.Charsets.UTF_8
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.mqttserver.theme.MqttserverTheme

class ActividadPrincipal : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MqttserverTheme {
                PantallaMqtt()
            }
        }
    }
}

@Composable
fun PantallaMqtt() {

    var conexion by remember { mutableStateOf("Desconectado") }
    var publicacion by remember { mutableStateOf("") }
    var recibido by remember { mutableStateOf("") }
    var cliente by remember { mutableStateOf<Mqtt5AsyncClient?>(null) }

    val servidor = "12f137f01f5649b1bb114f236ae4d247.s1.eu.hivemq.cloud"
    val puerto = 8883
    val usuario = "hivemq.webclient.1783730131954"
    val contrasena = "muphpuXYKSKfk52yEfH!eshr5hMPhxyt"

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val clienteMqtt = MqttClient.builder()
                .useMqttVersion5()
                .serverHost(servidor)
                .serverPort(puerto)
                .sslWithDefaultConfig()
                .buildAsync()

            clienteMqtt.connectWith()
                .simpleAuth()
                .username(usuario)
                .password(UTF_8.encode(contrasena))
                .applySimpleAuth()
                .send()
                .whenComplete { confirmacion, error ->
                    if (error == null) {
                        conexion = "Conectado: ${confirmacion.reasonCode}"
                        cliente = clienteMqtt

                        clienteMqtt.subscribeWith()
                            .topicFilter("valor-analogico")
                            .send()

                        clienteMqtt.publishes(MqttGlobalPublishFilter.ALL) { mensaje ->
                            val topico = mensaje.topic.toString()
                            val valor = String(mensaje.payloadAsBytes, Charsets.UTF_8)
                            recibido = "$topico = $valor"
                        }
                    } else {
                        conexion = "Error: ${error.message}"
                    }
                }
        }
    }

    Box(modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFFF5F7FA))
        .statusBarsPadding()) {

        Column(modifier = Modifier
            .fillMaxSize()
            .padding(30.dp)) {

            Text("Conexión: $conexion",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (conexion.startsWith("Conectado")) Color(0xFF2E7D32) else Color(0xFFC62828))

            Spacer(Modifier.height(20.dp))

            Button(onClick = {
                cliente?.publishWith()
                    ?.topic("control-led")
                    ?.payload(UTF_8.encode("1"))
                    ?.send()
                publicacion = "Publicado en control-led (encender)"
            },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C))) {
                Text("Encender LED", color = Color.White)
            }

            Spacer(Modifier.height(10.dp))

            Button(onClick = {
                cliente?.publishWith()
                    ?.topic("control-led")
                    ?.payload(UTF_8.encode("0"))
                    ?.send()
                publicacion = "Publicado en control-led (apagar)"
            },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))) {
                Text("Apagar LED", color = Color.White)
            }

            Spacer(Modifier.height(20.dp))

            Button(onClick = {
                publicacion = "Último valor recibido: $recibido"
            },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))) {
                Text("Mostrar valor recibido", color = Color.White)
            }

            Spacer(Modifier.height(20.dp))
            Text("Publicación: $publicacion", fontSize = 14.sp, color = Color(0xFF424242))
            Spacer(Modifier.height(20.dp))
            Text("Recibido: $recibido", fontSize = 14.sp, color = Color(0xFF424242))
        }
    }
}
