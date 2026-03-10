# 🌐 IP Network Classifier - Android App

## ¿Qué hace la app?

Permite ingresar múltiples direcciones IP, identificar automáticamente su **clase** (A, B o C) y su **dirección de red**, y luego **agruparlas** por red.

---

## 📐 Lógica de clasificación

| Clase | Rango primer octeto | Máscara por defecto | Red resultante |
|-------|-------------------|---------------------|----------------|
| **A** | 1 – 126           | 255.0.0.0           | X.0.0.0        |
| **B** | 128 – 191         | 255.255.0.0         | X.X.0.0        |
| **C** | 192 – 223         | 255.255.255.0       | X.X.X.0        |

---

## 🚀 Cómo importar en Android Studio

1. Descomprime `IPCalculator.zip`
2. Abre Android Studio → **File → Open**
3. Selecciona la carpeta `IPCalculator/`
4. Espera que sincronice Gradle
5. Corre en emulador o dispositivo físico (Android 7.0+)

---

## 📱 Pantallas de la app

### Sección 1: Ingreso de IPs
- Campo de texto para ingresar la IP
- Botón **AGREGAR IP**
- Mensaje de error si la IP es inválida

### Sección 2: Lista de IPs
- Cada IP muestra: etiqueta (a, b, c...), dirección IP, clase detectada, red calculada
- Botón ✕ para eliminar una IP individual
- Botón **🔀 AGRUPAR REDES** → calcula y muestra los grupos
- Botón **🗑 LIMPIAR** → borra todo

### Sección 3: Resultados
- Cada tarjeta muestra la red, su clase, y las IPs que pertenecen a ella

---

## ✅ Ejemplos del ejercicio práctico

### Ejercicio 1:
```
a) 192.168.10.1   → Clase C → Red 192.168.10.0
b) 192.168.20.1   → Clase C → Red 192.168.20.0
c) 192.168.10.10  → Clase C → Red 192.168.10.0
d) 192.168.10.110 → Clase C → Red 192.168.10.0
e) 192.168.20.110 → Clase C → Red 192.168.20.0
f) 191.168.20.110 → Clase B → Red 191.168.0.0

Resultado:
  192.168.10.0 → a, c, d
  192.168.20.0 → b, e
  191.168.0.0  → f
```

### Ejercicio 2:
```
a) 190.168.10.20  → Clase B → Red 190.168.0.0
b) 191.168.20.1   → Clase B → Red 191.168.0.0
c) 192.168.10.2   → Clase C → Red 192.168.10.0
d) 190.169.10.22  → Clase B → Red 190.169.0.0
e) 191.168.20.22  → Clase B → Red 191.168.0.0
f) 192.169.1.2    → Clase C → Red 192.169.1.0

Resultado:
  190.168.0.0  → a
  191.168.0.0  → b, e
  192.168.10.0 → c
  190.169.0.0  → d
  192.169.1.0  → f
```

---

## 📦 Estructura del proyecto

```
IPCalculator/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/ipcalculator/
│   │   │   └── MainActivity.kt        ← Toda la lógica
│   │   ├── res/
│   │   │   ├── layout/
│   │   │   │   ├── activity_main.xml  ← Pantalla principal
│   │   │   │   ├── item_ip.xml        ← Item lista IPs
│   │   │   │   └── item_group.xml     ← Item grupo de red
│   │   │   ├── drawable/              ← Estilos visuales
│   │   │   └── values/
│   │   └── AndroidManifest.xml
│   └── build.gradle
├── build.gradle
└── settings.gradle
```
