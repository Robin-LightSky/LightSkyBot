#include <WebServer.h>
#include <Wire.h>
#include <Adafruit_SSD1306.h>
#include <WiFi.h>
#include <DHT.h>
#include <OneWire.h>
#include <DallasTemperature.h>
#include<cmath>
#include <BH1750.h>
#include <Preferences.h>
Preferences wf;
String WIFI_SSID = ""; 
String AP_SSID = ""; 
String AP_PASS = ""; 
String WIFI_PASSWORD = "";  
WebServer server(80); 
float temperature = 25.0;
float humidity = 50.0;
float FT=0.0;
float FTL=0.0;
int light = 50;
int liinp=35;
int wist=2;
int connected=0;
Adafruit_SSD1306 display(128,64,&Wire,-1);
BH1750 bh;
DHT dh(33,DHT22);
OneWire oneWire(25);
DallasTemperature sensors(&oneWire);
 static unsigned long lastUpdate = 0;
float getFT(){
    float hpaw=humidity/100*6.112*pow(10,7.5*temperature/(237.7+temperature));
    return temperature+0.33*hpaw-4;
}
float getFTL(){
    float hpaw=humidity/100*6.112*pow(10,7.5*temperature/(237.7+temperature));
    return temperature+0.33*hpaw-4+0.0002*light;
}
void setup() {
  wf.begin("wifi",true);
  WIFI_SSID=wf.getString("ID"," ");
  WIFI_PASSWORD=wf.getString("PWD"," ");
  wf.end();
  Serial.begin(115200);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  delay(100);
Wire.begin(21,22);
bh.begin();
dh.begin();
sensors.begin();
display.begin(SSD1306_SWITCHCAPVCC,0x3C);
    display.clearDisplay(); 
    display.setTextColor(SSD1306_WHITE);
    display.display();
display.setTextSize(1);
display.setCursor(0,0);
WiFi.softAP(AP_SSID,AP_PASS);
display.clearDisplay(); 
  server.on("/api/sensors", HTTP_GET, handleSensorRequest);
  server.on("/api/WIFI", HTTP_POST, getWIFI);
  server.begin();
while(connected==0){
  if (millis() - lastUpdate > 2778) { 
    sensors.requestTemperatures();
    float t =sensors.getTempCByIndex(0);
    float h = dh.readHumidity(); 
    int l = bh.readLightLevel();
    humidity = h;
    light = l;
    temperature=t;
    FT=getFT();
    FTL=getFTL();
    if(isnan(h)){
      Serial.println("failed to humi");
    }else{
      Serial.println("succeed to humi");
    }
    lastUpdate = millis();
    display.clearDisplay(); 
    display.setCursor(0,0);
    display.print("Please link this WLAN:");
  display.println(AP_SSID);
  display.print("temp:");
  display.print(t);
  display.println("deg");
  display.print("humi:");
  display.print(h);
  display.println("%RH");
  display.print("light:");
  display.print(l);
  display.println("lx");
  display.print("feeltemp:");
  display.print(FT);
  display.println("deg");
  display.print("feelsuntemp:");
  display.print(FTL);
  display.print("deg");
  display.display();
  }
  server.handleClient();
  connected=WiFi.status() == WL_CONNECTED ? 1:0;
  if(connected){
    wf.begin("wifi",false);
    wf.putString("ID",WIFI_SSID);
    wf.putString("PWD",WIFI_PASSWORD);
    wf.end();
    display.println("WLAN Linked");
    Serial.println("Succeed to link to "+WIFI_SSID);
    WiFi.mode(WIFI_STA);
  }
  delay(100);
}
display.clearDisplay(); 
  display.setCursor(0,0);
  pinMode(2,OUTPUT);
  digitalWrite(2,HIGH);
  display.println("SSID:");
  display.print(WIFI_SSID);
  display.println("ip:");
  display.print(WiFi.localIP().toString().c_str());
  display.display();


}
void loop() {
  if(WiFi.status() != WL_CONNECTED){
    WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
    if(wist!=2){
    wist=2;
    WiFi.mode(WIFI_AP_STA);
    }
    digitalWrite(2,LOW);
    delay(150);
  }
  if(WiFi.status() == WL_CONNECTED){
    if(wist!=1){
      wist=1;
      WiFi.mode(WIFI_STA);
    }
    digitalWrite(2,HIGH);
    delay(150);
  }
  server.handleClient();
 
  if (millis() - lastUpdate > 2500) { 
    sensors.requestTemperatures();
    float t =sensors.getTempCByIndex(0);
    float h = dh.readHumidity(); 
    if(isnan(h)){
      Serial.println("failed to humi");
    }else{
      Serial.println("succeed to humi");
    }
    int l = bh.readLightLevel();
    humidity = h;
    light = l;
    temperature=t;FT=getFT();
    FTL=getFTL();
    lastUpdate = millis();
    display.clearDisplay(); 
    display.setCursor(0,0);
    display.println("SSID:");
  display.println(WIFI_SSID);
  display.println("ip:");
  display.println(WiFi.localIP().toString().c_str());
  display.print("temp:");
  display.print(t);
  display.println("deg");
  display.print("humi:");
  display.print(h);
  display.println("%RH");
  display.print("light:");
  display.print(l);
  display.println("lx");
  display.print("feeltemp:");
  display.print(FT);
  display.println("deg");
  display.print("feelsuntemp:");
  display.print(FTL);
  display.print("deg");
  display.display();
  }
}
void handleSensorRequest() {
  delay(70);
   digitalWrite(2,LOW);
   delay(200);
    digitalWrite(2,HIGH);
  String jsonResponse = "{";
  jsonResponse += "\"temperature\":" + String(temperature, 1) + ",";
  jsonResponse += "\"humidity\":" + String(humidity, 1) + ", ";
  jsonResponse += "\"light\":" + String(light);
  jsonResponse += "}";
  server.send(200, "application/json", jsonResponse);
}
void getWIFI(){
  WIFI_PASSWORD="";
  WIFI_SSID="";
  String s=server.arg("plain");
  Serial.println(s);
  int ind=s.indexOf("@@&::");
  WIFI_SSID=s.substring(0,ind);
  WIFI_PASSWORD=s.substring(ind+5);
  Serial.println(WIFI_SSID);
  Serial.println(WIFI_PASSWORD);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  server.send(200, "text/plain", "Succeed");
  delay(1000);
  
}