#include <ESP8266WiFi.h>
#include <DNSServer.h>
#include <ESP8266WebServer.h>
#include <WiFiManager.h>
#include <ESP8266HTTPClient.h>
#include <SoftwareSerial.h>
#include <WiFiClientSecure.h>
#include <EEPROM.h>

#define GSM_RX D5
#define GSM_TX D6
#define POWER_LED D3
#define WIFI_RESET_BUTTON_PIN 0

SoftwareSerial gsmSerial(GSM_RX, GSM_TX);

const size_t EEPROM_SIZE = 64;
const int WIFI_FLAG_ADDR = 48;
const uint32_t WIFI_SAVED_MAGIC = 0xCAFEBEEF;

String serverURL = "https://script.google.com/macros/s/AKfycby5pFvESnJRk0zdLqDqOZ3_ob1ROxqzhSionWot-dkQCEKZOhdxm_IoynRR9l1-bUkSQg/exec";

const char* thingSpeakHost = "api.thingspeak.com";
const int thingSpeakPort = 80;
String thingSpeakAPI = "IRZLZQX92Q80Z9ES";

const char* FIREBASE_HOST = "https://mototrack-9cef2-default-rtdb.asia-southeast1.firebasedatabase.app/";
const char* FIREBASE_AUTH = "TVGoqRQhN18s7zCFzc5HHL4qN1E17AahQyolAy2h";

unsigned long bootStart;
unsigned long lastAT;
String gsmBuffer = "";

const char CUSTOM_PORTAL_CSS[] = R"rawliteral(
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
<style>
@font-face{font-family:'JetBrains Mono';src:local('JetBrains Mono'),local('JetBrainsMono-Regular');font-weight:400 800;font-display:swap}
:root{--bg:#070b14;--card:#0f172a;--field:#090e1a;--hover:#162033;--bd:#1e293b;--in-bd:#334155;--glow:#38bdf8;--acc:#0ea5e9;--acc2:#0284c7;--txt:#f8fafc;--mut:#94a3b8;--bbg:rgba(14,165,233,.12);--bbd:rgba(56,189,248,.32)}
html[data-theme="light"]{--bg:#f1f5f9;--card:#ffffff;--field:#f8fafc;--hover:#e2e8f0;--bd:#cbd5e1;--in-bd:#94a3b8;--glow:#0284c7;--acc:#0284c7;--acc2:#0369a1;--txt:#0f172a;--mut:#475569;--bbg:rgba(2,132,199,.1);--bbd:rgba(2,132,199,.28)}
*{box-sizing:border-box;font-family:'JetBrains Mono',ui-monospace,SFMono-Regular,Menlo,Monaco,Consolas,'Courier New',monospace!important;-webkit-font-smoothing:antialiased;-webkit-tap-highlight-color:transparent}
body{background:var(--bg);background-image:radial-gradient(circle at 50% -10%,rgba(14,165,233,.2) 0%,transparent 55%);color:var(--txt);margin:0;padding:clamp(14px,4vw,24px);display:flex;justify-content:center;align-items:center;min-height:100vh;transition:background .2s,color .2s}
.wrap{background:var(--card);border:1px solid var(--bd);border-top:3px solid var(--acc);border-radius:16px;padding:24px 20px 20px;width:100%;max-width:400px;box-shadow:0 20px 45px -12px rgba(0,0,0,.6);text-align:center;position:relative;transition:background .2s,border-color .2s}
.wrap::before{content:"MOTOTRACK";display:inline-block;font-size:12px;font-weight:800;color:var(--glow);background:var(--bbg);border:1px solid var(--bbd);padding:5px 13px;border-radius:6px;margin-bottom:12px;letter-spacing:1.2px}
.wrap::after{content:"ESP8266 TELEMETRY ACCESS POINT";display:block;font-size:10px;color:var(--mut);margin-top:16px;padding-top:12px;border-top:1px dashed var(--bd);letter-spacing:1px}
h1,h3{color:var(--mut);font-size:12px;font-weight:500;margin:2px 0 18px;line-height:1.45}
button,input[type="button"],input[type="submit"]{background:linear-gradient(135deg,var(--acc),var(--acc2));color:#fff;font-weight:700;font-size:12px;letter-spacing:.8px;text-transform:uppercase;border:1px solid rgba(255,255,255,.1);border-radius:9px;padding:10px 16px;width:100%;cursor:pointer;margin-bottom:10px;box-shadow:0 4px 12px rgba(14,165,233,.25);transition:all .18s}
button:hover,input[type="submit"]:hover{filter:brightness(1.08);transform:translateY(-1px)}
button.t-btn{position:absolute!important;top:18px!important;right:18px!important;width:34px!important;height:32px!important;padding:0!important;margin:0!important;border-radius:8px!important;background:var(--field)!important;border:1px solid var(--in-bd)!important;color:var(--glow)!important;display:inline-flex!important;align-items:center!important;justify-content:center!important;box-shadow:none!important;z-index:10}
button.t-btn:hover{border-color:var(--glow)!important;background:var(--hover)!important;transform:none!important}
button.t-btn svg{width:16px;height:16px;stroke:currentColor;fill:none;stroke-width:2.2;stroke-linecap:round;stroke-linejoin:round}
form[action="/info"],form[action="/update"],form[action="/exit"],form[action="/r"]{display:none!important}
input[type="text"],input[type="password"]{background:var(--field)!important;border:1px solid var(--in-bd);color:var(--txt)!important;border-radius:9px;padding:10px 12px;width:100%;font-size:12px;margin:5px 0 14px;outline:none}
input[type="text"]:focus,input[type="password"]:focus{border-color:var(--glow);box-shadow:0 0 0 3px var(--bbg)}
input:-webkit-autofill{-webkit-box-shadow:0 0 0 1000px var(--field) inset!important;-webkit-text-fill-color:var(--txt)!important}
input[type="checkbox"]{width:14px;height:14px;accent-color:var(--acc);vertical-align:middle;margin:0 6px 0 0;cursor:pointer}
input[type="checkbox"]+label{display:inline-block;font-size:11px;vertical-align:middle;margin:0;cursor:pointer}
label{display:block;text-align:left;font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:.8px;color:var(--mut)}
div:has(>a[href="#p"]){background:var(--field);border:1px solid var(--bd);border-left:3px solid var(--acc);border-radius:9px;margin-bottom:8px;padding:8px 10px;display:flex;align-items:center;justify-content:space-between;gap:6px;transition:all .18s}
div:has(>a[href="#p"]):hover{border-color:var(--glow);background:var(--hover)}
div>a[href="#p"]{color:var(--txt)!important;text-decoration:none;font-weight:600;font-size:12px;text-align:left;flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;display:flex;align-items:center;gap:8px;padding:0;width:auto}
div>a[href="#p"]::before{content:"";width:14px;height:14px;flex-shrink:0;background:url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%230ea5e9' stroke-width='2.2' stroke-linecap='round'%3E%3Cpath d='M5 12.55a11 11 0 0 1 14.08 0'/%3E%3Cpath d='M1.42 9a16 16 0 0 1 21.16 0'/%3E%3Cpath d='M8.53 16.11a6 6 0 0 1 6.95 0'/%3E%3Cline x1='12' y1='20' x2='12.01' y2='20'/%3E%3C/svg%3E") no-repeat center/contain}
div.q,div[role="img"].q{display:none!important}
.q{float:none!important;width:auto!important;color:var(--glow);background:var(--bbg)!important;border:1px solid var(--bbd);padding:3px 8px!important;border-radius:6px;font-size:10px;font-weight:700;line-height:1.1;flex-shrink:0}
.msg{background:var(--bbg);border:1px solid var(--bbd);color:var(--txt);border-radius:9px;padding:11px;font-size:11px;margin:12px 0;line-height:1.45}
</style>
<script>
function getT(){
  try{var s=localStorage.getItem("mt_t");if(s)return s;}catch(e){}
  return(window.name==="light")?"light":"dark";
}
function setT(v){
  document.documentElement.setAttribute("data-theme",v);
  window.name=v;
  try{localStorage.setItem("mt_t",v);}catch(e){}
}
setT(getT());
function initUI(){
  var w=document.querySelector(".wrap");
  if(!w||document.getElementById("mtBtn"))return;
  var sun='<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="5"/><path d="M12 1v2M12 21v2M4.22 4.22l1.42 1.42M18.36 18.36l1.42 1.42M1 12h2M21 12h2M4.22 19.78l1.42-1.42M18.36 5.64l1.42-1.42"/></svg>';
  var moon='<svg viewBox="0 0 24 24"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>';
  var b=document.createElement("button");
  b.type="button";b.id="mtBtn";b.className="t-btn";
  function sync(){b.innerHTML=(document.documentElement.getAttribute("data-theme")==="light")?moon:sun;}
  sync();
  b.onclick=function(e){
    e.preventDefault();
    var nxt=(document.documentElement.getAttribute("data-theme")==="light")?"dark":"light";
    setT(nxt);sync();
  };
  w.insertBefore(b,w.firstChild);
}
document.addEventListener("DOMContentLoaded",initUI);
window.addEventListener("load",initUI);
</script>
)rawliteral";

void setupWiFiManager();
bool checkGSM();
void processSMS(String sms);
void sendToGoogle(String lat, String lon, String ax, String ay, String az);
void sendToThingSpeak(String lat, String lon, String ax, String ay, String az, String mag, String intensity, String thr);
void sendToFirebase(String lat, String lon, String ax, String ay, String az, String mag, String intensity, String thr);

void setupWiFiManager() {
  pinMode(WIFI_RESET_BUTTON_PIN, INPUT_PULLUP);
  delay(100);
  bool forceReset = (digitalRead(WIFI_RESET_BUTTON_PIN) == LOW);

  EEPROM.begin(EEPROM_SIZE);

  WiFi.mode(WIFI_STA);
  WiFiManager wifiManager;

  wifiManager.setTitle("Wireless Network Configuration");
  wifiManager.setCustomHeadElement(CUSTOM_PORTAL_CSS);

  uint32_t wifiFlag = 0;
  EEPROM.get(WIFI_FLAG_ADDR, wifiFlag);

  if (wifiFlag != WIFI_SAVED_MAGIC || forceReset) {
    Serial.println("[WIFI] Clearing old Wi-Fi credentials to show MotoTrack_Setup...");
    wifiManager.resetSettings();
  }

  wifiManager.setConnectTimeout(15);
  wifiManager.setConfigPortalTimeout(180);

  Serial.println("[WIFI] Starting WiFiManager (MotoTrack_Setup)...");
  if (wifiManager.autoConnect("MotoTrack_Setup")) {
    Serial.println("\nWiFi Connected!");
    Serial.print("IP Address: ");
    Serial.println(WiFi.localIP());

    WiFi.setAutoReconnect(true);
    WiFi.persistent(true);

    if (wifiFlag != WIFI_SAVED_MAGIC) {
      EEPROM.put(WIFI_FLAG_ADDR, WIFI_SAVED_MAGIC);
      EEPROM.commit();
    }
  } else {
    Serial.println("\nFailed to connect to WiFi or portal timeout reached.");
    Serial.println("Restarting ESP8266 to retry...");
    delay(2000);
    ESP.restart();
  }
}

void setup() {
  Serial.begin(115200);
  gsmSerial.begin(9600);
  delay(1000);

  Serial.println("\nESP8266 Receiver Booting...");

  setupWiFiManager();

  pinMode(POWER_LED, OUTPUT);
  digitalWrite(POWER_LED, HIGH);

  checkGSM();

  Serial.println("System Ready to Receive SMS");
}

void loop() {
  if (gsmSerial.available()) {
    String sms = gsmSerial.readString();

    Serial.println("\nSMS RECEIVED:");
    Serial.println(sms);

    processSMS(sms);
  }
}

bool checkGSM() {
  Serial.println("Booting GSM...");
  bootStart = millis();
  gsmBuffer = "";

  while (millis() - bootStart < 20000) {
    if (millis() - lastAT >= 1000) {
      lastAT = millis();
      gsmSerial.println("AT");
      Serial.println("Sending AT...");
    }

    while (gsmSerial.available()) {
      char c = gsmSerial.read();
      gsmBuffer += c;

      Serial.write(c);

      if (gsmBuffer.indexOf("OK") != -1) {
        Serial.println("\nGSM READY!");

        gsmSerial.println("AT+CMGF=1");
        delay(500);

        gsmSerial.println("AT+CNMI=2,2,0,0,0");
        delay(500);

        return true;
      }
    }

    yield();
  }

  Serial.println("\nGSM not responding!");

  ESP.restart();

  return false;
}

void processSMS(String sms) {
  int latIndex = sms.indexOf("Lat:");
  int lonIndex = sms.indexOf("Lng:");
  int axIndex = sms.indexOf("AX:");
  int ayIndex = sms.indexOf("AY:");
  int azIndex = sms.indexOf("AZ:");
  int magIndex = sms.indexOf("Mag:");
  int intIndex = sms.indexOf("Intensity:");
  int thrIndex = sms.indexOf("THR:");

  if (latIndex == -1 || lonIndex == -1 || axIndex == -1 || ayIndex == -1 || azIndex == -1 || magIndex == -1 || intIndex == -1 || thrIndex == -1) {
    Serial.println("Invalid SMS format");
    return;
  }

  String lat = sms.substring(latIndex + 4, sms.indexOf("\n", latIndex));
  String lon = sms.substring(lonIndex + 4, sms.indexOf("\n", lonIndex));
  String ax = sms.substring(axIndex + 3, sms.indexOf("\n", axIndex));
  String ay = sms.substring(ayIndex + 3, sms.indexOf("\n", ayIndex));
  String az = sms.substring(azIndex + 3, sms.indexOf("\n", azIndex));
  String mag = sms.substring(magIndex + 4, sms.indexOf("\n", magIndex));
  String intensity = sms.substring(intIndex + 10, sms.indexOf("\n", intIndex));
  String thr = sms.substring(thrIndex + 4);

  lat.trim();
  lon.trim();
  ax.trim();
  ay.trim();
  az.trim();
  mag.trim();
  intensity.trim();
  thr.trim();

  Serial.println("Parsed Data:");
  Serial.println(lat);
  Serial.println(lon);
  Serial.println(ax);
  Serial.println(ay);
  Serial.println(az);
  Serial.println(mag);
  Serial.println(intensity);
  Serial.println(thr);

  sendToGoogle(lat, lon, ax, ay, az);
  delay(2000);
  sendToThingSpeak(lat, lon, ax, ay, az, mag, intensity, thr);
  delay(2000);
  sendToFirebase(lat, lon, ax, ay, az, mag, intensity, thr);
}

void sendToGoogle(String lat, String lon, String ax, String ay, String az) {
  if (WiFi.status() != WL_CONNECTED) return;

  WiFiClientSecure client;
  client.setInsecure();

  HTTPClient http;

  String url = serverURL +
               "?lat=" + lat +
               "&lon=" + lon +
               "&ax=" + ax +
               "&ay=" + ay +
               "&az=" + az;

  Serial.println("Sending to Google Sheets...");
  Serial.println(url);

  http.begin(client, url);
  http.setFollowRedirects(HTTPC_STRICT_FOLLOW_REDIRECTS);

  int httpCode = http.GET();

  Serial.print("Google HTTP Code: ");
  Serial.println(httpCode);

  if (httpCode > 0) {
    String payload = http.getString();

    Serial.println("Google Response:");
    Serial.println(payload);
  } else {
    Serial.print("HTTP Error: ");
    Serial.println(http.errorToString(httpCode));
  }

  http.end();
}

void sendToThingSpeak(String lat, String lon, String ax, String ay, String az,
                      String mag, String intensity, String thr) {
  if (WiFi.status() != WL_CONNECTED) return;

  delay(2000);

  WiFiClient client;
  HTTPClient http;

  String url = "/update?api_key=" + thingSpeakAPI + "&field1=" + lat + "&field2=" + lon + "&field3=" + ax + "&field4=" + ay + "&field5=" + az + "&field6=" + mag + "&field7=" + intensity + "&field8=" + thr;

  Serial.println("Sending to ThingSpeak...");

  http.begin(client, thingSpeakHost, thingSpeakPort, url);

  int httpCode = http.GET();

  if (httpCode <= 0) {
    Serial.println("Retry ThingSpeak...");
    delay(3000);

    http.begin(client, thingSpeakHost, thingSpeakPort, url);
    httpCode = http.GET();
  }

  Serial.print("ThingSpeak HTTP Code: ");
  Serial.println(httpCode);

  http.end();
}

void sendToFirebase(String lat, String lon, String ax, String ay, String az, String mag, String intensity, String thr) {
  if (WiFi.status() != WL_CONNECTED) return;

  WiFiClientSecure client;
  client.setInsecure();
  HTTPClient http;

  String url = String(FIREBASE_HOST) + "/SensorData.json?auth=" + String(FIREBASE_AUTH);

  Serial.println("Sending to Firebase...");

  http.begin(client, url);
  http.addHeader("Content-Type", "application/json");

  String payload = "{";
  payload += "\"lat\":\"" + lat + "\",";
  payload += "\"lon\":\"" + lon + "\",";
  payload += "\"ax\":\"" + ax + "\",";
  payload += "\"ay\":\"" + ay + "\",";
  payload += "\"az\":\"" + az + "\",";
  payload += "\"mag\":\"" + mag + "\",";
  payload += "\"intensity\":\"" + intensity + "\",";
  payload += "\"thr\":\"" + thr + "\"";
  payload += "}";

  int httpCode = http.POST(payload);

  Serial.print("Firebase HTTP Code: ");
  Serial.println(httpCode);

  if (httpCode > 0) {
    Serial.println("Firebase Response: ");
    Serial.println(http.getString());
  } else {
    Serial.print("Firebase HTTP Error: ");
    Serial.println(http.errorToString(httpCode));
  }

  http.end();
}
