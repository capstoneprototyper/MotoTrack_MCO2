#include <ESP8266WiFi.h>
#include <SoftwareSerial.h>
#include <Wire.h>
#include <Adafruit_Sensor.h>
#include <Adafruit_ADXL345_U.h>
#include <TinyGPSPlus.h>
#include <EEPROM.h>

#define GSM_RX D5
#define GSM_TX D6

#define GPS_RX D7
#define GPS_TX D8

#define BUZZER_PIN D3
#define LED_PIN D0

SoftwareSerial gsmSerial(GSM_RX, GSM_TX);
SoftwareSerial gpsSerial(GPS_RX, GPS_TX);

Adafruit_ADXL345_Unified accel = Adafruit_ADXL345_Unified(12345);
TinyGPSPlus gps;

const size_t EEPROM_SIZE = 64;
const int THR_MAGIC_ADDR = 0;
const int THR_VALUE_ADDR = 4;
const uint32_t THR_SAVED_MAGIC = 0xBEEFCAFE;

const int NUM_MAGIC_ADDR = 8;
const int NUM_VALUE_ADDR = 12;
const uint32_t NUM_SAVED_MAGIC = 0xCAFEBEEF;

float savedLat = 0.0;
float savedLng = 0.0;
float ax = 0.0;
float ay = 0.0;
float az = 0.0;
float magnitude = 0.0;
String intensity = "LOW";

float movementThreshold = 6.0;
char receiverNumber[16] = "+639760921683";

unsigned long lastSmsTime = 0;
const unsigned long smsCooldown = 30000;

unsigned long serialSwitchTimer = 0;
const unsigned long serialSwitchInterval = 2000;
bool listeningToGPS = true;

void checkGSM();
void sendSMSAlert();
void loadSavedThreshold();
void saveThresholdToEEPROM(float newThreshold);
void loadSavedNumber();
void saveNumberToEEPROM(const char* newNumber);
bool isValidPhoneNumber(String numStr, String &formattedNum);

void loadSavedThreshold() {
  EEPROM.begin(EEPROM_SIZE);
  uint32_t magic = 0;
  EEPROM.get(THR_MAGIC_ADDR, magic);

  if (magic == THR_SAVED_MAGIC) {
    float storedThr = 0.0;
    EEPROM.get(THR_VALUE_ADDR, storedThr);
    if (!isnan(storedThr) && storedThr > 0.0 && storedThr < 100.0) {
      movementThreshold = storedThr;
      Serial.print("Loaded saved threshold from EEPROM: ");
      Serial.println(movementThreshold);
      return;
    }
  }

  Serial.print("Using default threshold: ");
  Serial.println(movementThreshold);
}

void saveThresholdToEEPROM(float newThreshold) {
  EEPROM.put(THR_MAGIC_ADDR, THR_SAVED_MAGIC);
  EEPROM.put(THR_VALUE_ADDR, newThreshold);
  EEPROM.commit();
}

void loadSavedNumber() {
  uint32_t magic = 0;
  EEPROM.get(NUM_MAGIC_ADDR, magic);

  if (magic == NUM_SAVED_MAGIC) {
    char storedNum[16];
    EEPROM.get(NUM_VALUE_ADDR, storedNum);
    storedNum[15] = '\0';

    String checkStr = String(storedNum);
    if (checkStr.startsWith("+639") && checkStr.length() == 13) {
      strncpy(receiverNumber, storedNum, sizeof(receiverNumber) - 1);
      receiverNumber[sizeof(receiverNumber) - 1] = '\0';
      Serial.print("Loaded saved Receiver Number from EEPROM: ");
      Serial.println(receiverNumber);
      return;
    }
  }

  Serial.print("Using default Receiver Number: ");
  Serial.println(receiverNumber);
}

void saveNumberToEEPROM(const char* newNumber) {
  char buffer[16] = {0};
  strncpy(buffer, newNumber, sizeof(buffer) - 1);
  EEPROM.put(NUM_MAGIC_ADDR, NUM_SAVED_MAGIC);
  EEPROM.put(NUM_VALUE_ADDR, buffer);
  EEPROM.commit();
}

bool isValidPhoneNumber(String numStr, String &formattedNum) {
  numStr.trim();

  if (numStr.startsWith("09") && numStr.length() == 11) {
    numStr = "+63" + numStr.substring(1);
  } else if (numStr.startsWith("639") && numStr.length() == 12) {
    numStr = "+" + numStr;
  }

  if (!numStr.startsWith("+639") || numStr.length() != 13) {
    return false;
  }

  for (unsigned int i = 1; i < numStr.length(); i++) {
    if (!isDigit(numStr.charAt(i))) {
      return false;
    }
  }

  formattedNum = numStr;
  return true;
}

void setup() {
  Serial.begin(115200);

  pinMode(LED_PIN, OUTPUT);
  digitalWrite(LED_PIN, HIGH);

  pinMode(BUZZER_PIN, OUTPUT);
  digitalWrite(BUZZER_PIN, LOW);

  WiFi.mode(WIFI_OFF);

  Serial.println("\nESP8266 Transmitter Booting...");

  loadSavedThreshold();
  loadSavedNumber();

  if (!accel.begin()) {
    Serial.println("Ooops, no ADXL345 detected ... Check your wiring!");
    while (1) {
      yield();
    }
  }
  accel.setRange(ADXL345_RANGE_16_G);
  Serial.println("ADXL345 Ready!");

  gpsSerial.begin(9600);
  Serial.println("GPS Ready!");

  gsmSerial.begin(9600);
  checkGSM();

  gpsSerial.listen();
  listeningToGPS = true;
  serialSwitchTimer = millis();

  Serial.println("System Ready to Detect Movement and Send SMS");
}

void loop() {
  if (millis() - serialSwitchTimer >= serialSwitchInterval) {
    listeningToGPS = !listeningToGPS;
    if (listeningToGPS) {
      gpsSerial.listen();
    } else {
      gsmSerial.listen();
    }
    serialSwitchTimer = millis();
  }

  if (listeningToGPS) {
    while (gpsSerial.available() > 0) {
      if (gps.encode(gpsSerial.read())) {
        if (gps.location.isValid()) {
          savedLat = gps.location.lat();
          savedLng = gps.location.lng();
        }
      }
    }
  } else {
    if (gsmSerial.available() > 0) {
      String incomingSMS = gsmSerial.readString();
      Serial.println("\n--- INCOMING GSM DATA ---");
      Serial.println(incomingSMS);

      String upperSMS = incomingSMS;
      upperSMS.toUpperCase();

      int numIndex = upperSMS.indexOf("SET_NUM:");
      if (numIndex != -1) {
        String rawNum = incomingSMS.substring(numIndex + 8);
        int commaPos = rawNum.indexOf(',');
        if (commaPos != -1) {
          rawNum = rawNum.substring(0, commaPos);
        }
        int crPos = rawNum.indexOf('\r');
        if (crPos != -1) {
          rawNum = rawNum.substring(0, crPos);
        }
        int nlPos = rawNum.indexOf('\n');
        if (nlPos != -1) {
          rawNum = rawNum.substring(0, nlPos);
        }
        rawNum.trim();
        int spacePos = rawNum.indexOf(' ');
        if (spacePos != -1) {
          rawNum = rawNum.substring(0, spacePos);
        }

        String formattedNum = "";
        if (isValidPhoneNumber(rawNum, formattedNum)) {
          formattedNum.toCharArray(receiverNumber, sizeof(receiverNumber));
          saveNumberToEEPROM(receiverNumber);

          Serial.print(">>> Receiver Number Updated & Saved to EEPROM: ");
          Serial.println(receiverNumber);

          for (int i = 0; i < 3; i++) {
            digitalWrite(BUZZER_PIN, HIGH);
            delay(150);
            digitalWrite(BUZZER_PIN, LOW);
            delay(150);
          }
        } else {
          Serial.print(">>> Invalid Phone Number Format: ");
          Serial.println(rawNum);
        }
      }

      int thrIndex = upperSMS.indexOf("SET_THR:");
      if (thrIndex != -1) {
        String newThrStr = incomingSMS.substring(thrIndex + 8);
        int commaPos = newThrStr.indexOf(',');
        if (commaPos != -1) {
          newThrStr = newThrStr.substring(0, commaPos);
        }
        newThrStr.trim();
        float newThr = newThrStr.toFloat();

        if (newThr > 0.0 && newThr < 100.0) {
          movementThreshold = newThr;
          saveThresholdToEEPROM(movementThreshold);

          Serial.print(">>> Threshold Updated & Saved to EEPROM: ");
          Serial.println(movementThreshold);

          for (int i = 0; i < 2; i++) {
            digitalWrite(BUZZER_PIN, HIGH);
            delay(150);
            digitalWrite(BUZZER_PIN, LOW);
            delay(150);
          }
        }
      }
    }
  }

  sensors_event_t event;
  accel.getEvent(&event);

  ax = event.acceleration.x;
  ay = event.acceleration.y;
  az = event.acceleration.z;

  magnitude = sqrt((ax * ax) + (ay * ay) + (az * az));
  float magDiff = abs(magnitude - 9.81);

  if (magDiff > movementThreshold) {

    if (magDiff > 8.0) {
      intensity = "HIGH";
    } else if (magDiff > 5.0) {
      intensity = "MEDIUM";
    } else {
      intensity = "LOW";
    }

    if (millis() - lastSmsTime >= smsCooldown || lastSmsTime == 0) {
      Serial.println("\n*** MOVEMENT DETECTED! ***");
      Serial.print("Magnitude Diff: ");
      Serial.println(magDiff);

      digitalWrite(BUZZER_PIN, HIGH);

      sendSMSAlert();

      delay(1000);
      digitalWrite(BUZZER_PIN, LOW);

      lastSmsTime = millis();
    }
  }

  delay(100);
}

void checkGSM() {
  gsmSerial.listen();
  Serial.println("Booting GSM...");

  bool gsmReady = false;
  unsigned long bootStart = millis();

  while (millis() - bootStart < 20000) {
    gsmSerial.println("AT");
    delay(500);

    String response = "";

    while (gsmSerial.available()) {
      char c = gsmSerial.read();
      response += c;
    }

    if (response.indexOf("OK") != -1) {
      Serial.println("\nGSM READY!");

      gsmSerial.println("ATE0");
      delay(500);

      gsmSerial.println("AT+CMGF=1");
      delay(500);

      gsmSerial.println("AT+CNMI=2,2,0,0,0");
      delay(500);

      while (gsmSerial.available()) {
        gsmSerial.read();
      }

      gsmReady = true;
      break;
    }

    yield();
  }

  if (!gsmReady) {
    Serial.println("\nGSM not responding! Please check wiring and power.");
  }
}

void sendSMSAlert() {
  gsmSerial.listen();
  delay(200);

  // Linisin muna ang anumang natirang bytes sa GSM buffer
  while (gsmSerial.available()) {
    gsmSerial.read();
  }

  // Siguraduhing nasa Text Mode ang Air780E bago mag-send
  gsmSerial.println("AT+CMGF=1");
  delay(300);
  while (gsmSerial.available()) {
    gsmSerial.read();
  }

  Serial.println("Formatting and Sending SMS...");

  String message = "MOVEMENT ALERT\n";
  message += "Lat: " + String(savedLat, 6) + "\n";
  message += "Lng: " + String(savedLng, 6) + "\n";
  message += "AX: " + String(ax, 2) + "\n";
  message += "AY: " + String(ay, 2) + "\n";
  message += "AZ: " + String(az, 2) + "\n";
  message += "Mag: " + String(magnitude, 2) + "\n";
  message += "Intensity: " + intensity + "\n";
  message += "THR: " + String(movementThreshold);

  Serial.println("\n--- SMS CONTENT ---");
  Serial.println(message);
  Serial.println("-------------------");
  Serial.print("Target Receiver Number: ");
  Serial.println(receiverNumber);

  String cmgsCommand = "AT+CMGS=\"" + String(receiverNumber) + "\"";
  gsmSerial.println(cmgsCommand);

  // Maghintay ng '>' prompt mula sa GSM (hanggang 3 segundo)
  unsigned long promptStart = millis();
  bool gotPrompt = false;
  String promptResp = "";
  while (millis() - promptStart < 3000) {
    while (gsmSerial.available()) {
      char c = gsmSerial.read();
      promptResp += c;
      if (c == '>') {
        gotPrompt = true;
        break;
      }
    }
    if (gotPrompt) break;
    yield();
  }

  if (promptResp.indexOf("ERROR") != -1) {
    Serial.println("--- GSM REPLY ---");
    Serial.println(promptResp);
    Serial.println("-----------------");
    Serial.println("SMS FAILED at AT+CMGS! Check SIM, signal, or Receiver Number.");
  } else {
    gsmSerial.print(message);
    delay(300);
    gsmSerial.write(26);

    // Basahin ang totoong sagot ng GSM (+CMGS / OK / ERROR) hanggang 8 segundo
    unsigned long sendStart = millis();
    String gsmReply = "";
    while (millis() - sendStart < 8000) {
      while (gsmSerial.available()) {
        char c = gsmSerial.read();
        gsmReply += c;
      }
      if (gsmReply.indexOf("OK") != -1 || gsmReply.indexOf("ERROR") != -1) {
        break;
      }
      yield();
    }

    Serial.println("--- GSM REPLY ---");
    Serial.println(gsmReply);
    Serial.println("-----------------");

    if (gsmReply.indexOf("+CMGS:") != -1 || gsmReply.indexOf("OK") != -1) {
      Serial.println("SMS Sent Successfully!");
    } else {
      Serial.println("SMS FAILED! Check TX SIM load, signal, power, or Receiver Number.");
    }
  }

  gpsSerial.listen();
  listeningToGPS = true;
  serialSwitchTimer = millis();
}
