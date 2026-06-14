# Configuración de Firebase para Sincronización

## ⚠️ IMPORTANTE: Configurar Reglas de Firestore

Para que la sincronización funcione entre dispositivos, debes configurar las reglas de Firebase Firestore.

### Pasos:

1. **Ir a Firebase Console**
   - Abre: https://console.firebase.google.com/
   - Selecciona tu proyecto

2. **Ir a Firestore Database**
   - En el menú lateral izquierdo, selecciona **"Firestore Database"**

3. **Configurar Reglas**
   - Haz clic en la pestaña **"Reglas"** (Rules)
   - Reemplaza las reglas existentes con el contenido del archivo `firestore.rules`
   - O copia y pega esto:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /sucursales/{document=**} {
      allow read, write: if true;
    }
    match /trabajadores/{document=**} {
      allow read, write: if true;
    }
    match /asistencias/{document=**} {
      allow read, write: if true;
    }
    match /encargados/{document=**} {
      allow read, write: if true;
    }
    match /encargado_sucursales/{document=**} {
      allow read, write: if true;
    }
  }
}
```

4. **Publicar las Reglas**
   - Haz clic en **"Publicar"** (Publish)
   - Espera confirmación

5. **Limpiar Datos Antiguos (Opcional pero Recomendado)**
   - Ve a la pestaña **"Datos"** (Data)
   - Elimina las colecciones con datos antiguos:
     - `trabajadores` (tiene campos obsoletos)
     - `asistencias` (opcional)

## 🔧 Verificar Sincronización

### Después de configurar las reglas:

1. **Desinstala la app** en todos los dispositivos
2. **Instala el nuevo APK**
3. **Abre la app** en el primer dispositivo
4. **Crea un proyecto** 
5. **Espera 2-3 segundos**
6. **Abre la app** en el segundo dispositivo
7. **El proyecto debe aparecer automáticamente**

### Para verificar logs:

En Android Studio, abre **Logcat** y filtra por:
- `FirestoreListeners` - Ver sincronización en tiempo real
- `FirebaseDownload` - Ver descarga inicial
- `FirebaseSyncManager` - Ver subida de datos

## 📱 Solución de Problemas

### Proyectos duplicados:
- Desinstala la app completamente
- Limpia los datos de Firebase
- Reinstala

### No sincroniza entre dispositivos:
- Verifica que las reglas estén publicadas
- Verifica que ambos dispositivos tengan internet
- Revisa los logs en Logcat

### Error "Couldn't terminate previous instance":
- Cierra el emulador completamente
- Limpia el proyecto: `.\gradlew clean`
- Vuelve a ejecutar

## 🔐 Seguridad

**ADVERTENCIA**: Las reglas actuales permiten acceso total sin autenticación.

Esto es solo para desarrollo/testing. En producción deberías implementar:
- Firebase Authentication
- Reglas basadas en usuarios autenticados
- Validación de datos
