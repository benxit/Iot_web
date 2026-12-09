/*
  Control de acceso RFID - NodeMCU V3 (ESP8266)
  Lector RC522, aro LED de 12, servo (barrera) y buzzer opcional.
  Se comunica con la API en AWS por WiFi.

  Conexiones:
    RC522  : SDA->D8  SCK->D5  MOSI->D7  MISO->D6  RST->D3  3.3V->3V  GND->G
    Aro LED: DIN->D2  5V->VU   GND->G
    Servo  : senal->D1  rojo->VU  cafe->G
    Buzzer : S->D0  - ->G   (opcional)

  Librerias: MFRC522, Adafruit NeoPixel, ArduinoJson (v7)
  Placa: NodeMCU 1.0 (ESP-12E Module)
*/

#include <ESP8266WiFi.h>
#include <ESP8266HTTPClient.h>
#include <WiFiClient.h>
#include <SPI.h>
#include <MFRC522.h>
#include <Adafruit_NeoPixel.h>
#include <Servo.h>
#include <ArduinoJson.h>

// ---------- Configuracion ----------
const char* WIFI_SSID  = "NOMBRE_DE_TU_WIFI";
const char* WIFI_CLAVE = "CLAVE_DE_TU_WIFI";
const char* API_URL    = "http://52.54.38.176";       // IP publica de la EC2, sin "/" al final
const char* DEVICE_KEY = "nodemcu-clave-secreta-2026"; // igual a DEVICE_KEY de api/config.php

// ---------- Pines ----------
// Numeros GPIO: funcionan con "NodeMCU 1.0" y con "Generic ESP8266 Module"
#define RFID_SS     15   // D8
#define RFID_RST    0    // D3
#define PIN_ANILLO  4    // D2
#define PIN_SERVO   5    // D1
#define PIN_BUZZER  16   // D0

#define USAR_BUZZER   true
#define NUM_LEDS      12
#define BRILLO        25   // bajo para no exigir mucha corriente al USB

// ---------- Barrera ----------
#define ANG_CERRADA      0
#define ANG_ABIERTA      90
#define TIEMPO_ABIERTA   10000UL   // la barrera baja sola a los 10 s
#define TIEMPO_ROJO      4000UL
#define CADA_COMANDO     1000UL    // consulta de ordenes a la API

MFRC522 rfid(RFID_SS, RFID_RST);
Adafruit_NeoPixel anillo(NUM_LEDS, PIN_ANILLO, NEO_GRB + NEO_KHZ800);
Servo barrera;
WiFiClient cliente;

bool barreraAbierta = false;
unsigned long cerrarEn = 0;     // 0 = abierta en modo manual
unsigned long rojoHasta = 0;
unsigned long ultimoComando = 0;
bool enEspera = false;

uint32_t VERDE, ROJO, BLANCO, AZUL;

// ---------- Aro LED ----------
void colorAnillo(uint32_t c) {
  anillo.fill(c);
  anillo.show();
  enEspera = false;
}

// En espera: azul tenue
void mostrarEspera() {
  if (enEspera) return;
  anillo.fill(anillo.Color(0, 10, 40));
  anillo.show();
  enEspera = true;
}

// ---------- Buzzer (onda cuadrada manual, sirve en cualquier pin) ----------
void tono(int frecuencia, int ms) {
  if (!USAR_BUZZER) { delay(ms); return; }
  long medio = 500000L / frecuencia;
  long ciclos = (long)frecuencia * ms / 1000;
  for (long i = 0; i < ciclos; i++) {
    digitalWrite(PIN_BUZZER, HIGH); delayMicroseconds(medio);
    digitalWrite(PIN_BUZZER, LOW);  delayMicroseconds(medio);
    if ((i & 63) == 0) yield();
  }
}

void sonidoPermitido() { tono(1500, 120); delay(60); tono(2000, 160); }
void sonidoDenegado()  { tono(400, 450); }

// ---------- Servo ----------
void moverServo(int angulo) {
  barrera.attach(PIN_SERVO, 500, 2400);
  barrera.write(angulo);
  delay(600);
  barrera.detach();   // evita vibraciones mientras se actualiza el aro
}

// ---------- HTTP ----------
bool httpPost(const String& ruta, const String& cuerpo, String& respuesta) {
  if (WiFi.status() != WL_CONNECTED) return false;
  HTTPClient http;
  http.setTimeout(5000);
  if (!http.begin(cliente, String(API_URL) + ruta)) return false;
  http.addHeader("Content-Type", "application/json");
  http.addHeader("X-Device-Key", DEVICE_KEY);
  int codigo = http.POST(cuerpo);
  if (codigo > 0) respuesta = http.getString();
  http.end();
  if (codigo != 200) Serial.printf("API POST %s -> %d\n", ruta.c_str(), codigo);
  return codigo == 200;
}

bool httpGet(const String& ruta, String& respuesta) {
  if (WiFi.status() != WL_CONNECTED) return false;
  HTTPClient http;
  http.setTimeout(4000);
  if (!http.begin(cliente, String(API_URL) + ruta)) return false;
  http.addHeader("X-Device-Key", DEVICE_KEY);
  int codigo = http.GET();
  if (codigo > 0) respuesta = http.getString();
  http.end();
  return codigo == 200;
}

void reportarEstado(const char* estado) {
  String r;
  httpPost("/api/dispositivo/estado", String("{\"estado\":\"") + estado + "\"}", r);
}

// ---------- Barrera ----------
void abrirBarrera(bool cierreAutomatico) {
  colorAnillo(VERDE);
  if (!barreraAbierta) moverServo(ANG_ABIERTA);
  barreraAbierta = true;
  cerrarEn = cierreAutomatico ? millis() + TIEMPO_ABIERTA : 0;
  rojoHasta = 0;
  Serial.println(cierreAutomatico ? "Barrera arriba (baja en 10 s)" : "Barrera arriba (manual)");
  reportarEstado("ABIERTA");
}

void cerrarBarrera() {
  if (barreraAbierta) moverServo(ANG_CERRADA);
  barreraAbierta = false;
  cerrarEn = 0;
  Serial.println("Barrera abajo");
  reportarEstado("CERRADA");
}

void mostrarDenegado() {
  colorAnillo(ROJO);
  rojoHasta = millis() + TIEMPO_ROJO;
  sonidoDenegado();
}

// ---------- Validacion de tarjetas ----------
String leerUid() {
  String uid = "";
  for (byte i = 0; i < rfid.uid.size; i++) {
    if (rfid.uid.uidByte[i] < 0x10) uid += "0";
    uid += String(rfid.uid.uidByte[i], HEX);
  }
  uid.toUpperCase();
  return uid;
}

void validarTarjeta(const String& uid) {
  Serial.println("Tarjeta: " + uid);
  colorAnillo(BLANCO);   // consultando

  String respuesta;
  if (!httpPost("/api/dispositivo/validar", "{\"uid\":\"" + uid + "\"}", respuesta)) {
    Serial.println("Sin respuesta de la API: denegado");
    mostrarDenegado();
    return;
  }

  JsonDocument doc;
  if (deserializeJson(doc, respuesta)) {
    mostrarDenegado();
    return;
  }

  bool permitido = doc["permitido"] | false;
  const char* motivo = doc["motivo"] | "";
  Serial.printf("%s (%s)\n", permitido ? "PERMITIDO" : "DENEGADO", motivo);

  if (permitido) {
    sonidoPermitido();
    abrirBarrera(true);
  } else {
    mostrarDenegado();
  }
}

// ---------- Ordenes desde la app ----------
void consultarComando() {
  String respuesta;
  if (!httpGet("/api/dispositivo/comando", respuesta)) return;

  JsonDocument doc;
  if (deserializeJson(doc, respuesta)) return;
  const char* comando = doc["comando"] | "";
  if (strlen(comando) == 0) return;

  Serial.printf("Orden de la app: %s\n", comando);
  if (strcmp(comando, "ABRIR") == 0) {
    sonidoPermitido();
    abrirBarrera(false);       // queda arriba hasta "Cerrar barrera"
  } else if (strcmp(comando, "PERMITIR") == 0) {
    sonidoPermitido();
    abrirBarrera(true);        // sube 10 s
  } else if (strcmp(comando, "CERRAR") == 0) {
    cerrarBarrera();
  } else if (strcmp(comando, "DENEGAR") == 0) {
    mostrarDenegado();
  }
}

// ---------- Lector ----------
bool lectorOk = false;

bool iniciarLector() {
  for (int intento = 0; intento < 5; intento++) {
    rfid.PCD_Init();
    delay(50);
    byte version = rfid.PCD_ReadRegister(MFRC522::VersionReg);
    if (version != 0x00 && version != 0xFF) {
      Serial.printf("Lector RC522 OK (0x%02X)\n", version);
      lectorOk = true;
      return true;
    }
    if (intento == 4) Serial.printf("No se detecta el lector RC522 (0x%02X), revisar conexiones\n", version);
    delay(200);
  }
  lectorOk = false;
  return false;
}

// ---------- WiFi ----------
void conectarWifi() {
  Serial.printf("Conectando a %s", WIFI_SSID);
  WiFi.mode(WIFI_STA);
  WiFi.setOutputPower(12.0);   // menos potencia = menos picos de corriente (evita reinicios)
  WiFi.begin(WIFI_SSID, WIFI_CLAVE);
  int i = 0;
  while (WiFi.status() != WL_CONNECTED && i < 80) {   // maximo 20 s
    anillo.clear();
    anillo.setPixelColor(i % NUM_LEDS, AZUL);
    anillo.show();
    delay(250);
    Serial.print(".");
    i++;
  }
  if (WiFi.status() == WL_CONNECTED) {
    Serial.print("\nWiFi conectado. IP: ");
    Serial.println(WiFi.localIP());
  } else {
    Serial.println("\nNo se pudo conectar al WiFi");
  }
}

void setup() {
  Serial.begin(115200);
  delay(200);
  Serial.println("\nControl de acceso RFID");

  if (USAR_BUZZER) pinMode(PIN_BUZZER, OUTPUT);

  anillo.begin();
  anillo.setBrightness(BRILLO);
  VERDE  = anillo.Color(0, 255, 40);
  ROJO   = anillo.Color(255, 0, 0);
  BLANCO = anillo.Color(120, 120, 120);
  AZUL   = anillo.Color(0, 60, 255);
  anillo.clear();
  anillo.show();

  SPI.begin();
  iniciarLector();

  moverServo(ANG_CERRADA);
  conectarWifi();
  reportarEstado("CERRADA");
  Serial.println("Listo");
}

void loop() {
  if (WiFi.status() != WL_CONNECTED) {
    static unsigned long ultimoIntento = 0;
    if (millis() - ultimoIntento > 10000) {
      ultimoIntento = millis();
      Serial.println("WiFi desconectado, reintentando");
      WiFi.reconnect();
    }
  }

  // Si el lector no respondio al encender, se reintenta cada 5 s
  if (!lectorOk) {
    static unsigned long ultimoLector = 0;
    if (millis() - ultimoLector > 5000) {
      ultimoLector = millis();
      iniciarLector();
    }
  }

  // Lectura de tarjeta o llavero
  if (lectorOk && rfid.PICC_IsNewCardPresent() && rfid.PICC_ReadCardSerial()) {
    validarTarjeta(leerUid());
    rfid.PICC_HaltA();
    rfid.PCD_StopCrypto1();
  }

  // Ordenes de la app
  if (millis() - ultimoComando >= CADA_COMANDO) {
    ultimoComando = millis();
    consultarComando();
  }

  // Cierre automatico
  if (barreraAbierta && cerrarEn != 0 && (long)(millis() - cerrarEn) >= 0) {
    cerrarBarrera();
  }

  // Luces
  if (rojoHasta != 0 && (long)(millis() - rojoHasta) >= 0) {
    rojoHasta = 0;
    if (barreraAbierta) colorAnillo(VERDE);
  }
  if (!barreraAbierta && rojoHasta == 0) {
    mostrarEspera();
  }
}
