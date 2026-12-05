# PKG Manager — PS4 GoldHEN

App Android para descargar juegos PS4 en tu VPS y enviarlos a la PS4 con GoldHEN.

## Setup

### 1. Subir a GitHub

```bash
git init
git add .
git commit -m "init"
git remote add origin https://github.com/TU_USUARIO/pkg-manager.git
git push -u origin main
```

### 2. GitHub Actions compila el APK automático

Cada push a `main` dispara el workflow. Ve a:
```
GitHub → tu repo → Actions → Build PKG Manager APK → artefactos
```
Descargá `PKGManager-debug.apk` e instalalo en tu teléfono.

### 3. Configurar la app

- VPS URL: `http://91.107.230.44:8082`
- PS4 IP: IP pública de tu casa (con port forwarding 12800 → PS4)

### 4. Flujo

1. Tienda → elegís un juego → "Descargar" → el VPS lo baja a full velocidad
2. Cuando termina aparece "→ PS4" → lo instalás directo
3. Tab PS4 muestra todos los listos para instalar
