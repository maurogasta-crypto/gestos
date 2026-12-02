# La llave de firma de la APK del Theremin (pública a propósito)

`gestos.jks` firma todas las APK del Theremin (alias `gestos`, contraseña `gestos2026` para el almacén y la clave; huella SHA-256
`7C:61:0A:4C:15:87:30:1E:BE:05:98:2A:6D:2B:AB:55:27:32:13:00:A0:A5:A5:BA:5E:B2:81:9D:FF:EE:B4:56`, válida hasta 2054).

**Está en el repositorio por decisión de Mauro (2-dic-2026: «Llave nueva en el repo», como la de Casa de Puntos)**: el Theremin no tiene datos
ni credenciales, y con la llave acá el flujo `apk.yml` firma siempre igual sin cargar secretos. Así cada APK nueva se instala ENCIMA de la
anterior (y el botón «Actualizar» de la app funciona). Si algún día se cargan los secretos `FIRMA_*`, tienen que ser ESTA misma llave.

Lo que implica: cualquiera que lea el repositorio puede firmar una APK que Android tome como «Theremin»; sólo afecta a quien instale a mano un
archivo que no salió del release `ultimo`. **Es una excepción a la regla del ecosistema**; no se copia a otros proyectos ni se cambia.
