# Theremin · la APK nativa de gestos

**Desde gestos-apk-4 (2-nov-2026) la app se llama «Theremin»** (Mauro: «le llamaremos
theremin»). Cambia sólo el nombre que se ve en el teléfono: el paquete sigue siendo
`com.maurogasta.gestos` —cambiarlo la instalaría como otra app— y el archivo del
release sigue siendo `gestos.apk`, para que el enlace del panel no se rompa.

El mismo instrumento que la página, como aplicación de Android, para bajar la
latencia. Lo pidió Mauro el 18-oct-2026: «la latencia sigue siendo mucha».

**Bajarla:** https://github.com/maurogasta-crypto/gestos/releases/tag/ultimo →
`gestos.apk`, y se instala tocándola desde el teléfono. Cada push que toca
`android/` la vuelve a compilar (`.github/workflows/apk.yml`).

## Cómo se toca

Igual que la página (gestos-instrumento 3.2):

| Gesto | Qué hace |
|---|---|
| Mano izquierda, arriba o abajo | sube o baja la nota, sin cortes, con todo el cromatismo |
| Pulgar e índice de esa mano | vibrato |
| Mano derecha, arriba o abajo | el volumen: arriba fuerte, abajo calla |
| Puño derecho | calla en el acto |
| Acercar o alejar | nada, a propósito |

En «Ajustes» se elige qué mano da la nota, la tónica, la escala (las líneas
marcadas), las octavas y el imán. **Qué mano es cuál lo decide el lado de la
pantalla** donde se ve (`Repartir.porLado`, desde gestos-apk-2), no la
etiqueta del modelo, que con la cámara frontal se equivoca; «Manos
cambiadas» da vuelta ese reparto.

**El manual** («Cómo se usa», `Manual.kt`) se abre solo la primera vez y
después con el «?». Es el mismo texto que la página: si cambia uno, cambia el
otro (el banco de BandoMaps compara los títulos).

## Dónde se gana el tiempo, y cómo se ve

| | La página | La APK |
|---|---|---|
| Cámara | lo que dé el navegador (30 cuadros) | el rango más alto que admite la cámara frontal (`Camara.mejorRango`) |
| Reconocimiento | MediaPipe en WebAssembly | MediaPipe nativo. **Al encender mide la GPU y la CPU y se queda con la más rápida** (gestos-apk-2): la primera prueba dio 85 ms por cuadro en la GPU de un Redmi, y en una gama media la CPU puede ganarle |
| Sonido | Web Audio: 40–100 ms en Chrome para Android | `AudioTrack` de baja latencia, con la tasa y la ráfaga nativas, búfer de dos ráfagas que crece sólo si el teléfono no da abasto |
| El deslizamiento del tono | una rampa por cuadro | muestra por muestra, en el hilo del audio |

La línea gris debajo de la nota dice cada parte: cuadros por segundo, cuánto
tarda el reconocimiento (con qué, y lo que midió cada uno: «GPU 85 ms / CPU 40 ms»), el búfer de audio en ms, la
resolución y el rango de cuadros de la cámara. Con esos números se sabe qué
sigue.

## Las piezas

| | |
|---|---|
| `Musica.kt` | la teoría: la MISMA que `gestos/musica.js` |
| `Instrumento.kt` | gesto → altura, volumen, vibrato: lo mismo que `gestos/instrumento.js` |
| `Manos.kt` | 21 puntos → una mano, y el filtro de una euro (beta 3) |
| `Sinte.kt` | la voz (aditiva, sin aliasing) y la pista de audio |
| `Camara.kt` | CameraX + MediaPipe |
| `Lienzo.kt` | el degradé, las guías, la barra del volumen, las manos |
| `MainActivity.kt` | el cableado y los ajustes |

**Si cambia la lógica en la página, cambia acá en la misma tanda**, y al revés:
`Musica.kt` e `Instrumento.kt` son traducciones de los `.js`.

## Verificación previa

```
ANDROID_HOME=/opt/sdk ./gradlew test assembleRelease lintRelease
```

Catorce pruebas (`GestosTest.kt`): la teoría, el instrumento, el suavizado, que
la voz se deslice sin escalones y que el manual nombre cada botón. El modelo de manos (`hand_landmarker.task`,
el mismo de la página) lo baja Gradle la primera vez y no se versiona.

Sólo arm64: los Redmi del ecosistema lo son, y con los cuatro procesadores la
APK pesaba 56 MB en vez de 23.

## La firma

Sin secretos cargados, cada corrida firma con una clave de depuración nueva:
**para actualizar hay que desinstalar la anterior** (se pierden sólo los
ajustes). Para instalar encima, Mauro carga en Settings → Secrets → Actions de
este repositorio `FIRMA_JKS` (el keystore en base64), `FIRMA_STORE_PASS`,
`FIRMA_KEY_PASS` y `FIRMA_ALIAS` — el mismo paso a paso que la pizarra, con un
keystore propio. El keystore no entra nunca a este repositorio.

## Actualizaciones (gestos-apk-5)

La app le pregunta a GitHub, a lo sumo cada 6 horas, si el release `ultimo` es más nuevo que la versión instalada (el título dice «gestos · corrida N» y N es el `versionCode`). Si lo es, aparece arriba «✨ Hay una versión nueva» con **Actualizar** y una notificación: baja la APK y Android pide confirmar la instalación, que va encima. La primera vez hay que permitir «Instalar apps desconocidas» para el Theremin. Es lo único que la app hace por internet, y no manda ningún dato.

**La firma** es fija desde esta versión: la llave está en `firma/` (ver su `LEEME.md`). Quien tenga instalada una versión anterior (firmada con una clave de depuración) tiene que desinstalarla **una vez** e instalar ésta; desde ahí se actualiza encima.
